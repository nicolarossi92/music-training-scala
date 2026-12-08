package io.github.nicolarossi92.musictraining.lilypond

/** Settings for the generated LilyPond source.
  *
  * @param version   the value written in `\version`
  * @param indent    spaces per nesting level
  * @param layout    whether to emit an empty `\layout` block (needed to produce printed output)
  * @param midi      whether to emit an empty `\midi` block (needed to produce a MIDI file)
  * @param lineWidth soft limit for the width of a line of notes
  */
final case class LilyPondOptions(
    version: String = "2.24.0",
    indent: Int = 2,
    layout: Boolean = true,
    midi: Boolean = true,
    lineWidth: Int = 80
):
  require(indent >= 0, "indent must not be negative")
  require(lineWidth > 0, "lineWidth must be positive")
