package io.github.nicolarossi92.musictraining.examples

import io.github.nicolarossi92.musictraining.core.*
import io.github.nicolarossi92.musictraining.dsl.*

/** Ready-made scores showing what the DSL can express. Each one is validated and serialized by the test suite. */
object Examples:

  /** 1. A C major scale in two bars of eighth notes. */
  val cMajorScale: Score =
    score("C major scale") by "Example" containing (
      staff("Piano")
        .withTime(4, 4)
        .playing(
          measure(C4.eighth andThen D4.eighth andThen E4.eighth andThen F4.eighth andThen G4.eighth andThen A4.eighth andThen B4.eighth andThen C5.eighth) andThen
            measure(C5.eighth andThen B4.eighth andThen A4.eighth andThen G4.eighth andThen F4.eighth andThen E4.eighth andThen D4.eighth andThen C4.eighth)
        )
    )

  /** 2. A simple melody (Beethoven, "Ode to Joy" theme, public domain) in 4/4. */
  val odeToJoy: Score =
    val barOne = measure(E4.quarter andThen E4.quarter andThen F4.quarter andThen G4.quarter)
    val barTwo = measure(G4.quarter andThen F4.quarter andThen E4.quarter andThen D4.quarter)
    val barThree = measure(C4.quarter andThen C4.quarter andThen D4.quarter andThen E4.quarter)
    val barFour = measure(E4.quarter.dotted andThen D4.eighth andThen D4.half)
    val barEight = measure(D4.quarter.dotted andThen C4.eighth andThen C4.half)
    score("Ode to Joy") by "Ludwig van Beethoven" containing (
      staff("Melody")
        .withKey(C, Major)
        .withTime(4, 4)
        .playing(
          barOne andThen barTwo andThen barThree andThen barFour andThen
            barOne andThen barTwo andThen barThree andThen barEight
        )
    )

  /** 3. The chord progression I – IV – V – I in C major, one chord per bar. */
  val chordProgression: Score =
    score("I - IV - V - I") containing (
      staff("Chords")
        .withTime(4, 4)
        .playing(
          measure(chord(C4, E4, G4).whole) andThen
            measure(chord(C4, F4, A4).whole) andThen
            measure(chord(B3, D4, G4).whole) andThen
            measure(chord(C4, E4, G4).whole)
        )
    )

  /** 4. Two staves joined as a piano part. */
  val pianoPiece: Score =
    val right = staff("Right hand")
      .withTime(3, 4)
      .playing(
        measure(E5.quarter andThen D5.quarter andThen C5.quarter) andThen
          measure(G4.half.dotted)
      )
    val left = staff("Left hand")
      .withClef(Bass)
      .withTime(3, 4)
      .playing(
        measure(C3.quarter andThen G3.quarter andThen E3.quarter) andThen
          measure(chord(G2, D3, G3).half.dotted)
      )
    score("Small piano piece") by "Example" containing pianoStaff("Piano", right, left)

  /** 5. Two independent voices on one staff. */
  val counterpoint: Score =
    score("Two voices") containing (
      staff("Duet")
        .withTime(4, 4)
        .playingVoice("upper", measure(E5.half andThen D5.half) andThen measure(C5.whole))
        .playingVoice("lower", measure(C4.half andThen B3.half) andThen measure(C4.whole))
    )

  /** 6. Tempo, dynamics, articulations, slurs and hairpins. */
  val expressive: Score =
    score("Expression") by "Example" containing (
      staff("Violin")
        .withTime(4, 4)
        .playing(
          tempo("Andante", Duration.Quarter, 80) andThen
            measure(C4.quarter.mp andThen D4.quarter andThen E4.quarter andThen F4.quarter).legato andThen
            measure((G4.quarter.staccato andThen G4.quarter.staccato andThen A4.quarter.accent andThen B4.quarter).crescendo) andThen
            measure(C5.half.f.fermata andThen rest.half)
        )
    )

  /** 7. A motif and three transformations of it: transposition, retrograde and inversion. */
  val transformations: Score =
    val motif = C4.quarter andThen D4.quarter andThen E4.quarter andThen G4.quarter
    score("Transformations") containing (
      staff("Motif")
        .withTime(4, 4)
        .playing(
          measure(motif) andThen
            measure(motif.transpose(7)) andThen
            measure(motif.retrograde) andThen
            measure(motif.invert(C4))
        )
    )

  /** 8. A score meant for both PDF and MIDI output, with a repeat and a tie. */
  val exportable: Score =
    score("Export") by "Example" containing (
      staff("Lead")
        .withTime(4, 4)
        .playing(
          (measure(C4.quarter andThen E4.quarter andThen G4.quarter andThen E4.quarter)
            .withRepeatSigns(2)) andThen
            measure(C4.half tiedTo C4.half) andThen
            measure(C4.whole)
        )
    )

  val all: List[(String, Score)] = List(
    "c-major-scale" -> cMajorScale,
    "ode-to-joy" -> odeToJoy,
    "chord-progression" -> chordProgression,
    "piano-piece" -> pianoPiece,
    "counterpoint" -> counterpoint,
    "expressive" -> expressive,
    "transformations" -> transformations,
    "exportable" -> exportable
  )
