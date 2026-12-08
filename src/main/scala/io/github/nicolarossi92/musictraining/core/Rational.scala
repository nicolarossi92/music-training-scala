package io.github.nicolarossi92.musictraining.core

/** An exact rational number, always stored in lowest terms with a positive denominator.
  *
  * Used to represent musical durations (as fractions of a whole note) without floating-point error.
  */
final case class Rational private (numerator: BigInt, denominator: BigInt) extends Ordered[Rational]:

  def +(that: Rational): Rational =
    Rational(numerator * that.denominator + that.numerator * denominator, denominator * that.denominator)

  def -(that: Rational): Rational = this + (-that)

  def *(that: Rational): Rational =
    Rational(numerator * that.numerator, denominator * that.denominator)

  /** @throws ArithmeticException if `that` is zero */
  def /(that: Rational): Rational = this * that.reciprocal

  def unary_- : Rational = new Rational(-numerator, denominator)

  /** @throws ArithmeticException if this is zero */
  def reciprocal: Rational = Rational(denominator, numerator)

  def abs: Rational = if numerator.signum < 0 then -this else this

  def signum: Int = numerator.signum

  def isZero: Boolean = numerator.signum == 0

  def isWhole: Boolean = denominator == BigInt(1)

  def max(that: Rational): Rational = if this >= that then this else that

  def min(that: Rational): Rational = if this <= that then this else that

  def compare(that: Rational): Int =
    (numerator * that.denominator).compare(that.numerator * denominator)

  def toDouble: Double = BigDecimal(numerator).toDouble / BigDecimal(denominator).toDouble

  override def toString: String =
    if isWhole then numerator.toString else s"$numerator/$denominator"

object Rational:

  val Zero: Rational = new Rational(BigInt(0), BigInt(1))
  val One: Rational = new Rational(BigInt(1), BigInt(1))

  /** Builds a normalised rational.
    *
    * @throws ArithmeticException if `denominator` is zero
    */
  def apply(numerator: BigInt, denominator: BigInt): Rational =
    if denominator.signum == 0 then throw new ArithmeticException("Rational with zero denominator")
    else
      val gcd = numerator.gcd(denominator)
      val sign = denominator.signum
      new Rational((numerator / gcd) * sign, (denominator / gcd).abs)

  def apply(numerator: Long, denominator: Long): Rational =
    apply(BigInt(numerator), BigInt(denominator))

  def apply(whole: Long): Rational = new Rational(BigInt(whole), BigInt(1))

  def sum(values: Iterable[Rational]): Rational = values.foldLeft(Zero)(_ + _)

  given Ordering[Rational] = Ordering.ordered[Rational]
