package smoke

import java.io.IOException
import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import java.nio.file.{Files, Path}
import java.time.Duration
import java.util.concurrent.TimeUnit
import scala.concurrent.duration._
import scala.jdk.CollectionConverters._
import scala.util.{Try, Using}
import scala.util.control.NonFatal

object Smoke {
  private[smoke] val http: HttpClient = HttpClient
    .newBuilder()
    .connectTimeout(Duration.ofSeconds(2))
    .followRedirects(HttpClient.Redirect.NEVER)
    .build()

  private[smoke] def request(uri: URI): HttpRequest.Builder =
    HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(6))

  private[smoke] def healthy(uri: URI): Boolean =
    try
      http
        .send(
          request(uri).GET().build(),
          HttpResponse.BodyHandlers.discarding()
        )
        .statusCode() == 200
    catch { case _: IOException => false }

  private[smoke] def await(label: String, seconds: Int)(
      ready: => Boolean
  ): Unit = {
    val deadline = seconds.seconds.fromNow
    var done = false
    while (!done && deadline.hasTimeLeft()) {
      done = ready
      if (!done) Thread.sleep(250)
    }
    require(done, s"Timed out waiting for $label")
  }

  def main(args: Array[String]): Unit = args match {
    case Array("preview", deb, templatePath) =>
      require(
        System.getProperty("java.specification.version") == "11",
        "Workshop requires Java 11"
      )
      val artifact = Path.of(deb)
      require(
        artifact.isAbsolute && Files.isRegularFile(artifact),
        "Expected an absolute path to the release .deb"
      )
      val template = SliceTemplate(Path.of(templatePath))
      WorkshopTables.run(template)(runPackage(artifact, _))
      println("Packaged Workshop draft smoke passed")
    case _ =>
      throw new IllegalArgumentException(
        "Usage: smoke.Smoke preview /absolute/path/to/package.deb template.yaml"
      )
  }

  private def runPackage(artifact: Path, tables: WorkshopTables): Unit = {
    val directory = Files.createTempDirectory("workshop-smoke-")
    // The harness and Play share a fresh container; this listener is never published to the host.
    val origin = URI.create("http://127.0.0.1:9000")
    val log = directory.resolve("workshop.log")
    var process: Option[Process] = None
    try {
      val extracted = directory.resolve("package")
      val extract = new ProcessBuilder(
        "dpkg-deb",
        "-x",
        artifact.toString,
        extracted.toString
      )
        .inheritIO()
        .start()
      try {
        require(
          extract.waitFor(90, TimeUnit.SECONDS) && extract.exitValue() == 0,
          "Package extraction failed"
        )
      } finally stop(extract)
      val launcher =
        extracted.resolve("usr/share/atom-workshop/bin/atom-workshop")
      require(
        Files.isExecutable(launcher),
        s"Package is missing executable $launcher"
      )
      val settings = directory.resolve("panda.settings")
      val sessions = new PandaSessions(settings)
      val config = directory.resolve("workshop.conf")
      Files.writeString(
        config,
        s"""include "application"
        |play.http.secret.key="${java.util.UUID.randomUUID()}-${java.util.UUID
            .randomUUID()}"
        |play.http.session.secure=false
         |workshop.local.enabled=true
         |workshop.local.awsEndpoint="${WorkshopTables.endpoint}"
         |workshop.identity.stage="LOCAL"
         |panda.domain="localhost"
         |panda.settingsFile="$settings"
         |panda.oauth.enabled=false
         |permissions.grants.atom_workshop_access=["${sessions.editor}"]
        |aws.kinesis.publish.enabled=false
        |aws.dynamo.preview.tableName="${tables.preview.name}"
        |aws.dynamo.live.tableName="${tables.live.name}"
        |presence.enabled=false
         |capi.enabled=false
        |""".stripMargin
      )
      val javaHome = System.getProperty("java.home")
      val builder = new ProcessBuilder(
        launcher.toString,
        s"-Dconfig.file=$config",
        s"-Duser.home=$directory",
        "-Dpidfile.path=/dev/null",
        s"-Dhttp.address=${origin.getHost}",
        s"-Dhttp.port=${origin.getPort}"
      ).directory(directory.toFile)
        .redirectErrorStream(true)
        .redirectOutput(log.toFile)
      builder.environment().clear()
      builder
        .environment()
        .putAll(
          Map(
            "PATH" -> s"$javaHome/bin:/usr/bin:/bin",
            "JAVA_HOME" -> javaHome,
            "HOME" -> directory.toString,
            "AWS_EC2_METADATA_DISABLED" -> "true"
          ).asJava
        )

      val app = builder.start()
      process = Some(app)
      await("packaged Workshop readiness", 90) {
        require(
          app.isAlive,
          s"Packaged Workshop exited with ${app.exitValue()}"
        )
        healthy(origin.resolve("/healthcheck"))
      }
      new Preview(origin, sessions, tables).run()
    } catch {
      case NonFatal(error) =>
        if (Files.isRegularFile(log)) {
          Try(Using.resource(Files.lines(log)) { lines =>
            val tail = scala.collection.mutable.Queue.empty[String]
            lines.iterator().asScala.foreach { line =>
              if (tail.size == 60) tail.dequeue()
              tail.enqueue(line.take(700))
            }
            tail.foreach { line =>
              // Application diagnostics may contain headers or session data.
              if (
                !line
                  .toLowerCase(java.util.Locale.ROOT)
                  .matches(".*(cookie|token|secret|authorization).*")
              )
                Console.err.println(line)
            }
          })
        }
        throw error
    } finally {
      process.foreach(app => Try(stop(app)))
      Try(Using.resource(Files.walk(directory)) { paths =>
        paths
          .iterator()
          .asScala
          .toVector
          .reverseIterator
          .foreach(Files.deleteIfExists)
      }).failed.foreach(error =>
        Console.err.println(
          s"Could not clean up $directory: ${error.getClass.getSimpleName}"
        )
      )
    }
  }

  private def stop(process: Process): Unit = {
    val children =
      Using.resource(process.descendants())(_.iterator().asScala.toVector)
    children.foreach(_.destroy())
    process.destroy()
    if (!process.waitFor(5, TimeUnit.SECONDS)) process.destroyForcibly()
    children.filter(_.isAlive).foreach(_.destroyForcibly())
  }
}
