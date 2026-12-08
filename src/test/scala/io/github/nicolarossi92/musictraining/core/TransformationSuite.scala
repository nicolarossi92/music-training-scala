package io.github.nicolarossi92.musictraining.core

import io.github.nicolarossi92.musictraining.dsl.*
import munit.ScalaCheckSuite
import org.scalacheck.{Arbitrary, Gen}
import org.scalacheck.Prop.forAll

class TransformationSuite extends ScalaCheckSuite:

  private val melody = C4.quarter andThen D4.quarter andThen E4.eighth andThen F4.eighth andThen G4.half

  private def pitchesOf(m: Music): List[Pitch] = m.events.toList.flatMap(_.pitches)
  private def durationsOf(m: Music): List[Duration] = m.events.toList.map(_.duration)

  test("transpose by semitones") {
    assertEquals(pitchesOf(melody.transpose(2)), List(D4, E4, F4.sharp, G4, A4))
    assertEquals(pitchesOf(melody.transpose(-12)), List(C3, D3, E3, F3, G3))
  }

  test("transpose by interval keeps spelling correct") {
    assertEquals(C4.transpose(Interval.MajorThird), Some(E4))
    assertEquals(C4.transpose(Interval.AugmentedFourth), Some(F4.sharp))
    assertEquals(C4.transpose(Interval.DiminishedFifth), Some(G4.flat))
    assertEquals(B3.transpose(Interval.MinorThird), Some(D4))
    assertEquals(E4.transpose(Interval.PerfectFifth.down), Some(A3))
    assertEquals(F4.sharp.transpose(Interval.MajorSecond), Some(G4.sharp))
  }

  test("transposition outside the octave range fails loudly") {
    intercept[IllegalArgumentException](C8.quarter.transpose(24))
    intercept[IllegalArgumentException](C0.quarter.transpose(-30))
    assertEquals(C8.transposeSemitones(24), None)
  }

  test("retrograde reverses order and keeps duration") {
    val r = melody.retrograde
    assertEquals(pitchesOf(r), List(G4, F4, E4, D4, C4))
    assertEquals(r.duration, melody.duration)
  }

  test("retrograde swaps crescendo and diminuendo and reverses ties") {
    val m = (C4.quarter andThen D4.quarter).crescendo
    assertEquals(m.retrograde, Music.Spanned(Span.Diminuendo, (D4.quarter andThen C4.quarter)))
    val tied = C4.quarter tiedTo D4.quarter
    assertEquals(tied.retrograde, Music.Tied(Music.Event(D4.quarter), Music.Event(C4.quarter)))
  }

  test("inversion mirrors around an axis") {
    assertEquals(pitchesOf(melody.invert(C4)), List(C4, B3.flat, A3.flat, G3, F3))
    assertEquals(pitchesOf((E4.quarter andThen G4.quarter).invert(E4)), List(E4, C4.sharp))
  }

  test("augmentation and diminution scale every duration") {
    assertEquals(durationsOf(melody.augment), List(Duration.Half, Duration.Half, Duration.Quarter, Duration.Quarter, Duration.Whole))
    assertEquals(melody.augment.duration, melody.duration * Rational(2))
    assertEquals(melody.diminish.duration, melody.duration / Rational(2))
    intercept[IllegalArgumentException](C4.breve.augment)
    intercept[IllegalArgumentException](C4.hundredTwentyEighth.diminish)
  }

  test("expandRepeats writes repeats out") {
    val bar = C4.quarter andThen D4.quarter
    val plain = bar.withRepeatSigns(2)
    assertEquals(plain.expandRepeats, bar repeat 2)
    assertEquals(plain.duration, bar.duration * Rational(2))
    val volta = bar.withRepeatSigns(2, Music.Event(E4.half), Music.Event(G4.half))
    assertEquals(volta.expandRepeats, bar andThen E4.half andThen bar andThen G4.half)
    assertEquals(volta.duration, volta.expandRepeats.duration)
  }

  test("mapFirstEvent and mapLastEvent target the right events") {
    val m = (C4.quarter andThen D4.quarter) alongside (E4.half)
    val first = m.mapFirstEvent(e => e.withExpression(e.expression.withText("x")))
    assertEquals(first.events.count(_.expression.text.isDefined), 2)
    val last = melody.mapLastEvent(e => e.withExpression(e.expression.withText("x")))
    assertEquals(last.events.last.expression.text, Some("x"))
    assertEquals(last.events.count(_.expression.text.isDefined), 1)
  }

  private val genMusic: Gen[Music] =
    for
      notes <- Gen.listOfN(5, Gen.zip(Gen.choose(2, 6), Gen.oneOf(PitchClass.values.toSeq)))
      durations <- Gen.listOfN(5, Gen.oneOf(Duration.Half, Duration.Quarter, Duration.Eighth.dotted, Duration.Sixteenth))
    yield Music.sequence(notes.zip(durations).map { case ((oct, pc), d) =>
      Music.Event(Note(Pitch(pc, Accidental.Natural, Octave.fromInt(oct).get), d))
    }*)

  private given Arbitrary[Music] = Arbitrary(genMusic)

  property("retrograde is an involution that preserves duration") {
    forAll { (m: Music) =>
      m.retrograde.retrograde == m && m.retrograde.duration == m.duration
    }
  }

  property("transposing up and back down restores natural pitches") {
    forAll(genMusic, Gen.choose(-12, 12)) { (m, n) =>
      m.transpose(n).transpose(-n) == m
    }
  }

  property("transposition and inversion never change rhythm") {
    forAll(genMusic, Gen.choose(-12, 12)) { (m, n) =>
      durationsOf(m.transpose(n)) == durationsOf(m) && durationsOf(m.invert(C4)) == durationsOf(m)
    }
  }

  property("inversion around the same axis twice is the identity on sounding pitches") {
    forAll { (m: Music) =>
      pitchesOf(m.invert(C4).invert(C4)).map(_.midi) == pitchesOf(m).map(_.midi)
    }
  }

  property("augment then diminish restores the music") {
    forAll(genMusic.map(_.diminish)) { (m: Music) => m.augment.diminish == m }
  }
