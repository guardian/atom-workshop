package config

import play.api.Configuration
import services.Permissions

import java.net.URI
import java.nio.file.{Files, Path}

final class LocalProfile private (
    val awsEndpoint: URI,
    val pandaSettingsFile: Path,
    val permissions: Permissions
)

object LocalProfile {
  private val prefix = "workshop.local"
  private val overrides = Seq("workshop.identity.stage", "panda.domain", "panda.settingsFile",
    "panda.oauth.enabled", "permissions.grants")

  def from(config: Configuration): Option[LocalProfile] = {
    val configured = config.underlying.hasPathOrNull(prefix) ||
      overrides.exists(config.underlying.hasPathOrNull)
    Option.when(configured) {
      require(config.getOptional[Boolean](s"$prefix.enabled").contains(true), s"$prefix.enabled must be true")
      require(config.getOptional[String]("workshop.identity.stage").contains("LOCAL"),
        "The local profile requires workshop.identity.stage=LOCAL")
      require(config.getOptional[String]("play.server.http.address").contains("127.0.0.1"),
        "The local profile requires a loopback HTTP listener")

      Seq("panda.oauth.enabled", "aws.kinesis.publish.enabled", "presence.enabled", "capi.enabled").foreach { key =>
        require(config.getOptional[Boolean](key).contains(false), s"The local profile requires $key=false")
      }
      require(config.getOptional[String]("panda.domain").contains("localhost"),
        "The local profile requires panda.domain=localhost")

      val endpoint = URI.create(config.get[String](s"$prefix.awsEndpoint"))
      require(endpoint.getScheme == "http" && endpoint.getHost == "127.0.0.1" &&
        endpoint.getPort > 0 && endpoint.getPort <= 65535 && endpoint.getRawUserInfo == null &&
        endpoint.getRawQuery == null && endpoint.getRawFragment == null &&
        Set("", "/").contains(endpoint.getRawPath),
        s"$prefix.awsEndpoint must be an HTTP URL on 127.0.0.1 with an explicit port")

      val settings = Path.of(config.get[String]("panda.settingsFile"))
      require(settings.isAbsolute && Files.isRegularFile(settings) && Files.isReadable(settings),
        "panda.settingsFile must point to a readable local file")
      new LocalProfile(endpoint, settings, Permissions.fromGrants(config.get[Configuration]("permissions.grants")))
    }
  }
}
