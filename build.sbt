ThisBuild / scalaVersion := "3.3.4"

lazy val root = (project in file("."))
  .settings(
    name := "Project_<StudentID>",
    libraryDependencies ++= Seq(
      "org.scalafx"   %% "scalafx" % "21.0.0-R32",
      "org.scalameta" %% "munit"   % "1.0.0" % Test
    ),
    // JavaFX modules incl. FXML; classifier: win | mac | mac-aarch64 | linux
    libraryDependencies ++= Seq("base", "controls", "fxml", "graphics")
      .map(m => "org.openjfx" % s"javafx-$m" % "21.0.4" classifier "win"),
    scalacOptions ++= Seq("-deprecation", "-feature", "-Wunused:all"),
    fork := true
  )
