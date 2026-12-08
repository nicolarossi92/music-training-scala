package io.github.nicolarossi92.musictraining.rendering

import io.github.nicolarossi92.musictraining.dsl.*
import io.github.nicolarossi92.musictraining.lilypond.GoldenScores

import java.nio.file.{Files, Path}

/** Runs the real LilyPond. Skipped unless the environment variable `INTEGRATION_TESTS` is `true`:
  * {{{INTEGRATION_TESTS=true sbt test}}}
  * When enabled, LilyPond must be on the `PATH` (or in `LILYPOND_EXECUTABLE`), otherwise the tests fail.
  */
class LilyPondIntegrationSuite extends munit.FunSuite:

  override def munitIgnore: Boolean = !sys.env.get("INTEGRATION_TESTS").contains("true")

  private val config = RenderingConfig(
    executable = sys.env.get("LILYPOND_EXECUTABLE").map(java.nio.file.Paths.get(_)),
    outputDirectory = Files.createTempDirectory("lilypond-integration-")
  )

  private def read(path: Path, n: Int): String =
    new String(Files.readAllBytes(path).take(n), java.nio.charset.StandardCharsets.ISO_8859_1)

  GoldenScores.all.foreach { (name, s) =>
    test(s"PDF and MIDI: $name") {
      val pdf = s.renderTo(s"$name.pdf", config).fold(e => fail(e.message), identity)
      assertEquals(pdf.files.map(_.getFileName.toString), List(s"$name.pdf"))
      assertEquals(read(pdf.files.head, 4), "%PDF")

      val midi = s.renderTo(s"$name.mid", config).fold(e => fail(e.message), identity)
      assertEquals(read(midi.files.head, 4), "MThd")
      assert(!pdf.stderr.contains("warning"), pdf.stderr)
    }
  }

  test("SVG") {
    val result = GoldenScores.all.head._2.renderTo("svg-output.svg", config).fold(e => fail(e.message), identity)
    assert(read(result.files.head, 500).contains("<svg"))
  }

  test("LilyPond source") {
    val result = GoldenScores.all.head._2.renderTo("source.ly", config).fold(e => fail(e.message), identity)
    assert(read(result.files.head, 20).startsWith("\\version"))
  }

  test("paths with spaces") {
    val s = score("Spaces") containing staff("S").withTime(4, 4).playing(measure(C4.whole))
    val result = s.renderTo("a folder/with spaces.pdf", config).fold(e => fail(e.message), identity)
    assert(Files.exists(result.files.head))
  }

  test("the failure of lilypond is reported with its messages") {
    val broken = new ProcessRunner:
      def run(command: List[String], workingDirectory: Path, timeout: scala.concurrent.duration.FiniteDuration) =
        val source = command.last
        Files.writeString(java.nio.file.Paths.get(source), "\\score { { c' d' \\nonexistentCommand } }")
        SystemProcessRunner.run(command, workingDirectory, timeout)
    val s = score("Broken") containing staff("S").withTime(4, 4).playing(measure(C4.whole))
    val result = LilyPondRenderer(config, broken).render(s, java.nio.file.Paths.get("broken.pdf"))
    result match
      case Left(RenderingError.ProcessFailed(code, _, stderr)) =>
        assertNotEquals(code, 0)
        assert(stderr.nonEmpty)
      case other => fail(other.toString)
  }
