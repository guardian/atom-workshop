package smoke

import com.fasterxml.jackson.databind.{JsonNode, ObjectMapper}

import java.net.URI
import java.net.http.{HttpRequest, HttpResponse}
import java.util.UUID
import scala.jdk.CollectionConverters._

private[smoke] final class Preview(
    origin: URI,
    sessions: PandaSessions,
    tables: WorkshopTables
) {
  private val mapper = new ObjectMapper()
  private val previewPath = "/api/preview/qanda"
  private val livePath = "/api/live/qanda"
  private val csrfToken =
    """window\.guardian\.csrf\s*=\s*\{token:\s*"([^"]+)"""".r
  private val assetUrl = """(?:href|src)="(/assets/[^"]+)"""".r

  def run(): Unit = {
    val editorCookie = sessions.cookie(sessions.editor)
    val index = send(
      Smoke.request(origin.resolve("/")).header("Cookie", editorCookie).GET()
    )
    requireStatus(index, 200, "authenticated index")
    val token = csrfToken
      .findFirstMatchIn(index.body())
      .map(_.group(1))
      .getOrElse(
        sys.error("Authenticated page did not expose the Play CSRF token")
      )
    val playCookies = index
      .headers()
      .allValues("Set-Cookie")
      .asScala
      .map(_.takeWhile(_ != ';'))
      .toSeq
    require(
      playCookies.nonEmpty,
      "Authenticated page did not establish Play CSRF state"
    )

    val paths = assetUrl.findAllMatchIn(index.body()).map(_.group(1)).toVector
    Seq("app.js", "main.css").foreach { asset =>
      val path = paths
        .find(_.endsWith(asset))
        .getOrElse(sys.error(s"Index did not reference $asset"))
      val response = send(Smoke.request(origin.resolve(path)).GET())
      requireStatus(response, 200, asset)
      require(response.body().nonEmpty, s"Packaged $asset was empty")
    }

    val editor = playCookies :+ editorCookie
    def post(
        id: String,
        title: String,
        cookies: Seq[String],
        csrf: Option[String]
    ): HttpResponse[String] = {
      val body = mapper.createObjectNode().put("id", id).put("title", title)
      body.putArray("commissioningDesks")
      val request = Smoke
        .request(origin.resolve(previewPath))
        .header("Content-Type", "application/json")
        .header("Cookie", cookies.mkString("; "))
        .POST(HttpRequest.BodyPublishers.ofString(body.toString))
      csrf.foreach(request.header("Csrf-Token", _))
      send(request)
    }

    val id = UUID.randomUUID().toString
    val title = s"Workshop smoke draft $id"
    assertAtom(
      json(post(id, title, editor, Some(token)), 200, "create"),
      id,
      title
    )

    val stored = tables.item(tables.preview, id)
    require(
      stored.get("id").exists(_.s() == id) &&
        stored.get("atomType").exists(_.s() == WorkshopTables.atomType) &&
        stored.get("title").exists(_.s() == title) &&
        stored
          .get("contentChangeDetails")
          .flatMap(value => Option(value.m().get("revision")))
          .exists(_.n() == "1"),
      s"Preview DynamoDB item did not match the draft fixture $id"
    )

    def get(path: String) = send(
      Smoke
        .request(origin.resolve(path))
        .header("Cookie", editor.mkString("; "))
        .GET()
    )
    assertAtom(json(get(s"$previewPath/$id"), 200, "read draft"), id, title)
    assertMissing(get(s"$livePath/$id"), id, "read published draft")
    val unknown = UUID.randomUUID().toString
    assertMissing(
      get(s"$previewPath/$unknown"),
      unknown,
      "read unknown preview draft"
    )

    val deniedRequests = Seq(
      (
        "missing Panda identity",
        playCookies,
        Some(token),
        401,
        Some("Panda authentication required")
      ),
      (
        "Panda identity signed by an untrusted key",
        playCookies :+ sessions.untrustedEditorCookie(),
        Some(token),
        401,
        Some("Panda authentication required")
      ),
      (
        "missing Workshop permission",
        playCookies :+ sessions.cookie(sessions.deniedEditor),
        Some(token),
        403,
        Some("Atom Workshop - access denied")
      ),
      ("missing CSRF token", editor, None, 403, None),
      ("invalid CSRF token", editor, Some("invalid"), 403, None)
    )
    deniedRequests.foreach { case (label, cookies, csrf, status, marker) =>
      val deniedId = UUID.randomUUID().toString
      val response = post(deniedId, title, cookies, csrf)
      requireStatus(response, status, label)
      require(
        // In production mode Play's CSRF rejection has a generic 403 body.
        marker.fold(!response.body().contains("Atom Workshop - access denied"))(
          response.body().contains
        ),
        s"$label: response did not identify the expected denial"
      )
      require(
        tables.item(tables.preview, deniedId).isEmpty,
        s"$label: denied draft was persisted"
      )
    }
    tables.requireCount(tables.preview, 1)
    tables.requireCount(tables.live, 0)
  }

  private def send(request: HttpRequest.Builder): HttpResponse[String] =
    Smoke.http.send(request.build(), HttpResponse.BodyHandlers.ofString())

  private def requireStatus(
      response: HttpResponse[String],
      status: Int,
      label: String
  ): Unit =
    require(
      response.statusCode() == status,
      s"$label: expected HTTP $status, got ${response.statusCode()}"
    )

  private def json(
      response: HttpResponse[String],
      status: Int,
      label: String
  ): JsonNode = {
    requireStatus(response, status, label)
    val contentType = response.headers().firstValue("content-type").orElse("")
    require(
      contentType.split(";", 2)(0) == "text/json",
      s"$label: expected text/json, got $contentType"
    )
    // Do not propagate the JSON parser's body snippet to CI logs.
    scala.util
      .Try(mapper.readTree(response.body()))
      .getOrElse(sys.error(s"$label: invalid JSON"))
  }

  private def assertAtom(atom: JsonNode, id: String, title: String): Unit =
    require(
      atom.path("id").asText() == id && atom.path("title").asText() == title &&
        atom.path("atomType").asText() == "QANDA" &&
        atom.path("contentChangeDetails").path("revision").asInt() == 1,
      s"API atom did not match the draft fixture $id"
    )

  private def assertMissing(
      response: HttpResponse[String],
      id: String,
      label: String
  ): Unit =
    require(
      json(response, 500, label)
        .path("message")
        .asText() == s"Unknown atom Qanda/$id",
      s"$label: did not return the unknown-atom message for $id"
    )
}
