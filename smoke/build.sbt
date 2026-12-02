name := "workshop-smoke"
scalaVersion := "2.13.18"

val awsSdkVersion = "2.55.11" // Match Atom Workshop.

libraryDependencies ++= Seq(
  "org.yaml" % "snakeyaml" % "2.6",
  "com.fasterxml.jackson.core" % "jackson-databind" % "2.17.2",
  "com.gu" %% "pan-domain-auth-core" % "22.2.0",
  "software.amazon.awssdk" % "cloudformation" % awsSdkVersion,
  "software.amazon.awssdk" % "dynamodb" % awsSdkVersion,
  "software.amazon.awssdk" % "url-connection-client" % awsSdkVersion,
  "org.scalatest" %% "scalatest" % "3.2.19" % Test
)

Compile / run / fork := true
Compile / mainClass := Some("smoke.Smoke")
enablePlugins(JavaAppPackaging)
