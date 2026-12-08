package io.github.nicolarossi92.musictraining.dsl

import io.github.nicolarossi92.musictraining.core.{
  Clef, Duration, Key, Mode, NoteName, PianoStaff, PitchClass, Score, ScoreElement, Staff, StaffGroup, TimeSignature, Voice
}

val Treble: Clef = Clef.Treble
val Bass: Clef = Clef.Bass
val Alto: Clef = Clef.Alto
val Tenor: Clef = Clef.Tenor

val Major: Mode = Mode.Major
val Minor: Mode = Mode.Minor

val C: NoteName = NoteName(PitchClass.C)
val D: NoteName = NoteName(PitchClass.D)
val E: NoteName = NoteName(PitchClass.E)
val F: NoteName = NoteName(PitchClass.F)
val G: NoteName = NoteName(PitchClass.G)
val A: NoteName = NoteName(PitchClass.A)
val B: NoteName = NoteName(PitchClass.B)

// Italian aliases, e.g. withKey(Re, Minore)
val Do: NoteName = C
val Re: NoteName = D
val Mi: NoteName = E
val Fa: NoteName = F
val Sol: NoteName = G
val La: NoteName = A
val Si: NoteName = B

val Maggiore: Mode = Major
val Minore: Mode = Minor

/** Starts a score: `score("Title") by "Composer" containing (staff1, staff2)`. */
def score(title: String): Score = Score(title)

extension (s: Score)
  infix def by(composer: String): Score = s.copy(composer = Some(composer))

  /** Adds a header field such as `"subtitle"`; only LilyPond header names are accepted by validation. */
  def withMetadata(key: String, value: String): Score = s.copy(metadata = s.metadata :+ (key -> value))

  infix def containing(elements: ScoreElement*): Score = s.copy(elements = s.elements ++ elements)

/** A staff with the defaults: treble clef, C major, no time signature (unmetered music). */
def staff(name: String): Staff = Staff(name)

extension (s: Staff)
  def withClef(clef: Clef): Staff = s.copy(clef = clef)
  def withKey(tonic: NoteName, mode: Mode): Staff = s.copy(key = Key(tonic, mode))
  def withTime(numerator: Int, denominator: Int): Staff = s.copy(time = Some(TimeSignature(numerator, denominator)))

  /** An opening incomplete bar of the given length. */
  def withPickup(length: Duration): Staff = s.copy(pickup = Some(length))

  /** Adds a voice. Calling it several times gives a multi-voice staff. */
  def playing[A](music: A)(using t: ToMusic[A]): Staff = s.copy(voices = s.voices :+ Voice(None, t.music(music)))

  def playingVoice[A](name: String, music: A)(using t: ToMusic[A]): Staff =
    s.copy(voices = s.voices :+ Voice(Some(name), t.music(music)))

def pianoStaff(name: String, upper: Staff, lower: Staff): PianoStaff = PianoStaff(name, upper, lower)

def staffGroup(name: String, elements: ScoreElement*): StaffGroup = StaffGroup(name, elements.toList)
