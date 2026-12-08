package io.github.nicolarossi92.musictraining.rendering

import io.github.nicolarossi92.musictraining.validation.ValidationReport

import java.nio.file.Path
import scala.concurrent.duration.FiniteDuration

/** Why rendering failed. Rendering never throws for expected failures; it returns one of these. */
enum RenderingError:
  case LilyPondNotFound(searched: String)
  case InvalidScore(report: ValidationReport)
  case IoFailure(path: Path, cause: Throwable)
  case Timeout(after: FiniteDuration)
  case ProcessFailed(exitCode: Int, stdout: String, stderr: String)
  case OutputNotProduced(format: OutputFormat, stderr: String)
  case ProcessStartFailed(cause: Throwable)
  case UnsupportedOutput(path: Path)

  def message: String = this match
    case LilyPondNotFound(s) =>
      s"LilyPond was not found ($s). Install it from https://lilypond.org or set RenderingConfig.executable"
    case InvalidScore(report)        => s"the score is not valid:\n$report"
    case IoFailure(path, cause)      => s"cannot access $path: ${cause.getMessage}"
    case Timeout(after)              => s"LilyPond did not finish within $after"
    case ProcessFailed(code, _, err) => s"LilyPond exited with code $code:\n$err"
    case OutputNotProduced(f, err)   => s"LilyPond did not produce $f output:\n$err"
    case ProcessStartFailed(cause)   => s"cannot start LilyPond: ${cause.getMessage}"
    case UnsupportedOutput(path)     => s"cannot tell the output format from $path; use .pdf, .svg, .mid, .midi or .ly"
