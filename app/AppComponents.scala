import com.gu.atom.play.ReindexController
import com.gu.pandomainauth.{PanDomainAuthSettingsRefresher, S3BucketLoader}
import config.{AWS, Config, LocalProfile}
import controllers.{AssetsComponents, PanDomainAuthActions}
import db.{AtomDataStores, AtomWorkshopDB}
import play.api.ApplicationLoader.Context
import play.api.libs.ws.WSClient
import play.api.libs.ws.ahc.AhcWSComponents
import play.api.mvc.{ControllerComponents, EssentialFilter}
import play.api.{BuiltInComponentsFromContext, Configuration}
import play.filters.HttpFiltersComponents
import router.Routes
import services.{AtomPublishers, Permissions}

import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.util.concurrent.Executors
import scala.concurrent.Future

class AppComponents(context: Context, appName: String, stage: String, local: Option[LocalProfile] = None)
  extends BuiltInComponentsFromContext(context) with AhcWSComponents with AssetsComponents with HttpFiltersComponents {

  lazy val config = new Config(context.initialConfiguration, appName, stage)

  override lazy val router = new Routes(httpErrorHandler, appController, healthcheckController, loginController, assets, supportController, reindex)
  override lazy val httpFilters: Seq[EssentialFilter] = super.httpFilters.filterNot(_ == allowedHostsFilter)

  lazy val appPermissions = local.fold(Permissions.forStage(config.effectiveStage))(_.permissions)

  private val pandaAuthActions = new PanDomainAuthActions {
    override def authCallbackUrl: String = config.pandaAuthCallback

    override def wsClient: WSClient = AppComponents.this.wsClient

    override def controllerComponents: ControllerComponents = AppComponents.this.controllerComponents

    override val panDomainSettings: PanDomainAuthSettingsRefresher = local.map(_.pandaSettingsFile) match {
      case Some(file) =>
        val loader: S3BucketLoader = key => {
          require(key == file.toString, "The configured Panda settings file does not provide additional keys")
          new ByteArrayInputStream(Files.readAllBytes(file))
        }
        val scheduler = Executors.newSingleThreadScheduledExecutor()
        applicationLifecycle.addStopHook(() => {
          scheduler.shutdownNow()
          Future.successful(())
        })
        new PanDomainAuthSettingsRefresher(config.pandaDomain, config.pandaSystem,
          loader, file.toString, scheduler)
      case None =>
        PanDomainAuthSettingsRefresher(config.pandaDomain, config.pandaSystem,
          S3BucketLoader.forAwsSdkV2(AWS.s3Client, "pan-domain-auth-settings"))
    }

    override def oauthEnabled: Boolean = local.isEmpty

    override def permissions: Permissions = appPermissions
  }

  lazy val atomWorkshopDB = new AtomWorkshopDB()

  private lazy val dynamo = local.fold(AWS.dynamoDbClient)(profile =>
    closeOnStop(AWS.localDynamoDbClient(profile.awsEndpoint)))
  private lazy val kinesis = local.fold(AWS.kinesisClient)(profile =>
    closeOnStop(AWS.localKinesisClient(profile.awsEndpoint)))

  private def closeOnStop[A <: AutoCloseable](client: A): A = {
    applicationLifecycle.addStopHook(() => Future.successful(client.close()))
    client
  }

  lazy val atomDataStores = new AtomDataStores(config, dynamo, kinesis)
  lazy val atomPublishers = new AtomPublishers(config, kinesis)


  lazy val appController = new controllers.App(controllerComponents, config, pandaAuthActions, atomWorkshopDB, atomDataStores, atomPublishers, appPermissions)
  lazy val loginController = new controllers.Login(controllerComponents, wsClient, pandaAuthActions)
  lazy val healthcheckController = new controllers.Healthcheck(controllerComponents)
  lazy val supportController = new controllers.Support(controllerComponents, wsClient, config, pandaAuthActions)

  lazy val reindex = new ReindexController(
    previewReindexer = atomDataStores.previewReindexer,
    publishedReindexer = atomDataStores.publishedReindexer,
    config = Configuration(config.config),
    controllerComponents = controllerComponents,
    system = actorSystem
  )
}
