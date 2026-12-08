package io.github.nicolarossi92.musictraining.core

/** An interval in diatonic steps and semitones, e.g. a major third is `Interval(2, 4)`.
  *
  * Negative values describe downward intervals. Keeping both numbers lets transposition
  * choose the correct spelling (an augmented fourth is not a diminished fifth).
  */
final case class Interval(steps: Int, semitones: Int):
  def up: Interval = this
  def down: Interval = Interval(-steps, -semitones)

object Interval:
  val Unison: Interval = Interval(0, 0)
  val MinorSecond: Interval = Interval(1, 1)
  val MajorSecond: Interval = Interval(1, 2)
  val MinorThird: Interval = Interval(2, 3)
  val MajorThird: Interval = Interval(2, 4)
  val PerfectFourth: Interval = Interval(3, 5)
  val AugmentedFourth: Interval = Interval(3, 6)
  val DiminishedFifth: Interval = Interval(4, 6)
  val PerfectFifth: Interval = Interval(4, 7)
  val MinorSixth: Interval = Interval(5, 8)
  val MajorSixth: Interval = Interval(5, 9)
  val MinorSeventh: Interval = Interval(6, 10)
  val MajorSeventh: Interval = Interval(6, 11)
  val Octave: Interval = Interval(7, 12)
