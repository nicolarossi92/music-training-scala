package io.github.nicolarossi92.musictraining.dsl

import io.github.nicolarossi92.musictraining.core.{Accidental, NoteName, Octave, Pitch, PitchClass}

private def naturalPitch(pitchClass: PitchClass, octave: Octave): Pitch =
  Pitch(pitchClass, Accidental.Natural, octave)

val C0: Pitch = naturalPitch(PitchClass.C, Octave(0))
val D0: Pitch = naturalPitch(PitchClass.D, Octave(0))
val E0: Pitch = naturalPitch(PitchClass.E, Octave(0))
val F0: Pitch = naturalPitch(PitchClass.F, Octave(0))
val G0: Pitch = naturalPitch(PitchClass.G, Octave(0))
val A0: Pitch = naturalPitch(PitchClass.A, Octave(0))
val B0: Pitch = naturalPitch(PitchClass.B, Octave(0))

val C1: Pitch = naturalPitch(PitchClass.C, Octave(1))
val D1: Pitch = naturalPitch(PitchClass.D, Octave(1))
val E1: Pitch = naturalPitch(PitchClass.E, Octave(1))
val F1: Pitch = naturalPitch(PitchClass.F, Octave(1))
val G1: Pitch = naturalPitch(PitchClass.G, Octave(1))
val A1: Pitch = naturalPitch(PitchClass.A, Octave(1))
val B1: Pitch = naturalPitch(PitchClass.B, Octave(1))

val C2: Pitch = naturalPitch(PitchClass.C, Octave(2))
val D2: Pitch = naturalPitch(PitchClass.D, Octave(2))
val E2: Pitch = naturalPitch(PitchClass.E, Octave(2))
val F2: Pitch = naturalPitch(PitchClass.F, Octave(2))
val G2: Pitch = naturalPitch(PitchClass.G, Octave(2))
val A2: Pitch = naturalPitch(PitchClass.A, Octave(2))
val B2: Pitch = naturalPitch(PitchClass.B, Octave(2))

val C3: Pitch = naturalPitch(PitchClass.C, Octave(3))
val D3: Pitch = naturalPitch(PitchClass.D, Octave(3))
val E3: Pitch = naturalPitch(PitchClass.E, Octave(3))
val F3: Pitch = naturalPitch(PitchClass.F, Octave(3))
val G3: Pitch = naturalPitch(PitchClass.G, Octave(3))
val A3: Pitch = naturalPitch(PitchClass.A, Octave(3))
val B3: Pitch = naturalPitch(PitchClass.B, Octave(3))

val C4: Pitch = naturalPitch(PitchClass.C, Octave(4))
val D4: Pitch = naturalPitch(PitchClass.D, Octave(4))
val E4: Pitch = naturalPitch(PitchClass.E, Octave(4))
val F4: Pitch = naturalPitch(PitchClass.F, Octave(4))
val G4: Pitch = naturalPitch(PitchClass.G, Octave(4))
val A4: Pitch = naturalPitch(PitchClass.A, Octave(4))
val B4: Pitch = naturalPitch(PitchClass.B, Octave(4))

val C5: Pitch = naturalPitch(PitchClass.C, Octave(5))
val D5: Pitch = naturalPitch(PitchClass.D, Octave(5))
val E5: Pitch = naturalPitch(PitchClass.E, Octave(5))
val F5: Pitch = naturalPitch(PitchClass.F, Octave(5))
val G5: Pitch = naturalPitch(PitchClass.G, Octave(5))
val A5: Pitch = naturalPitch(PitchClass.A, Octave(5))
val B5: Pitch = naturalPitch(PitchClass.B, Octave(5))

val C6: Pitch = naturalPitch(PitchClass.C, Octave(6))
val D6: Pitch = naturalPitch(PitchClass.D, Octave(6))
val E6: Pitch = naturalPitch(PitchClass.E, Octave(6))
val F6: Pitch = naturalPitch(PitchClass.F, Octave(6))
val G6: Pitch = naturalPitch(PitchClass.G, Octave(6))
val A6: Pitch = naturalPitch(PitchClass.A, Octave(6))
val B6: Pitch = naturalPitch(PitchClass.B, Octave(6))

val C7: Pitch = naturalPitch(PitchClass.C, Octave(7))
val D7: Pitch = naturalPitch(PitchClass.D, Octave(7))
val E7: Pitch = naturalPitch(PitchClass.E, Octave(7))
val F7: Pitch = naturalPitch(PitchClass.F, Octave(7))
val G7: Pitch = naturalPitch(PitchClass.G, Octave(7))
val A7: Pitch = naturalPitch(PitchClass.A, Octave(7))
val B7: Pitch = naturalPitch(PitchClass.B, Octave(7))

val C8: Pitch = naturalPitch(PitchClass.C, Octave(8))
val D8: Pitch = naturalPitch(PitchClass.D, Octave(8))
val E8: Pitch = naturalPitch(PitchClass.E, Octave(8))
val F8: Pitch = naturalPitch(PitchClass.F, Octave(8))
val G8: Pitch = naturalPitch(PitchClass.G, Octave(8))
val A8: Pitch = naturalPitch(PitchClass.A, Octave(8))
val B8: Pitch = naturalPitch(PitchClass.B, Octave(8))

extension (pitch: Pitch)
  def sharp: Pitch = pitch.copy(accidental = Accidental.Sharp)
  def flat: Pitch = pitch.copy(accidental = Accidental.Flat)
  def doubleSharp: Pitch = pitch.copy(accidental = Accidental.DoubleSharp)
  def doubleFlat: Pitch = pitch.copy(accidental = Accidental.DoubleFlat)
  def natural: Pitch = pitch.copy(accidental = Accidental.Natural)
  def diesis: Pitch = pitch.sharp
  def bemolle: Pitch = pitch.flat
  def doppioDiesis: Pitch = pitch.doubleSharp
  def doppioBemolle: Pitch = pitch.doubleFlat
  def bequadro: Pitch = pitch.natural

/** Note names (key tonics) take accidentals too. Kept here because overloaded extensions must share a file. */
extension (name: NoteName)
  def sharp: NoteName = name.copy(accidental = Accidental.Sharp)
  def flat: NoteName = name.copy(accidental = Accidental.Flat)
  def doubleSharp: NoteName = name.copy(accidental = Accidental.DoubleSharp)
  def doubleFlat: NoteName = name.copy(accidental = Accidental.DoubleFlat)
  def natural: NoteName = name.copy(accidental = Accidental.Natural)
  def diesis: NoteName = name.sharp
  def bemolle: NoteName = name.flat
  def doppioDiesis: NoteName = name.doubleSharp
  def doppioBemolle: NoteName = name.doubleFlat
  def bequadro: NoteName = name.natural
