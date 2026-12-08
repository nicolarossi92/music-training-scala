package io.github.nicolarossi92.musictraining.core

/** A named musical line: one voice of a staff. */
final case class Voice(name: Option[String], music: Music)

/** A group of bars with a name, e.g. "Theme". Transparent for output: it is a labelled [[Music]]. */
final case class Phrase(name: String, music: Music)

/** A group of events that fills one measure. */
final case class Measure(music: Music):
  def toMusic: Music = Music.Bar(music)

/** One element of a score's top-level layout. */
sealed trait ScoreElement

/** A single staff holding one or more voices.
  *
  * @param time   the time signature, or `None` for unmetered music
  * @param pickup the length of an opening incomplete bar (anacrusis), if any
  */
final case class Staff(
    name: String,
    clef: Clef = Clef.Treble,
    key: Key = Key.CMajor,
    time: Option[TimeSignature] = None,
    pickup: Option[Duration] = None,
    voices: List[Voice] = Nil
) extends ScoreElement

/** An upper and a lower staff joined by a brace. */
final case class PianoStaff(name: String, upper: Staff, lower: Staff) extends ScoreElement

/** Several elements joined by a bracket. */
final case class StaffGroup(name: String, elements: List[ScoreElement]) extends ScoreElement

/** A complete score. */
final case class Score(
    title: String,
    composer: Option[String] = None,
    metadata: List[(String, String)] = Nil,
    elements: List[ScoreElement] = Nil
):
  /** Every staff of the score, in order, looking inside piano staves and groups. */
  def staves: List[Staff] =
    def go(element: ScoreElement): List[Staff] = element match
      case s: Staff                  => List(s)
      case PianoStaff(_, upper, lower) => List(upper, lower)
      case StaffGroup(_, elements)   => elements.flatMap(go)
    elements.flatMap(go)
