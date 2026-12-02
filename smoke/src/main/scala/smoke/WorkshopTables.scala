package smoke

import software.amazon.awssdk.auth.credentials.{
  AwsBasicCredentials,
  StaticCredentialsProvider
}
import software.amazon.awssdk.core.retry.RetryPolicy
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.cloudformation.CloudFormationClient
import software.amazon.awssdk.services.cloudformation.model.Parameter
import software.amazon.awssdk.services.dynamodb.DynamoDbClient
import software.amazon.awssdk.services.dynamodb.model.AttributeValue

import java.net.URI
import java.time.Duration
import java.util.UUID
import scala.jdk.CollectionConverters._
import scala.util.{Try, Using}
import scala.util.control.NonFatal

private[smoke] object WorkshopTables {
  final case class Table(logicalId: String, name: String)

  val endpoint: URI = URI.create("http://127.0.0.1:4566")
  private val stage = "DEV"
  val preview =
    Table("AtomWorkshopPreviewDynamoTable", s"atom-workshop-preview-$stage")
  val live = Table("AtomWorkshopLiveDynamoTable", s"atom-workshop-live-$stage")
  // The datastore's legacy enum encoder uses the Scrooge name, unlike the HTTP API.
  val atomType = "Qanda"

  def run(template: String)(smoke: WorkshopTables => Unit): Unit =
    Using.Manager { use =>
      val credentials = StaticCredentialsProvider.create(
        AwsBasicCredentials.create("test", "test")
      )

      def http(timeout: Duration) = UrlConnectionHttpClient
        .builder()
        .connectionTimeout(Duration.ofSeconds(2))
        .socketTimeout(timeout)

      val formation = use(
        CloudFormationClient
          .builder()
          .endpointOverride(endpoint)
          .region(Region.EU_WEST_1)
          .credentialsProvider(credentials)
          .httpClientBuilder(http(Duration.ofSeconds(20)))
          // CreateStack can succeed before its response arrives. Leave retries to the next isolated run.
          .overrideConfiguration(
            _.apiCallTimeout(Duration.ofSeconds(25))
              .retryPolicy(RetryPolicy.none())
          )
          .build()
      )
      val dynamo = use(
        DynamoDbClient
          .builder()
          .endpointOverride(endpoint)
          .region(Region.EU_WEST_1)
          .credentialsProvider(credentials)
          .httpClientBuilder(http(Duration.ofSeconds(3)))
          .overrideConfiguration(_.apiCallTimeout(Duration.ofSeconds(5)))
          .build()
      )

      val stack = s"workshop-smoke-${UUID.randomUUID()}"
      val tables = new WorkshopTables(dynamo, preview, live)
      Smoke.await("MiniStack readiness", 60) {
        Smoke.healthy(endpoint.resolve("/_ministack/health"))
      }
      println(s"Deploying Workshop CloudFormation slice, stack $stack")
      try {
        formation.validateTemplate(_.templateBody(template))
        formation.createStack(
          _.stackName(stack)
            .templateBody(template)
            .parameters(
              Parameter
                .builder()
                .parameterKey("Stage")
                .parameterValue(stage)
                .build()
            )
        )
        Smoke.await(s"$stack CREATE_COMPLETE", 60) {
          val status = formation
            .describeStacks(_.stackName(stack))
            .stacks()
            .get(0)
            .stackStatusAsString()
          require(
            Set("CREATE_IN_PROGRESS", "CREATE_COMPLETE")(status),
            s"Stack $stack: $status"
          )
          status == "CREATE_COMPLETE"
        }
        Seq(preview, live).foreach { table =>
          val resource = formation
            .describeStackResource(
              _.stackName(stack).logicalResourceId(table.logicalId)
            )
            .stackResourceDetail()
          require(
            resource.resourceType() == "AWS::DynamoDB::Table",
            s"${table.logicalId} is not a DynamoDB table"
          )
          require(
            resource.physicalResourceId() == table.name,
            s"${table.logicalId}: expected ${table.name}, got ${resource.physicalResourceId()}"
          )
          tables.verifyEmptyTable(table)
        }
        smoke(tables)
      } catch {
        case NonFatal(error) =>
          Try(
            formation
              .describeStackEvents(_.stackName(stack))
              .stackEvents()
              .asScala
              .take(12)
              .foreach { event =>
                Console.err.println(
                  s"${event.logicalResourceId()} ${event.resourceStatusAsString()}"
                )
              }
          )
          throw error
      }
    }.get
}

private[smoke] final class WorkshopTables(
    dynamo: DynamoDbClient,
    val preview: WorkshopTables.Table,
    val live: WorkshopTables.Table
) {
  def verifyEmptyTable(table: WorkshopTables.Table): Unit = {
    val description = dynamo.describeTable(_.tableName(table.name)).table()
    val keys = description
      .keySchema()
      .asScala
      .map(key => key.attributeName() -> key.keyTypeAsString())
      .toMap
    val types = description
      .attributeDefinitions()
      .asScala
      .map(attr => attr.attributeName() -> attr.attributeTypeAsString())
      .toMap
    require(
      description.tableStatusAsString() == "ACTIVE",
      s"${table.name}: expected ACTIVE"
    )
    require(
      keys == Map("atomType" -> "HASH", "id" -> "RANGE") &&
        keys.keys.forall(name => types.get(name).contains("S")),
      s"${table.name}: unexpected schema: $keys $types"
    )
    requireCount(table, 0)
  }

  def item(
      table: WorkshopTables.Table,
      id: String
  ): Map[String, AttributeValue] = {
    val key = Map(
      "atomType" -> AttributeValue.fromS(WorkshopTables.atomType),
      "id" -> AttributeValue.fromS(id)
    )
    dynamo
      .getItem(_.tableName(table.name).key(key.asJava).consistentRead(true))
      .item()
      .asScala
      .toMap
  }

  def requireCount(table: WorkshopTables.Table, expected: Int): Unit = {
    val result = dynamo.scan(
      _.tableName(table.name)
        .consistentRead(true)
        .select("COUNT")
        .limit(expected + 1)
    )
    require(
      result.count() == expected && result.lastEvaluatedKey().isEmpty,
      s"${table.name}: expected exactly $expected items, got ${result.count()} on the first page"
    )
  }
}
