package io.github.nicolarossi92.musictraining.rendering

import io.github.nicolarossi92.musictraining.core.Score
import io.github.nicolarossi92.musictraining.dsl.*

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}
import scala.concurrent.duration.*

class RendererSuite extends munit.FunSuite:

  /** A runner that records the command and fakes LilyPond by creating files next to the `-o` base name. */
  private final class FakeRunner(
      outcome: Either[RenderingError, Int] = Right(0),
      produce: List[String] = Nil
  ) extends ProcessRunner:
    var commands: List[List[String]] = Nil
    var sources: List[String] = Nil

    def run(command: List[String], workingDirectory: Path, timeout: FiniteDuration): Either[RenderingError, ProcessOutput] =
      commands = commands :+ command
      val base = Paths.get(command(command.indexOf("-o") + 1))
      sources = sources :+ new String(Files.readAllBytes(Paths.get(command.last)), StandardCharsets.UTF_8)
      outcome.map { code =>
        if code == 0 then produce.foreach(suffix => Files.write(base.resolveSibling(base.getFileName.toString + suffix), Array[Byte](1, 2, 3)))
        ProcessOutput(code, "out", "err")
      }

  private val validScore: Score = score("T") containing staff("S").withTime(4, 4).playing(measure(C4.whole))
  private val invalidScore: Score = score("T") containing staff("S").withTime(4, 4).playing(measure(C4.whole andThen D4.whole))

  private var directory: Path = null

  override def beforeEach(context: BeforeEach): Unit =
    directory = Files.createTempDirectory("renderer-suite-")

  override def afterEach(context: AfterEach): Unit =
    val stream = Files.walk(directory)
    try stream.sorted(java.util.Comparator.reverseOrder[Path]()).forEach(p => Files.deleteIfExists(p): Unit)
    finally stream.close()

  private lazy val fakeExecutable: Path =
    val f = Files.createTempFile("fake-lilypond", ".exe")
    f.toFile.deleteOnExit()
    f

  private def renderer(runner: ProcessRunner, keep: Boolean = false) =
    LilyPondRenderer(RenderingConfig(executable = Some(fakeExecutable), outputDirectory = directory, keepTemporaryFiles = keep), runner)

  test("pdf: runs lilypond with structured arguments and copies the result") {
    val runner = FakeRunner(produce = List(".pdf"))
    val result = renderer(runner).render(validScore, Paths.get("out.pdf"))
    val files = result.fold(e => fail(e.message), _.files)
    assertEquals(files, List(directory.resolve("out.pdf")))
    assert(Files.exists(directory.resolve("out.pdf")))
    val command = runner.commands.head
    assertEquals(command.head, fakeExecutable.toString)
    assert(command.contains("--pdf"))
    assert(command.contains("-dno-point-and-click"))
    assert(runner.sources.head.contains("\\layout"))
    assert(!runner.sources.head.contains("\\midi"))
  }

  test("midi: asks only for midi output and accepts both extensions") {
    val runner = FakeRunner(produce = List(".midi"))
    val result = renderer(runner).render(validScore, Paths.get("song.mid"))
    assertEquals(result.map(_.files), Right(List(directory.resolve("song.mid"))))
    assert(!runner.commands.head.contains("--pdf"))
    assert(runner.sources.head.contains("\\midi"))
    assert(!runner.sources.head.contains("\\layout"))
  }

  test("svg: several pages keep their suffix") {
    val runner = FakeRunner(produce = List(".svg", "-page2.svg"))
    val result = renderer(runner).render(validScore, Paths.get("p.svg"))
    val names = result.fold(e => fail(e.message), _.files.map(_.getFileName.toString))
    assertEquals(names, List("p.svg", "p-page2.svg"))
  }

  test("lilypond source is written without running anything") {
    val runner = FakeRunner()
    val result = renderer(runner).render(validScore, Paths.get("sub", "dir", "score.ly"))
    assert(result.isRight)
    assert(runner.commands.isEmpty)
    assert(Files.readString(directory.resolve("sub").resolve("dir").resolve("score.ly")).contains("\\version"))
  }

  test("an invalid score is rejected before anything runs") {
    val runner = FakeRunner()
    val result = renderer(runner).render(invalidScore, Paths.get("x.pdf"))
    assert(result.left.exists(_.isInstanceOf[RenderingError.InvalidScore]), result.toString)
    assert(runner.commands.isEmpty)
    assert(result.left.exists(_.message.contains("too long")))
  }

  test("an unknown extension is unsupported") {
    val result = renderer(FakeRunner()).render(validScore, Paths.get("x.docx"))
    assert(result.left.exists(_.isInstanceOf[RenderingError.UnsupportedOutput]), result.toString)
  }

  test("a non-zero exit code is a failure") {
    val result = renderer(FakeRunner(outcome = Right(1))).render(validScore, Paths.get("x.pdf"))
    result match
      case Left(RenderingError.ProcessFailed(1, "out", "err")) => ()
      case other => fail(other.toString)
    assert(!Files.exists(directory.resolve("x.pdf")))
  }

  test("a timeout is reported") {
    val result = renderer(FakeRunner(outcome = Left(RenderingError.Timeout(1.second)))).render(validScore, Paths.get("x.pdf"))
    assertEquals(result, Left(RenderingError.Timeout(1.second)))
  }

  test("success without output files is a failure") {
    val result = renderer(FakeRunner(produce = Nil)).render(validScore, Paths.get("x.pdf"))
    assert(result.left.exists(_.isInstanceOf[RenderingError.OutputNotProduced]), result.toString)
  }

  test("a missing executable is reported") {
    val config = RenderingConfig(executable = Some(directory.resolve("nope.exe")), outputDirectory = directory)
    val result = LilyPondRenderer(config, FakeRunner()).render(validScore, Paths.get("x.pdf"))
    assert(result.left.exists(_.isInstanceOf[RenderingError.LilyPondNotFound]), result.toString)
  }

  test("temporary files are removed unless asked to keep them") {
    def workDirOf(runner: FakeRunner): Path = Paths.get(runner.commands.head.last).getParent
    val gone = FakeRunner(produce = List(".pdf"))
    renderer(gone).render(validScore, Paths.get("a.pdf"))
    assert(!Files.exists(workDirOf(gone)))
    val kept = FakeRunner(produce = List(".pdf"))
    renderer(kept, keep = true).render(validScore, Paths.get("b.pdf"))
    assert(Files.exists(workDirOf(kept)))
    Files.deleteIfExists(workDirOf(kept).resolve("score.ly"))
    Files.deleteIfExists(workDirOf(kept).resolve("score.pdf"))
    Files.deleteIfExists(workDirOf(kept))
  }

  test("temporary files are removed even when lilypond fails") {
    val runner = FakeRunner(outcome = Right(2))
    renderer(runner).render(validScore, Paths.get("a.pdf"))
    assert(!Files.exists(Paths.get(runner.commands.head.last).getParent))
  }

  test("paths with spaces and apostrophes are passed as single arguments") {
    val runner = FakeRunner(produce = List(".pdf"))
    val result = renderer(runner).render(validScore, Paths.get("my folder", "it's a score.pdf"))
    assert(result.isRight, result.toString)
    assert(Files.exists(directory.resolve("my folder").resolve("it's a score.pdf")))
  }

  test("output formats are recognised by extension") {
    assertEquals(OutputFormat.fromPath(Paths.get("a.PDF")), Some(OutputFormat.Pdf))
    assertEquals(OutputFormat.fromPath(Paths.get("a.midi")), Some(OutputFormat.Midi))
    assertEquals(OutputFormat.fromPath(Paths.get("a.mid")), Some(OutputFormat.Midi))
    assertEquals(OutputFormat.fromPath(Paths.get("a.svg")), Some(OutputFormat.Svg))
    assertEquals(OutputFormat.fromPath(Paths.get("a.ly")), Some(OutputFormat.LilyPondSource))
    assertEquals(OutputFormat.fromPath(Paths.get("a")), None)
    assertEquals(OutputFormat.fromPath(Paths.get("a.txt")), None)
  }

  test("executable lookup follows the configuration, then the PATH") {
    val bin = Files.createDirectory(directory.resolve("bin"))
    val exe = Files.createFile(bin.resolve("lilypond"))
    assertEquals(ExecutableLocator.locate(Some(exe)), Right(exe))
    assert(ExecutableLocator.locate(Some(directory.resolve("missing"))).isLeft)
    assertEquals(ExecutableLocator.locate(None, bin.toString, windows = false), Right(exe))
    assert(ExecutableLocator.locate(None, directory.toString, windows = false).isLeft)
    assert(ExecutableLocator.locate(None, "", windows = false).isLeft)
    val winExe = Files.createFile(bin.resolve("lilypond.exe"))
    assertEquals(ExecutableLocator.locate(None, bin.toString, windows = true), Right(winExe))
  }

  test("the system runner reports a command that cannot start") {
    val r = SystemProcessRunner.run(List(directory.resolve("does-not-exist").toString), directory, 5.seconds)
    assert(r.left.exists(_.isInstanceOf[RenderingError.ProcessStartFailed]), r.toString)
  }

  test("the system runner captures output and times out") {
    val java = Paths.get(System.getProperty("java.home"), "bin", "java").toString
    val ok = SystemProcessRunner.run(List(java, "-version"), directory, 30.seconds)
    assert(ok.exists(o => o.exitCode == 0 && o.stderr.contains("version")), ok.toString)
    val slow = SystemProcessRunner.run(List(java, "-XX:+PrintFlagsFinal", "-version"), directory, 1.milli)
    assert(slow.left.exists(_.isInstanceOf[RenderingError.Timeout]), slow.toString)
  }

  test("every error has a message") {
    val errors = List(
      RenderingError.LilyPondNotFound("x"),
      RenderingError.Timeout(1.second),
      RenderingError.UnsupportedOutput(Paths.get("a")),
      RenderingError.ProcessFailed(1, "", "boom")
    )
    errors.foreach(e => assert(e.message.nonEmpty))
    assert(errors.last.message.contains("boom"))
  }
