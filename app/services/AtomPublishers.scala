package services

import com.gu.atom.publish.{AtomPublisher, LiveKinesisAtomPublisherV2, PreviewKinesisAtomPublisherV2}
import com.gu.contentatom.thrift.{Atom, ContentAtomEvent, EventType}
import config.Config
import models.{AtomAPIError, KinesisPublishingFailed}
import org.joda.time.DateTime
import play.api.Logging
import software.amazon.awssdk.services.kinesis.KinesisClient

import scala.util.{Failure, Success}

class AtomPublishers(config: Config, kinesis: KinesisClient) extends Logging {
  lazy val liveAtomPublisher = new LiveKinesisAtomPublisherV2(config.liveKinesisStreamName, kinesis)
  lazy val previewAtomPublisher = new PreviewKinesisAtomPublisherV2(config.previewKinesisStreamName, kinesis)

  def sendKinesisEvent(atom: Atom, atomPublisher: => AtomPublisher, eventType: EventType): Either[AtomAPIError, Unit] = {
    if (config.kinesisEnabled) {
      val event = ContentAtomEvent(atom, eventType, DateTime.now.getMillis)
      atomPublisher.publishAtomEvent(event) match {
        case Success(_) =>
          logger.info(s"Successfully published ${atom.id} to kinesis with $eventType")
          Right(())
        case Failure(err) =>
          logger.error(s"Failed to publish ${atom.id} to kinesis with $eventType", err)
          Left(KinesisPublishingFailed)
      }
    } else {
      Right(())
    }
  }
}
