package io.github.nicolarossi92.musictraining.examples

import io.github.nicolarossi92.musictraining.lilypond.*
import io.github.nicolarossi92.musictraining.validation.*

class ExamplesSuite extends munit.FunSuite:

  test("the scores snippet of DSL_REFERENCE compiles and is valid") {
    import io.github.nicolarossi92.musictraining.core.*
    import io.github.nicolarossi92.musictraining.dsl.*
    val music = D4.quarter andThen E4.quarter andThen F4.quarter
    val s =
      (score("Title") by "Composer").withMetadata("subtitle", "Opus 1") containing (
        staff("Violin")
          .withClef(Treble)
          .withKey(D, Minor)
          .withTime(3, 4)
          .withPickup(Duration.Quarter)
          .playing(music)
      )
    assert(s.validate.isValid, s.validate.toString)
    val motif = C4.quarter andThen D4.quarter andThen E4.quarter andThen G4.quarter
    assertEquals(motif.transposeBy(Interval.PerfectFifth).events.toList.flatMap(_.pitches).head, G4)
  }

  test("there are eight examples with distinct names") {
    assertEquals(Examples.all.size, 8)
    assertEquals(Examples.all.map(_._1).distinct.size, 8)
  }

  Examples.all.foreach { (name, s) =>
    test(s"$name is valid and has no warnings") {
      assertEquals(s.validate.issues, Nil)
    }

    test(s"$name serializes to a LilyPond document") {
      val out = s.toLilyPond
      assert(out.startsWith("\\version"))
      assert(out.contains("\\score"))
    }
  }
