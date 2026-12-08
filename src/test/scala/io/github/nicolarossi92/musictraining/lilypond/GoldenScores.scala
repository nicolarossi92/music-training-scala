package io.github.nicolarossi92.musictraining.lilypond

import io.github.nicolarossi92.musictraining.core.*
import io.github.nicolarossi92.musictraining.dsl.*
import io.github.nicolarossi92.musictraining.examples.Examples

/** Every score that has a golden file: the public examples plus scores that stress edge cases of the serializer. */
object GoldenScores:

  val edgeCases: List[(String, Score)] = List(
    "unmetered" -> (
      score("Free time") containing staff("Voice").playing(C4.quarter andThen D4.half.dotted andThen E4.eighth.staccato)
    ),
    "pickup" -> (
      score("Upbeat") containing staff("Melody")
        .withTime(3, 4)
        .withPickup(Duration.Quarter)
        .playing(measure(G4.quarter) andThen measure(C5.half andThen E5.quarter) andThen measure(D5.half.dotted))
    ),
    "tuplets" -> (
      score("Tuplets") containing staff("Lead")
        .withTime(4, 4)
        .playing(
          measure(C4.eighth.triplet andThen D4.eighth.triplet andThen E4.eighth.triplet andThen F4.half.dotted) andThen
            measure(C4.sixteenth.inTuplet(Tuplet.Quintuplet) andThen D4.sixteenth.inTuplet(Tuplet.Quintuplet) andThen
              E4.sixteenth.inTuplet(Tuplet.Quintuplet) andThen F4.sixteenth.inTuplet(Tuplet.Quintuplet) andThen
              G4.sixteenth.inTuplet(Tuplet.Quintuplet) andThen G4.half.dotted)
        )
    ),
    "repeats" -> (
      score("Repeats") containing staff("Lead")
        .withTime(4, 4)
        .playing(
          (measure(C4.whole) andThen measure(D4.whole)).withRepeatSigns(
            2,
            measure(E4.whole),
            measure(F4.whole)
          ) andThen measure(G4.whole)
        )
    ),
    "accidentals-and-keys" -> (
      score("Keys") containing staff("Lead")
        .withKey(D, Minor)
        .withClef(Alto)
        .withTime(2, 4)
        .playing(
          measure(C4.sharp.eighth andThen B3.flat.eighth andThen F4.doubleSharp.eighth andThen E4.doubleFlat.eighth) andThen
            measure(A3.natural.half)
        )
    ),
    "spanners-and-marks" -> (
      score("Marks") containing staff("Lead")
        .withTime(4, 4)
        .playing(
          measure((C4.quarter andThen D4.quarter andThen E4.quarter andThen F4.quarter).legato) andThen
            measure((G4.quarter andThen A4.quarter andThen B4.quarter andThen C5.quarter).phrased) andThen
            measure((C5.quarter.pp andThen B4.quarter andThen A4.quarter andThen G4.quarter.ff).diminuendo) andThen
            measure(rest.quarter.fermata andThen C4.quarter.tenuto.text("dolce") andThen D4.quarter.marcato andThen E4.quarter.staccatissimo)
        )
    ),
    "ties-and-rests" -> (
      score("Ties") containing staff("Lead")
        .withTime(4, 4)
        .playing(
          measure(C4.half andThen rest.quarter andThen D4.quarter) andThen
            measure((D4.half tiedTo D4.quarter) andThen rest.eighth andThen rest.eighth)
        )
    ),
    "tempos" -> (
      score("Tempo") containing staff("Lead")
        .withTime(4, 4)
        .playing(
          measure(tempo("Allegro") andThen C4.whole) andThen
            measure(tempo(Duration.Quarter.dotted, 60) andThen D4.whole)
        )
    ),
    "polyphony" -> (
      score("Polyphony") containing staff("Lead")
        .withTime(4, 4)
        .playing(measure((C5.half andThen D5.half) alongside (C4.whole)))
    ),
    "staff-group" -> (
      score("Quartet") containing staffGroup(
        "Strings",
        staff("Violin").withTime(4, 4).playing(measure(G5.whole)),
        staff("Cello").withClef(Bass).withTime(4, 4).playing(measure(C3.whole))
      )
    ),
    "special-characters" -> (
      (score("A \"quoted\" title \\ with backslash") by "Gabriel Fauré").withMetadata("subtitle", "Opus 1")
        containing staff("Staff \"1\"").withTime(4, 4).playing(measure(C4.whole.text("a \"b\"")))
    ),
    "extreme-durations" -> (
      score("Durations") containing (
        staff("Long").withTime(2, 1).playing(measure(C4.breve)),
        staff("Short").playing(C4.hundredTwentyEighth andThen D4.sixtyFourth andThen E4.thirtySecond)
      )
    )
  )

  val all: List[(String, Score)] = Examples.all ++ edgeCases
