package smoke

import com.gu.pandomainauth.model.{AuthenticatedUser, User}
import com.gu.pandomainauth.service.{CookieUtils, KeyPair}
import com.gu.pandomainauth.service.CryptoConf.SigningAndVerification

import java.nio.file.{Files, Path}
import java.security.KeyPairGenerator
import java.time.Instant
import java.util.Base64

private[smoke] final class PandaSessions(settings: Path) {
  val editor = "atom-workshop-smoke-editor@guardian.co.uk"
  val deniedEditor = "atom-workshop-smoke-denied@guardian.co.uk"
  private val cookieName = "workshop_smoke_panda"
  private val system = "atom-workshop"
  private val generator = KeyPairGenerator.getInstance("RSA")
  generator.initialize(2048)
  private val keys = generator.generateKeyPair()
  private val signing =
    SigningAndVerification(KeyPair(keys.getPublic, keys.getPrivate), Nil)
  private lazy val untrustedSigning = {
    val untrustedKeys = generator.generateKeyPair()
    SigningAndVerification(
      KeyPair(untrustedKeys.getPublic, untrustedKeys.getPrivate),
      Nil
    )
  }
  private val encoder = Base64.getEncoder

  Files.writeString(
    settings,
    s"""cookieName=$cookieName
    |clientId=workshop-smoke
    |clientSecret=unused
    |discoveryDocumentUrl=http://127.0.0.1:1
    |publicKey=${encoder.encodeToString(keys.getPublic.getEncoded)}
    |privateKey=${encoder.encodeToString(keys.getPrivate.getEncoded)}
    |""".stripMargin
  )

  def cookie(email: String): String = signedCookie(email, signing)

  def untrustedEditorCookie(): String = signedCookie(editor, untrustedSigning)

  private def signedCookie(
      email: String,
      key: SigningAndVerification
  ): String = {
    val user = AuthenticatedUser(
      User("Smoke", "Test", email, None),
      system,
      Set(system),
      Instant.now().plusSeconds(600),
      multiFactor = true
    )
    s"$cookieName=${CookieUtils.generateCookieData(user, key)}"
  }
}
