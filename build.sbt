ThisBuild / scalaVersion := "3.3.4"

// JavaFX ships separate native files per platform, so pick the one for this computer
val javafxPlatform = {
  val os = System.getProperty("os.name").toLowerCase
  val isArm = System.getProperty("os.arch") == "aarch64"
  if (os.startsWith("windows")) "win"
  else if (os.startsWith("mac")) { if (isArm) "mac-aarch64" else "mac" }
  else "linux"
}

lazy val root = (project in file("."))
  .settings(
    name := "Project_24134157",
    libraryDependencies ++= Seq(
      "org.scalafx"           %% "scalafx"   % "21.0.0-R32",
      "com.github.tototoshi"  %% "scala-csv" % "2.0.0",
      "org.scalameta"         %% "munit"     % "1.0.0" % Test
    ),
    // JavaFX modules incl. FXML
    libraryDependencies ++= Seq("base", "controls", "fxml", "graphics")
      .map(m => "org.openjfx" % s"javafx-$m" % "21.0.4" classifier javafxPlatform),
    scalacOptions ++= Seq("-deprecation", "-feature", "-Wunused:all"),
    // FXMLLoader fills in the @FXML fields at run time, so the compiler wrongly thinks nothing sets them
    scalacOptions += "-Wconf:msg=unset private variable:s",
    fork := true
  )
