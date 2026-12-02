package db

import com.gu.atom.data._
import com.gu.atom.reindex.{DynamoReindexDataStoreV2, PreviewKinesisAtomReindexerV2, PublishedKinesisAtomReindexerV2}
import config.Config
import models.{Live, Preview, Version}
import software.amazon.awssdk.services.dynamodb.DynamoDbClient
import software.amazon.awssdk.services.kinesis.KinesisClient

class AtomDataStores(config: Config, dynamo: DynamoDbClient, kinesis: KinesisClient) {
  def getDataStore(version: Version): DynamoDataStoreV2 = version match {
    case Live => publishedDataStore
    case Preview => previewDataStore
  }

  val previewDataStore = new PreviewDynamoDataStoreV2(dynamo, config.previewDynamoTableName)
  val publishedDataStore = new PublishedDynamoDataStoreV2(dynamo, config.publishedDynamoTableName)

  val previewReindexStore = new DynamoReindexDataStoreV2(dynamo, config.previewReindexDynamoTableName)
  val publishedReindexStore = new DynamoReindexDataStoreV2(dynamo, config.publishedReindexDynamoTableName)

  val previewReindexer = new PreviewKinesisAtomReindexerV2(
    streamName = config.previewReindexKinesisStreamName,
    kinesis = kinesis,
    atomDataStore = previewDataStore,
    reindexDataStore = previewReindexStore)

  val publishedReindexer = new PublishedKinesisAtomReindexerV2(
    streamName = config.liveReindexKinesisStreamName,
    kinesis = kinesis,
    atomDataStore = publishedDataStore,
    reindexDataStore = publishedReindexStore)

}
