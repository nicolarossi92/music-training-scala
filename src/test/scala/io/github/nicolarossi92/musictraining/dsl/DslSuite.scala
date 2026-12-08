package io.github.nicolarossi92.musictraining.dsl

import io.github.nicolarossi92.musictraining.core.*
import munit.ScalaCheckSuite
import org.scalacheck.{Arbitrary, Gen}
import org.scalacheck.Prop.forAll

class DslSuite extends ScalaCheckSuite:

  test("a pitch with a duration is a Note") {
    assertEquals(C4.quarter, Note(Pitch(PitchClass.C, Accidental.Natural, Octave(4)), Duration.Quarter))
    assertEquals(A3.whole.duration, Duration.Whole)
    assertEquals(G5.thirtySecond.duration, Duration.ThirtySecond)
    assertEquals(G5.sixtyFourth.duration, Duration.SixtyFourth)
  }

  test("accidentals") {
    assertEquals(C4.sharp.midi, 61)
    assertEquals(B4.flat.midi, 70)
    assertEquals(F4.doubleSharp.midi, 67)
    assertEquals(E4.doubleFlat.midi, 62)
    assertEquals(C4.sharp.natural, C4)
  }

  test("rests") {
    assertEquals(rest.quarter, Rest(Duration.Quarter))
    assertEquals(rest.half.dotted, Rest(Duration.Half.dotted))
  }

  test("chords") {
    val c = chord(C4, E4, G4).half
    assertEquals(c, Chord(C4, List(E4, G4), Duration.Half))
    assertEquals(c.pitches, List(C4, E4, G4))
    assertEquals(chord(C4).quarter.pitches, List(C4))
  }

  test("an empty chord does not compile") {
    assert(compileErrors("chord()").nonEmpty)
  }

  test("dots and tuplets keep the event type") {
    val n: Note = C4.quarter.dotted
    assertEquals(n.duration, Duration.Quarter.dotted)
    val d: Note = C4.half.doubleDotted
    assertEquals(d.duration.value, Rational(7, 8))
    val t: Chord = chord(C4, E4).eighth.triplet
    assertEquals(t.duration.value, Rational(1, 12))
    val q: Rest = rest.sixteenth.inTuplet(Tuplet.Quintuplet)
    assertEquals(q.duration.value, Rational(1, 20))
  }

  test("a duration is only available for things that can be timed") {
    assert(compileErrors("42.quarter").nonEmpty)
  }

  test("sequential composition, as written in the README") {
    val melody =
      C4.quarter andThen
        D4.quarter andThen
        E4.eighth andThen
        F4.eighth andThen
        G4.half

    assertEquals(
      melody,
      Music.Sequence(
        Vector(
          Music.Event(C4.quarter),
          Music.Event(D4.quarter),
          Music.Event(E4.eighth),
          Music.Event(F4.eighth),
          Music.Event(G4.half)
        )
      )
    )
    assertEquals(melody.duration, Rational(5, 4))
  }

  test("single-line chain, rests and chords can be mixed") {
    val progression = chord(C4, E4, G4).half andThen rest.quarter andThen chord(G3, B3, D4).quarter
    assertEquals(progression.duration, Rational(1))
  }

  test("composing music with music flattens") {
    val a = C4.quarter andThen D4.quarter
    val b = E4.quarter andThen F4.quarter
    val both = a andThen b
    assertEquals(both, C4.quarter andThen D4.quarter andThen E4.quarter andThen F4.quarter)
    assertEquals(both.duration, Rational(1))
  }

  test("parallel composition") {
    val voiceA = C5.half andThen D5.half
    val voiceB = C4.whole
    val together = voiceA alongside voiceB
    assertEquals(together, Music.Parallel(Vector(voiceA, Music.Event(voiceB))))
    assertEquals(together.duration, Rational(1))
  }

  test("repeat") {
    val phrase = C4.quarter andThen D4.quarter
    val repeated = phrase repeat 4
    assertEquals(repeated.duration, Rational(2))
    assertEquals(repeated, Music.Sequence(Vector(C4, D4, C4, D4, C4, D4, C4, D4).map(p => Music.Event(p.quarter))))
    assertEquals(phrase repeat 1, phrase)
    assertEquals(phrase repeat 0, Music.empty)
    intercept[IllegalArgumentException](phrase repeat -1)
  }

  test("music is not built from arbitrary values") {
    assert(compileErrors("""C4.quarter andThen "x" """).nonEmpty)
    assert(compileErrors("""C4 andThen D4""").nonEmpty)
  }

  private val genEvent: Gen[Music] =
    for
      p <- Gen.oneOf(C4, D4, E4, G4, A4, B3)
      d <- Gen.oneOf(Duration.Whole, Duration.Half, Duration.Quarter, Duration.Eighth.dotted, Duration.Sixteenth)
      m <- Gen.oneOf(Music.Event(Note(p, d)), Music.Event(Rest(d)), Music.Event(Chord(p, List(E5), d)))
    yield m

  private val genMusic: Gen[Music] =
    Gen.sized(size => Gen.listOfN(size % 5, genEvent).map(Music.sequence(_*)))

  private given Arbitrary[Music] = Arbitrary(genMusic)

  property("sequential composition is associative") {
    forAll((a: Music, b: Music, c: Music) => ((a andThen b) andThen c) == (a andThen (b andThen c)))
  }

  property("empty music is the identity of sequential composition") {
    forAll { (a: Music) =>
      (Music.empty andThen a) == a && (a andThen Music.empty) == a
    }
  }

  property("duration of a sequence is the sum of its parts") {
    forAll((a: Music, b: Music) => (a andThen b).duration == a.duration + b.duration)
  }

  property("duration of parallel music is the longest part") {
    forAll((a: Music, b: Music) => (a alongside b).duration == a.duration.max(b.duration))
  }

  property("parallel composition is associative") {
    forAll((a: Music, b: Music, c: Music) => ((a alongside b) alongside c) == (a alongside (b alongside c)))
  }

  property("repeating n times multiplies the duration by n") {
    forAll(genMusic, Gen.choose(0, 8)) { (m, n) =>
      (m repeat n).duration == m.duration * Rational(n.toLong)
    }
  }

  property("repetition equals repeated sequential composition") {
    forAll(genMusic, Gen.choose(1, 6)) { (m, n) =>
      (m repeat (n + 1)) == ((m repeat n) andThen m)
    }
  }
