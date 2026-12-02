package config

import play.api.Configuration
import software.amazon.awssdk.auth.credentials.AwsCredentialsProviderChain

class Config(initialConfiguration: Configuration, val appName: String, val stage: String) {
  val config = initialConfiguration.underlying
  val effectiveStage: String = if (stage.contentEquals("DEV")) "CODE" else stage

  val domain: String = domainFromStage(stage)
  val serviceDomain: String = domainFromStage(effectiveStage)

  // Service URLs
  val gridUrl = s"https://media.${if (!stage.contentEquals("PROD")) "test.dev-" else ""}gutools.co.uk"
  val composerUrl = s"https://composer.$serviceDomain"
  val viewerUrl = s"https://viewer.$serviceDomain/"
  val targetingUrl = s"https://targeting.$serviceDomain/"
  val workflowUrl = s"https://workflow.$serviceDomain"
  val videoBaseUrl = s"https://video.$serviceDomain"

  // Panda Auth
  val pandaDomain: String = if (stage == "LOCAL") "localhost" else domain
  val pandaAuthCallback: String = s"https://atomworkshop.$pandaDomain/oauthCallback"
  val pandaSystem: String = config.getString("panda.system")

  // Kinesis
  val kinesisEnabled: Boolean = getOptionalProperty("aws.kinesis.publish.enabled", config.getBoolean).getOrElse(true)
  val liveKinesisStreamName: String = getPropertyIfEnabled(kinesisEnabled, "aws.kinesis.publish.live")
  val previewKinesisStreamName: String = getPropertyIfEnabled(kinesisEnabled, "aws.kinesis.publish.preview")
  val liveReindexKinesisStreamName: String = getPropertyIfEnabled(kinesisEnabled, "aws.kinesis.reindex.live")
  val previewReindexKinesisStreamName: String = getPropertyIfEnabled(kinesisEnabled, "aws.kinesis.reindex.preview")

  // DynamoDB
  val previewDynamoTableName: String = config.getString("aws.dynamo.preview.tableName")
  val publishedDynamoTableName: String = config.getString("aws.dynamo.live.tableName")
  val previewReindexDynamoTableName: String = getPropertyIfEnabled(kinesisEnabled, "aws.dynamo.preview.reindexTableName")
  val publishedReindexDynamoTableName: String = getPropertyIfEnabled(kinesisEnabled, "aws.dynamo.live.reindexTableName")

  // CAPI
  val capiEnabled: Boolean = initialConfiguration.getOptional[Boolean]("capi.enabled").getOrElse(true)
  val capiApiKey: String = getPropertyIfEnabled(capiEnabled, "capi.apiKey")
  val capiPreviewIAMUrl: String = getPropertyIfEnabled(capiEnabled, "capi.previewIAMUrl")
  val capiLiveUrl: String = if (capiEnabled) config.getString("capi.liveUrl") else ""
  private val capiPreviewRole = Option.when(capiEnabled)(config.getString("capi.previewRole"))
  lazy val capiPreviewCredentials: AwsCredentialsProviderChain =
    AWS.capiPreviewCredentials(capiPreviewRole.getOrElse(sys.error("CAPI is disabled")))

  // Presence
  val presenceEnabled: Boolean = getOptionalProperty("presence.enabled", config.getBoolean).getOrElse(true)
  val presenceDomain: String = getPropertyIfEnabled(presenceEnabled, "presence.domain")

  def getOptionalProperty[T](path: String, getVal: String => T): Option[T] = {
    if (config.hasPath(path)) Some(getVal(path))
    else None
  }

  def getPropertyIfEnabled(enabled: Boolean, path: String): String =
    if (enabled) getOptionalProperty(path, config.getString).getOrElse(sys.error(s"Property $path is required"))
    else s"feature requiring $path is disabled"

  private def domainFromStage(stage: String): String = {
    stage match {
      case "PROD" => "gutools.co.uk"
      case "DEV" => "local.dev-gutools.co.uk"
      case x => x.toLowerCase() + ".dev-gutools.co.uk"
    }
  }
}
