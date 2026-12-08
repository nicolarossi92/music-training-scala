package io.github.nicolarossi92.musictraining.core

import munit.ScalaCheckSuite
import org.scalacheck.Prop.forAll

import Generators.given

class PitchSuite extends ScalaCheckSuite:

  private def pitch(pc: PitchClass, acc: Accidental, octave: Int): Pitch =
    Pitch(pc, acc, Octave.fromInt(octave).get)

  test("middle C is MIDI 60 and A4 is MIDI 69") {
    assertEquals(pitch(PitchClass.C, Accidental.Natural, 4).midi, 60)
    assertEquals(pitch(PitchClass.A, Accidental.Natural, 4).midi, 69)
  }

  test("accidentals shift the MIDI number") {
    assertEquals(pitch(PitchClass.C, Accidental.Sharp, 4).midi, 61)
    assertEquals(pitch(PitchClass.D, Accidental.Flat, 4).midi, 61)
    assertEquals(pitch(PitchClass.C, Accidental.DoubleSharp, 4).midi, 62)
    assertEquals(pitch(PitchClass.E, Accidental.DoubleFlat, 4).midi, 62)
  }

  test("C-flat and B-sharp cross the octave boundary") {
    assertEquals(pitch(PitchClass.C, Accidental.Flat, 4).midi, 59)
    assertEquals(pitch(PitchClass.B, Accidental.Sharp, 3).midi, 60)
  }

  test("enharmonic spellings are equal in sound but distinct values") {
    val cSharp = pitch(PitchClass.C, Accidental.Sharp, 4)
    val dFlat = pitch(PitchClass.D, Accidental.Flat, 4)
    assert(cSharp.isEnharmonicWith(dFlat))
    assertNotEquals(cSharp, dFlat)
  }

  test("octave literals are checked at compile time") {
    assertEquals(Octave(4).number, 4)
    assert(compileErrors("Octave(12)").contains("Octave must be between"))
  }

  test("octave runtime construction is range-checked") {
    assertEquals(Octave.fromInt(10), None)
    assertEquals(Octave.fromInt(-2), None)
    assertEquals(Octave.fromInt(9).map(_.number), Some(9))
  }

  property("ordering is a total order consistent with equality") {
    forAll { (a: Pitch, b: Pitch) =>
      val ord = summon[Ordering[Pitch]]
      (ord.compare(a, b) == 0) == (a == b) && ord.compare(a, b).sign == -ord.compare(b, a).sign
    }
  }

  property("ordering respects sounding pitch") {
    forAll { (a: Pitch, b: Pitch) =>
      a.midi >= b.midi || summon[Ordering[Pitch]].lt(a, b)
    }
  }
