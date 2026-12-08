ThisBuild / version := "0.1.0-SNAPSHOT"

ThisBuild / scalaVersion := "3.3.9"

ThisBuild / organization := "io.github.nicolarossi92"

lazy val munitVersion = "1.1.0"

lazy val root = (project in file("."))
  .settings(
    name := "music-training",
    scalacOptions ++= Seq(
      "-encoding", "utf8",
      "-deprecation",
      "-feature",
      "-unchecked",
      "-Wunused:all"
    ),
    libraryDependencies ++= Seq(
      "org.scalameta" %% "munit"            % munitVersion % Test,
      "org.scalameta" %% "munit-scalacheck" % munitVersion % Test
    )
  )
