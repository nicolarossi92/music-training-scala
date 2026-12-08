package io.github.nicolarossi92.musictraining.rendering

import io.github.nicolarossi92.musictraining.core.Score
import io.github.nicolarossi92.musictraining.lilypond.{LilyPondOptions, LilyPondSerializer}
import io.github.nicolarossi92.musictraining.validation.Validator

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, StandardCopyOption}
import scala.jdk.CollectionConverters.*
import scala.util.Using
import scala.util.control.NonFatal

/** Renders scores by running LilyPond. This is the only part of the library with side effects.
  *
  * The score is validated first, written to a temporary directory, rendered there, and the results are copied
  * to the requested location. The temporary directory is removed afterwards unless
  * [[RenderingConfig.keepTemporaryFiles]] is set. Expected failures come back as a [[RenderingError]].
  */
final class LilyPondRenderer(config: RenderingConfig = RenderingConfig(), runner: ProcessRunner = SystemProcessRunner):

  private val baseName = "score"

  /** Renders to `target`, taking the format from its extension (`.pdf`, `.svg`, `.mid`, `.midi`, `.ly`). */
  def render(score: Score, target: Path): Either[RenderingError, RenderingResult] =
    val destination = config.outputDirectory.resolve(target)
    OutputFormat.fromPath(destination) match
      case Some(format) => render(score, target, format)
      case None         => Left(RenderingError.UnsupportedOutput(destination))

  def render(score: Score, target: Path, format: OutputFormat): Either[RenderingError, RenderingResult] =
    val destination = config.outputDirectory.resolve(target)
    val report = Validator.validate(score)
    if !report.isValid then Left(RenderingError.InvalidScore(report))
    else
      val source = LilyPondSerializer.serialize(score, optionsFor(format))
      format match
        case OutputFormat.LilyPondSource => writeSource(source, destination)
        case _                           => runLilyPond(source, destination, format)

  private def optionsFor(format: OutputFormat): LilyPondOptions = format match
    case OutputFormat.Pdf | OutputFormat.Svg => config.options.copy(layout = true, midi = false)
    case OutputFormat.Midi                   => config.options.copy(layout = false, midi = true)
    case OutputFormat.LilyPondSource         => config.options

  private def formatArguments(format: OutputFormat): List[String] = format match
    case OutputFormat.Pdf => List("--pdf")
    case OutputFormat.Svg => List("--svg")
    case _                => Nil

  private def attempt[A](path: Path)(body: => A): Either[RenderingError, A] =
    try Right(body)
    catch case NonFatal(e) => Left(RenderingError.IoFailure(path, e))

  private def writeSource(source: String, destination: Path): Either[RenderingError, RenderingResult] =
    attempt(destination) {
      Option(destination.toAbsolutePath.getParent).foreach(Files.createDirectories(_))
      Files.write(destination, source.getBytes(StandardCharsets.UTF_8))
      RenderingResult(List(destination), "", "")
    }

  private def runLilyPond(
      source: String,
      destination: Path,
      format: OutputFormat
  ): Either[RenderingError, RenderingResult] =
    for
      executable <- ExecutableLocator.locate(config.executable)
      workDir <- attempt(destination)(Files.createTempDirectory("music-training-"))
      result <- {
        try execute(executable, workDir, source, destination, format)
        finally if !config.keepTemporaryFiles then deleteRecursively(workDir)
      }
    yield result

  private def execute(
      executable: Path,
      workDir: Path,
      source: String,
      destination: Path,
      format: OutputFormat
  ): Either[RenderingError, RenderingResult] =
    val sourceFile = workDir.resolve(s"$baseName.ly")
    for
      _ <- attempt(sourceFile)(Files.write(sourceFile, source.getBytes(StandardCharsets.UTF_8)))
      command = executable.toString :: formatArguments(format) :::
        List("-dno-point-and-click", "-o", workDir.resolve(baseName).toString, sourceFile.toString)
      output <- runner.run(command, workDir, config.timeout)
      _ <- Either.cond(output.exitCode == 0, (), RenderingError.ProcessFailed(output.exitCode, output.stdout, output.stderr))
      produced <- attempt(workDir)(findOutputs(workDir, format))
      _ <- Either.cond(produced.nonEmpty, (), RenderingError.OutputNotProduced(format, output.stderr))
      copied <- attempt(destination)(copyOutputs(produced, destination))
    yield RenderingResult(copied, output.stdout, output.stderr)

  /** Plain `score.ext` first, then numbered pages in numeric order (page 10 after page 2). */
  private def findOutputs(workDir: Path, format: OutputFormat): List[Path] =
    val number = "\\d+".r
    def key(p: Path): (Int, Int, String) =
      val name = p.getFileName.toString
      val rest = name.drop(baseName.length)
      (if rest.startsWith(".") then 0 else 1, number.findFirstIn(rest).fold(0)(_.toInt), name)
    Using.resource(Files.list(workDir)) { stream =>
      stream.iterator.asScala.filter { p =>
        val name = p.getFileName.toString
        name.startsWith(baseName) && format.extensions.exists(e => name.toLowerCase.endsWith(s".$e"))
      }.toList.sortBy(key)
    }

  /** One output goes exactly to `destination`; several (e.g. SVG pages) keep their suffix after the target's base name. */
  private def copyOutputs(produced: List[Path], destination: Path): List[Path] =
    Option(destination.toAbsolutePath.getParent).foreach(Files.createDirectories(_))
    val targetName = destination.getFileName.toString
    val stem = targetName.lastIndexOf('.') match
      case -1 => targetName
      case i  => targetName.substring(0, i)
    produced.map { file =>
      val dest =
        if produced.size == 1 then destination
        else destination.resolveSibling(stem + file.getFileName.toString.drop(baseName.length))
      Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING)
      dest
    }

  private def deleteRecursively(dir: Path): Unit =
    try
      Using.resource(Files.walk(dir)) { stream =>
        stream.sorted(java.util.Comparator.reverseOrder[Path]()).forEach(p => Files.deleteIfExists(p): Unit)
      }
    catch case NonFatal(_) => ()
