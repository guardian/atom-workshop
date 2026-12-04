import com.gu.conf.{ConfigurationLoader, FileConfigurationLocation, SSMConfigurationLocation}
import com.gu.{AppIdentity, AwsIdentity, DevIdentity}
import config.LocalProfile
import play.api.ApplicationLoader.Context
import play.api.{Application, ApplicationLoader, Configuration, LoggerConfigurator, Logging, Mode}
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider

import java.io.File
import scala.util.{Failure, Success}

class AppLoader extends ApplicationLoader with Logging {
  private val appName = "atom-workshop"

  override def load(context: Context): Application = {
    startLogging(context)

    LocalProfile.from(context.initialConfiguration) match {
      case Some(profile) => new AppComponents(context, appName, "LOCAL", Some(profile)).application
      case None => loadDeployedOrDev(context)
    }
  }

  private def loadDeployedOrDev(context: Context): Application = {
    val credentialsProvider = DefaultCredentialsProvider.builder().build()
    val isDev = context.environment.mode == Mode.Dev

    val application = for {
      identity <- if (isDev) Success(DevIdentity(appName)) else AppIdentity.whoAmI(appName, credentialsProvider)
    } yield {
      val loadedConfig = ConfigurationLoader.load(identity, credentialsProvider) {
        case identity: AwsIdentity => SSMConfigurationLocation.default(identity)
        case _: DevIdentity =>
          val home = System.getProperty("user.home")
          FileConfigurationLocation(new File(s"$home/.gu/$appName.conf"))
      }

      val configured = context.copy(initialConfiguration = context.initialConfiguration.withFallback(Configuration(loadedConfig)))
      require(LocalProfile.from(configured.initialConfiguration).isEmpty,
        "The local profile must be supplied before deployed or development configuration is loaded")
      identity match {
        case aws: AwsIdentity => new AppComponents(configured, aws.app, aws.stage).application
        case dev: DevIdentity => new AppComponents(configured, dev.app, "DEV").application
      }
    }

    application match {
      case Success(app) => app
      case Failure(error) =>
        logger.error("Error starting application", error)
        throw error
    }
  }

  private def startLogging(context: Context): Unit = {
    LoggerConfigurator(context.environment.classLoader).foreach {
      _.configure(context.environment)
    }
  }
}
