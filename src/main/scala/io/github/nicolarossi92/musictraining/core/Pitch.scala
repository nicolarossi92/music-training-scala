package io.github.nicolarossi92.musictraining.core

import scala.compiletime.error

/** A chromatic alteration of a note. */
enum Accidental(val semitones: Int):
  case DoubleFlat extends Accidental(-2)
  case Flat extends Accidental(-1)
  case Natural extends Accidental(0)
  case Sharp extends Accidental(1)
  case DoubleSharp extends Accidental(2)

/** One of the seven diatonic note names. */
enum PitchClass(val step: Int, val semitone: Int):
  case C extends PitchClass(0, 0)
  case D extends PitchClass(1, 2)
  case E extends PitchClass(2, 4)
  case F extends PitchClass(3, 5)
  case G extends PitchClass(4, 7)
  case A extends PitchClass(5, 9)
  case B extends PitchClass(6, 11)

/** An octave number in scientific pitch notation, where `4` is the octave starting at middle C. */
opaque type Octave = Int

object Octave:

  inline val Min = -1
  inline val Max = 9

  /** Compile-time checked construction from a literal: a value outside [[Min]]..[[Max]] does not compile.
    * Use [[fromInt]] for values only known at runtime.
    */
  inline def apply(inline n: Int): Octave =
    inline if n < Min || n > Max then error("Octave must be between -1 and 9")
    else n

  def fromInt(n: Int): Option[Octave] = if n >= Min && n <= Max then Some(n) else None

  val Middle: Octave = 4

  extension (o: Octave) def number: Int = o

  given Ordering[Octave] = Ordering.Int

/** A pitch spelled as note name, accidental and octave. Enharmonic spellings are distinct values. */
final case class Pitch(pitchClass: PitchClass, accidental: Accidental, octave: Octave):

  /** MIDI note number, where middle C (C4) is 60. May fall outside 0..127 for extreme spellings. */
  def midi: Int = 12 * (octave.number + 1) + pitchClass.semitone + accidental.semitones

  def isEnharmonicWith(that: Pitch): Boolean = midi == that.midi

  /** Position on the diatonic scale, counting every natural note name from C-1. */
  def diatonicIndex: Int = octave.number * 7 + pitchClass.step

  /** Moves by an interval, spelling the result correctly. Returns `None` if it leaves the octave range. */
  def transpose(interval: Interval): Option[Pitch] =
    Pitch.spell(diatonicIndex + interval.steps, midi + interval.semitones, interval.semitones < 0)

  /** Moves by a number of semitones, spelling with sharps going up and flats going down. */
  def transposeSemitones(semitones: Int): Option[Pitch] =
    Pitch.fromMidi(midi + semitones, preferFlats = semitones < 0)

  /** Mirrors this pitch around `axis`, both diatonically and chromatically. */
  def invert(axis: Pitch): Option[Pitch] =
    val target = 2 * axis.midi - midi
    Pitch.spell(2 * axis.diatonicIndex - diatonicIndex, target, target < midi)

object Pitch:

  /** Orders by sounding pitch, breaking enharmonic ties by spelling so the order is consistent with equality. */
  given Ordering[Pitch] =
    Ordering.by(p => (p.midi, p.pitchClass.step, p.accidental.semitones))

  private val sharpSpellings =
    Vector(
      (PitchClass.C, Accidental.Natural), (PitchClass.C, Accidental.Sharp), (PitchClass.D, Accidental.Natural),
      (PitchClass.D, Accidental.Sharp), (PitchClass.E, Accidental.Natural), (PitchClass.F, Accidental.Natural),
      (PitchClass.F, Accidental.Sharp), (PitchClass.G, Accidental.Natural), (PitchClass.G, Accidental.Sharp),
      (PitchClass.A, Accidental.Natural), (PitchClass.A, Accidental.Sharp), (PitchClass.B, Accidental.Natural)
    )

  private val flatSpellings =
    Vector(
      (PitchClass.C, Accidental.Natural), (PitchClass.D, Accidental.Flat), (PitchClass.D, Accidental.Natural),
      (PitchClass.E, Accidental.Flat), (PitchClass.E, Accidental.Natural), (PitchClass.F, Accidental.Natural),
      (PitchClass.G, Accidental.Flat), (PitchClass.G, Accidental.Natural), (PitchClass.A, Accidental.Flat),
      (PitchClass.A, Accidental.Natural), (PitchClass.B, Accidental.Flat), (PitchClass.B, Accidental.Natural)
    )

  /** The simplest spelling of a MIDI number, or `None` if outside the octave range. */
  def fromMidi(midi: Int, preferFlats: Boolean = false): Option[Pitch] =
    val spellings = if preferFlats then flatSpellings else sharpSpellings
    val (pitchClass, accidental) = spellings(Math.floorMod(midi, 12))
    Octave.fromInt(Math.floorDiv(midi, 12) - 1).map(Pitch(pitchClass, accidental, _))

  /** Spells `targetMidi` on the given diatonic position; falls back to the simplest spelling if more than a double accidental is needed. */
  private[core] def spell(diatonicIndex: Int, targetMidi: Int, preferFlats: Boolean): Option[Pitch] =
    val pitchClass = PitchClass.fromOrdinal(Math.floorMod(diatonicIndex, 7))
    val octave = Math.floorDiv(diatonicIndex, 7)
    val natural = 12 * (octave + 1) + pitchClass.semitone
    Accidental.values.find(_.semitones == targetMidi - natural) match
      case Some(accidental) => Octave.fromInt(octave).map(Pitch(pitchClass, accidental, _))
      case None             => fromMidi(targetMidi, preferFlats)
