package io.github.nicolarossi92.musictraining.rendering

import io.github.nicolarossi92.musictraining.lilypond.LilyPondOptions

import java.nio.file.{Path, Paths}
import scala.concurrent.duration.*

/** The kinds of file a score can be rendered to. */
enum OutputFormat(val extensions: List[String]):
  case Pdf extends OutputFormat(List("pdf"))
  case Svg extends OutputFormat(List("svg"))
  case Midi extends OutputFormat(List("mid", "midi"))

  /** The LilyPond source itself. Written without running LilyPond. */
  case LilyPondSource extends OutputFormat(List("ly"))

object OutputFormat:

  /** The format implied by a file name's extension, if any. */
  def fromPath(path: Path): Option[OutputFormat] =
    val name = path.getFileName.toString
    val dot = name.lastIndexOf('.')
    if dot < 0 then None
    else
      val extension = name.substring(dot + 1).toLowerCase
      values.find(_.extensions.contains(extension))

/** How rendering runs.
  *
  * @param executable         path to the LilyPond executable; when empty it is looked up on the `PATH`
  * @param outputDirectory    where relative output paths are resolved
  * @param timeout            how long LilyPond may run before it is stopped
  * @param keepTemporaryFiles keep the temporary working directory, e.g. to inspect LilyPond's logs
  * @param options            settings of the generated LilyPond source
  */
final case class RenderingConfig(
    executable: Option[Path] = None,
    outputDirectory: Path = Paths.get("."),
    timeout: FiniteDuration = 120.seconds,
    keepTemporaryFiles: Boolean = false,
    options: LilyPondOptions = LilyPondOptions()
)

/** What a successful rendering produced. */
final case class RenderingResult(files: List[Path], stdout: String, stderr: String)
