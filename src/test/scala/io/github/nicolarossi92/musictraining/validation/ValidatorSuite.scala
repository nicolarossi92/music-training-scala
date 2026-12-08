package io.github.nicolarossi92.musictraining.validation

import io.github.nicolarossi92.musictraining.core.*
import io.github.nicolarossi92.musictraining.dsl.*

class ValidatorSuite extends munit.FunSuite:

  private def metered[A](music: A)(using ToMusic[A]): ValidationReport =
    (score("t") containing staff("s").withTime(4, 4).playing(music)).validate

  extension (r: ValidationReport)
    private def has(prefix: String): Boolean = r.issues.exists(_.productPrefix == prefix)

  test("a well-formed score has no issues") {
    val r = metered(measure(C4.quarter andThen D4.quarter andThen E4.quarter andThen F4.quarter) andThen measure(G4.whole))
    assertEquals(r.issues, Nil)
    assert(r.isValid)
  }

  test("an empty score is an error") {
    val r = Validator.validate(score("empty"))
    assert(r.has("EmptyScore"))
    assert(!r.isValid)
  }

  test("a staff without music is an error") {
    val r = Validator.validate(score("t") containing staff("s"))
    assert(r.has("StaffWithoutVoices"))
  }

  test("an overfull measure") {
    val r = metered(measure(C4.whole andThen D4.quarter))
    assert(r.has("OverfullMeasure"))
    assert(!r.isValid)
  }

  test("an incomplete interior measure is an error, an incomplete last one a warning") {
    val interior = metered(measure(C4.whole) andThen measure(C4.half) andThen measure(C4.whole))
    assert(interior.has("InteriorIncompleteMeasure"))
    val last = metered(measure(C4.whole) andThen measure(C4.half))
    assert(last.has("IncompleteLastMeasure"))
    assert(last.isValid)
  }

  test("an incomplete first measure is a warning, unless declared as a pickup") {
    val first = metered(measure(C4.quarter) andThen measure(C4.whole))
    assert(first.has("IncompleteFirstMeasure"))
    assert(first.isValid)
    val withPickup = (score("t") containing staff("s").withTime(4, 4).withPickup(Duration.Quarter)
      .playing(measure(C4.quarter) andThen measure(C4.whole))).validate
    assertEquals(withPickup.issues, Nil)
  }

  test("music outside measures in a voice that uses measures") {
    val r = metered(measure(C4.whole) andThen D4.whole)
    assert(r.has("EventOutsideMeasure"))
  }

  test("nested measures") {
    val r = metered(measure(measure(C4.whole)))
    assert(r.has("NestedMeasure"))
  }

  test("without explicit measures, barlines are computed and crossing events are reported") {
    val ok = metered(C4.quarter andThen D4.quarter andThen E4.half andThen F4.whole)
    assertEquals(ok.issues, Nil)
    val crossing = metered(C4.half andThen D4.half.dotted andThen E4.quarter)
    assert(crossing.has("EventCrossesBarline"))
  }

  test("a tie across a barline is fine") {
    val r = metered(C4.whole tiedTo C4.whole)
    assertEquals(r.issues, Nil)
  }

  test("unmetered staves skip metric checks") {
    val r = (score("t") containing staff("s").playing(C4.quarter andThen D4.half.dotted andThen E4.eighth)).validate
    assertEquals(r.issues, Nil)
  }

  test("a pickup needs a time signature") {
    val r = (score("t") containing staff("s").withPickup(Duration.Quarter).playing(C4.quarter)).validate
    assert(r.has("InvalidPickup"))
  }

  test("a pickup as long as a bar is invalid") {
    val r = (score("t") containing staff("s").withTime(4, 4).withPickup(Duration.Whole).playing(C4.whole)).validate
    assert(r.has("InvalidPickup"))
  }

  test("invalid time signatures") {
    def check(n: Int, d: Int) = (score("t") containing staff("s").withTime(n, d).playing(C4.whole)).validate
    assert(check(0, 4).has("InvalidTimeSignature"))
    assert(check(4, 3).has("InvalidTimeSignature"))
    assert(!check(4, 4).has("InvalidTimeSignature"))
  }

  test("complete and incomplete tuplets") {
    val complete = metered(C4.eighth.triplet andThen D4.eighth.triplet andThen E4.eighth.triplet andThen F4.half.dotted)
    assertEquals(complete.issues, Nil)
    val incomplete = metered(C4.eighth.triplet andThen D4.eighth.triplet andThen F4.half.dotted andThen rest.quarter.dotted)
    assert(incomplete.has("InconsistentTuplet"))
  }

  test("a tuplet group cannot be completed across a bar") {
    val r = metered(
      measure(C4.half.dotted andThen C4.eighth.triplet) andThen
        measure(D4.eighth.triplet andThen E4.eighth.triplet andThen F4.half.dotted)
    )
    assert(r.has("InconsistentTuplet"))
  }

  test("a tempo must be positive") {
    val r = metered(measure(tempo(Duration.Quarter, 0) andThen C4.whole))
    assert(r.has("InvalidTempo"))
  }

  test("a repeat played once is a warning") {
    assert(metered(measure(C4.whole).withRepeatSigns(1)).has("RepeatOnce"))
  }

  test("a slur over a single event is a warning") {
    val r = metered(measure(C4.whole).legato)
    assert(r.has("SingleEventSpan"))
    assert(r.isValid)
  }

  test("a duplicated pitch in a chord is a warning") {
    val r = metered(measure(chord(C4, C4, E4).whole))
    assert(r.has("DuplicatePitchInChord"))
    assert(r.isValid)
  }

  test("a tie between different pitches is an error") {
    val r = metered(measure(C4.half tiedTo D4.half) andThen measure(C4.whole))
    assert(r.has("InvalidTie"))
  }

  test("voices of different length are a warning") {
    val r = (score("t") containing staff("s").withTime(4, 4)
      .playing(measure(C4.whole) andThen measure(C4.whole))
      .playing(measure(E4.whole))).validate
    assert(r.has("VoiceLengthMismatch"))
  }

  test("an empty voice is a warning") {
    val r = (score("t") containing staff("s").withTime(4, 4).playing(measure(C4.whole)).playing(Music.empty)).validate
    assert(r.has("EmptyVoice"))
  }

  test("metadata keys must be plain words") {
    val bad = (score("t").withMetadata("bad key", "x") containing staff("s").playing(C4.whole)).validate
    assert(bad.has("InvalidMetadataKey"))
    val ok = (score("t").withMetadata("subtitle", "x") containing staff("s").playing(C4.whole)).validate
    assert(ok.isValid)
  }

  test("messages are readable") {
    val r = metered(measure(C4.whole andThen D4.quarter))
    assert(r.toString.startsWith("ERROR: "))
    assert(r.errors.forall(_.message.nonEmpty))
  }

  test("reports can be combined") {
    val a = metered(measure(C4.whole andThen D4.quarter))
    val b = ValidationReport(Nil)
    assertEquals((a ++ b).issues, a.issues)
    assertEquals(b.toString, "no issues")
  }
