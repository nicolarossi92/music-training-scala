package io.github.nicolarossi92.musictraining.core

/** The written note value of a duration, as a power-of-two fraction of a whole note. */
enum BaseValue(val value: Rational):
  case Breve extends BaseValue(Rational(2))
  case Whole extends BaseValue(Rational(1))
  case Half extends BaseValue(Rational(1, 2))
  case Quarter extends BaseValue(Rational(1, 4))
  case Eighth extends BaseValue(Rational(1, 8))
  case Sixteenth extends BaseValue(Rational(1, 16))
  case ThirtySecond extends BaseValue(Rational(1, 32))
  case SixtyFourth extends BaseValue(Rational(1, 64))
  case HundredTwentyEighth extends BaseValue(Rational(1, 128))

  /** The next longer value, if any. */
  def longer: Option[BaseValue] = if ordinal == 0 then None else Some(BaseValue.fromOrdinal(ordinal - 1))

  /** The next shorter value, if any. */
  def shorter: Option[BaseValue] =
    if ordinal == BaseValue.values.length - 1 then None else Some(BaseValue.fromOrdinal(ordinal + 1))

/** Number of augmentation dots applied to a [[BaseValue]]. */
enum Dots(val count: Int):
  case Undotted extends Dots(0)
  case Dotted extends Dots(1)
  case DoubleDotted extends Dots(2)

  /** Factor by which the dots lengthen the base value: 1, 3/2 or 7/4. */
  def multiplier: Rational = Rational(2) - Rational(1, 1L << count)

/** A tuplet ratio: `actual` notes are played in the time normally taken by `normal` notes. */
final case class Tuplet private (actual: Int, normal: Int):

  /** Factor applied to the written duration of each note: `normal / actual`. */
  def scale: Rational = Rational(normal.toLong, actual.toLong)

object Tuplet:

  /** Both counts must be strictly positive and differ from each other. */
  def of(actual: Int, normal: Int): Either[String, Tuplet] =
    if actual <= 0 || normal <= 0 then Left(s"Tuplet counts must be positive, got $actual:$normal")
    else if actual == normal then Left(s"Tuplet $actual:$normal does not alter the duration")
    else Right(new Tuplet(actual, normal))

  val Triplet: Tuplet = new Tuplet(3, 2)
  val Quintuplet: Tuplet = new Tuplet(5, 4)
  val Sextuplet: Tuplet = new Tuplet(6, 4)
  val Septuplet: Tuplet = new Tuplet(7, 4)

  /** True when `run` (written durations, all in `tuplet`) forms a whole number of tuplet groups.
    *
    * A group spans `actual` units of its shortest written value, e.g. three triplet eighths, or a triplet
    * quarter followed by a triplet eighth.
    */
  def isComplete(run: Seq[Duration], tuplet: Tuplet): Boolean =
    run.nonEmpty && {
      val written = run.map(d => d.base.value * d.dots.multiplier)
      val ratio = Rational.sum(written) / written.min
      ratio.isWhole && ratio.numerator % BigInt(tuplet.actual) == 0
    }

/** The length of a musical event.
  *
  * The written form (base value, dots, tuplet) is preserved so it can be engraved faithfully,
  * while [[value]] gives the exact length as a fraction of a whole note.
  */
final case class Duration(base: BaseValue, dots: Dots = Dots.Undotted, tuplet: Option[Tuplet] = None)
    extends Ordered[Duration]:

  def value: Rational =
    val written = base.value * dots.multiplier
    tuplet.fold(written)(t => written * t.scale)

  def dotted: Duration = copy(dots = Dots.Dotted)

  def doubleDotted: Duration = copy(dots = Dots.DoubleDotted)

  def inTuplet(t: Tuplet): Duration = copy(tuplet = Some(t))

  /** Doubles the length by moving to the next longer written value. None for a breve. */
  def doubled: Option[Duration] = base.longer.map(b => copy(base = b))

  /** Halves the length by moving to the next shorter written value. None for a 128th. */
  def halved: Option[Duration] = base.shorter.map(b => copy(base = b))

  def compare(that: Duration): Int = value.compare(that.value)

object Duration:

  val Breve: Duration = Duration(BaseValue.Breve)
  val Whole: Duration = Duration(BaseValue.Whole)
  val Half: Duration = Duration(BaseValue.Half)
  val Quarter: Duration = Duration(BaseValue.Quarter)
  val Eighth: Duration = Duration(BaseValue.Eighth)
  val Sixteenth: Duration = Duration(BaseValue.Sixteenth)
  val ThirtySecond: Duration = Duration(BaseValue.ThirtySecond)
  val SixtyFourth: Duration = Duration(BaseValue.SixtyFourth)
  val HundredTwentyEighth: Duration = Duration(BaseValue.HundredTwentyEighth)

  /** Finds the simplest (fewest dots) untupleted written form whose length is exactly `length`. */
  def fromValue(length: Rational): Option[Duration] =
    val candidates =
      for
        dots <- Dots.values.iterator
        base <- BaseValue.values.iterator
        duration = Duration(base, dots)
        if duration.value == length
      yield duration
    candidates.nextOption()

  /** Total length of a sequence of durations, exactly. */
  def total(durations: Iterable[Duration]): Rational = Rational.sum(durations.map(_.value))
