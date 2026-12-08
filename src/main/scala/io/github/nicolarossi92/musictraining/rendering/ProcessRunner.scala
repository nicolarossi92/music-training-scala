package io.github.nicolarossi92.musictraining.rendering

import java.io.{IOException, InputStream}
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import java.util.concurrent.TimeUnit
import scala.concurrent.duration.FiniteDuration
import scala.jdk.CollectionConverters.*

/** What a finished external process printed and returned. */
final case class ProcessOutput(exitCode: Int, stdout: String, stderr: String)

/** Runs an external command. The seam that lets rendering be tested without LilyPond. */
trait ProcessRunner:
  /** Runs `command` (program first, then arguments, never through a shell) in `workingDirectory`. */
  def run(command: List[String], workingDirectory: Path, timeout: FiniteDuration): Either[RenderingError, ProcessOutput]

/** Runs real processes. Arguments are passed as a list, so paths with spaces or quotes are safe. */
object SystemProcessRunner extends ProcessRunner:

  private final class Collector(stream: InputStream) extends Thread:
    setDaemon(true)
    @volatile private var bytes = Array.emptyByteArray
    override def run(): Unit =
      try bytes = stream.readAllBytes()
      catch case _: IOException => ()
    def text: String = new String(bytes, StandardCharsets.UTF_8)

  def run(command: List[String], workingDirectory: Path, timeout: FiniteDuration): Either[RenderingError, ProcessOutput] =
    val process =
      try Right(new ProcessBuilder(command.asJava).directory(workingDirectory.toFile).start())
      catch case e: IOException => Left(RenderingError.ProcessStartFailed(e))

    process.flatMap { p =>
      p.getOutputStream.close()
      val out = new Collector(p.getInputStream)
      val err = new Collector(p.getErrorStream)
      out.start()
      err.start()
      try
        if p.waitFor(timeout.toMillis, TimeUnit.MILLISECONDS) then
          out.join()
          err.join()
          Right(ProcessOutput(p.exitValue, out.text, err.text))
        else
          kill(p)
          Left(RenderingError.Timeout(timeout))
      catch
        case e: InterruptedException =>
          kill(p)
          Thread.currentThread().interrupt()
          Left(RenderingError.ProcessStartFailed(e))
    }

  private def kill(p: Process): Unit =
    p.descendants().forEach(d => d.destroyForcibly(): Unit)
    p.destroyForcibly()
    p.waitFor(5, TimeUnit.SECONDS)

/** Finds the LilyPond executable. */
object ExecutableLocator:

  /** The configured executable if it exists, otherwise the first `lilypond` found on `searchPath`. */
  def locate(
      configured: Option[Path],
      searchPath: String = Option(System.getenv("PATH")).getOrElse(""),
      windows: Boolean = System.getProperty("os.name", "").toLowerCase.startsWith("windows")
  ): Either[RenderingError, Path] =
    configured match
      case Some(path) =>
        if Files.isRegularFile(path) then Right(path)
        else Left(RenderingError.LilyPondNotFound(s"configured executable $path does not exist"))
      case None =>
        val names = if windows then List("lilypond.exe", "lilypond.bat", "lilypond.cmd") else List("lilypond")
        val separator = java.io.File.pathSeparator
        val candidates =
          for
            dir <- searchPath.split(separator).toList.map(_.trim.stripPrefix("\"").stripSuffix("\"")).filter(_.nonEmpty)
            name <- names
          yield
            try Some(java.nio.file.Paths.get(dir).resolve(name))
            catch case _: java.nio.file.InvalidPathException => None
        candidates.flatten
          .find(Files.isRegularFile(_))
          .toRight(RenderingError.LilyPondNotFound("no lilypond executable on the PATH"))
