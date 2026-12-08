package io.github.nicolarossi92.musictraining.core

/** A note name with an optional accidental, e.g. the tonic of a key. */
final case class NoteName(pitchClass: PitchClass, accidental: Accidental = Accidental.Natural)

enum Mode:
  case Major, Minor

/** A key signature: a tonic and a mode. */
final case class Key(tonic: NoteName, mode: Mode)

object Key:
  val CMajor: Key = Key(NoteName(PitchClass.C), Mode.Major)

enum Clef:
  case Treble, Bass, Alto, Tenor

/** A time signature such as 3/4. Construction is unchecked; `Validator` reports invalid ones. */
final case class TimeSignature(numerator: Int, denominator: Int):

  /** Length of one bar as a fraction of a whole note. Only meaningful for valid signatures. */
  def barDuration: Rational = Rational(numerator.toLong, denominator.toLong)

  /** A positive numerator and a power-of-two denominator between 1 and 128. */
  def isValid: Boolean =
    numerator > 0 && denominator >= 1 && denominator <= 128 && (denominator & (denominator - 1)) == 0
