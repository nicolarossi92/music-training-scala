package io.github.nicolarossi92.musictraining.core

import munit.FunSuite

class MusicalEventSuite extends FunSuite:

  private val c4 = Pitch(PitchClass.C, Accidental.Natural, Octave(4))
  private val e4 = Pitch(PitchClass.E, Accidental.Natural, Octave(4))
  private val g4 = Pitch(PitchClass.G, Accidental.Natural, Octave(4))

  test("events expose their duration and can be re-timed") {
    assertEquals(Note(c4, Duration.Quarter).duration, Duration.Quarter)
    assertEquals(Rest(Duration.Half).withDuration(Duration.Whole), Rest(Duration.Whole))
    assertEquals(Note(c4, Duration.Quarter).withDuration(Duration.Eighth), Note(c4, Duration.Eighth))
  }

  test("a chord keeps its pitches in order and has at least one") {
    val chord = Chord.of(Duration.Half, c4, e4, g4)
    assertEquals(chord.pitches, List(c4, e4, g4))
    assertEquals(Chord.of(Duration.Half, c4).pitches, List(c4))
  }

  test("fromPitches rejects an empty chord") {
    assertEquals(Chord.fromPitches(Nil, Duration.Half), None)
    assertEquals(Chord.fromPitches(List(c4, e4), Duration.Half), Some(Chord(c4, List(e4), Duration.Half)))
  }

  test("pattern matching over events is exhaustive") {
    def describe(e: MusicalEvent): String = e match
      case Note(_, _, _)     => "note"
      case Rest(_, _)        => "rest"
      case Chord(_, _, _, _) => "chord"
    assertEquals(
      List(Note(c4, Duration.Quarter), Rest(Duration.Quarter), Chord.of(Duration.Quarter, c4, e4)).map(describe),
      List("note", "rest", "chord")
    )
  }
