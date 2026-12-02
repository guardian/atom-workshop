package config

import software.amazon.awssdk.auth.credentials.{AwsBasicCredentials, AwsCredentialsProviderChain, DefaultCredentialsProvider, ProfileCredentialsProvider, StaticCredentialsProvider}
import software.amazon.awssdk.http.urlconnection.{ProxyConfiguration, UrlConnectionHttpClient}
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.dynamodb.DynamoDbClient
import software.amazon.awssdk.services.kinesis.KinesisClient
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.sts.StsClient
import software.amazon.awssdk.services.sts.auth.StsAssumeRoleCredentialsProvider
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest

import java.net.URI

object AWS {
  lazy val region: Region = Region.EU_WEST_1

  lazy val credentials: DefaultCredentialsProvider = DefaultCredentialsProvider.builder()
    .profileName("composer")
    .build()

  private[config] def capiPreviewCredentials(roleArn: String): AwsCredentialsProviderChain = AwsCredentialsProviderChain.of(
    ProfileCredentialsProvider.create("capi"),
    StsAssumeRoleCredentialsProvider.builder().stsClient(stsClient).refreshRequest(
      AssumeRoleRequest.builder()
        .roleArn(roleArn)
        .roleSessionName("capi-preview")
        .build()
    ).build()
  )

  lazy val dynamoDbClient: DynamoDbClient = DynamoDbClient.builder()
    .credentialsProvider(credentials)
    .region(region)
    .build()

  lazy val kinesisClient: KinesisClient = KinesisClient.builder()
    .credentialsProvider(credentials)
    .region(region)
    .build()

  private val localCredentials = StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test"))

  private def localHttpClient = UrlConnectionHttpClient.builder()
    .proxyConfiguration(ProxyConfiguration.builder()
      .useSystemPropertyValues(false)
      .useEnvironmentVariablesValues(false)
      .build())

  def localDynamoDbClient(endpoint: URI): DynamoDbClient = DynamoDbClient.builder()
    .endpointOverride(endpoint)
    .credentialsProvider(localCredentials)
    .region(region)
    .httpClientBuilder(localHttpClient)
    .build()

  def localKinesisClient(endpoint: URI): KinesisClient = KinesisClient.builder()
    .endpointOverride(endpoint)
    .credentialsProvider(localCredentials)
    .region(region)
    .httpClientBuilder(localHttpClient)
    .build()

  lazy val s3Client: S3Client = S3Client.builder()
    .credentialsProvider(credentials)
    .region(region)
    .build()

  private lazy val stsClient = StsClient.builder()
    .credentialsProvider(credentials)
    .region(region)
    .build()
}
