package io.github.nicolarossi92.musictraining.lilypond

import io.github.nicolarossi92.musictraining.core.*
import io.github.nicolarossi92.musictraining.dsl.*
import io.github.nicolarossi92.musictraining.validation.*

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}

class SerializerSuite extends munit.FunSuite:

  private def fragment(m: Music): String = LilyPondSerializer.serializeMusic(m).trim

  test("pitches use absolute notation: c' is middle C") {
    assertEquals(LilyPondSerializer.pitch(C4), "c'")
    assertEquals(LilyPondSerializer.pitch(C3), "c")
    assertEquals(LilyPondSerializer.pitch(C2), "c,")
    assertEquals(LilyPondSerializer.pitch(C5), "c''")
    assertEquals(LilyPondSerializer.pitch(B3), "b")
  }

  test("accidentals use Dutch names") {
    assertEquals(LilyPondSerializer.pitch(F4.sharp), "fis'")
    assertEquals(LilyPondSerializer.pitch(B4.flat), "bes'")
    assertEquals(LilyPondSerializer.pitch(C4.doubleSharp), "cisis'")
    assertEquals(LilyPondSerializer.pitch(E4.doubleFlat), "eeses'")
    assertEquals(LilyPondSerializer.pitch(A3.flat), "aes")
  }

  test("durations") {
    assertEquals(LilyPondSerializer.duration(Duration.Breve), "\\breve")
    assertEquals(LilyPondSerializer.duration(Duration.Whole), "1")
    assertEquals(LilyPondSerializer.duration(Duration.Quarter.dotted), "4.")
    assertEquals(LilyPondSerializer.duration(Duration.Eighth.doubleDotted), "8..")
    assertEquals(LilyPondSerializer.duration(Duration.HundredTwentyEighth), "128")
  }

  test("quoting escapes quotes and backslashes") {
    assertEquals(LilyPondSerializer.quote("a \"b\" \\"), "\"a \\\"b\\\" \\\\\"")
  }

  test("events") {
    assertEquals(fragment(C4.quarter andThen rest.half andThen chord(C4, E4, G4).quarter), "c'4 r2 <c' e' g'>4")
  }

  test("marks on events") {
    assertEquals(fragment(Music.Event(C4.quarter.mf.staccato)), "c'4-.\\mf")
    assertEquals(fragment(Music.Event(C4.quarter.text("dolce"))), "c'4^\"dolce\"")
  }

  test("slurs and hairpins wrap their events") {
    assertEquals(fragment((C4.quarter andThen D4.quarter andThen E4.quarter).legato), "c'4( d'4 e'4)")
    assertEquals(fragment((C4.quarter andThen D4.quarter).phrased), "c'4\\( d'4\\)")
    assertEquals(fragment((C4.quarter andThen D4.quarter).crescendo), "c'4\\< d'4\\!")
    assertEquals(fragment((C4.quarter andThen D4.quarter).diminuendo), "c'4\\> d'4\\!")
  }

  test("a slur over a single event is dropped") {
    assertEquals(fragment(C4.quarter.legato), "c'4")
  }

  test("ties") {
    assertEquals(fragment(C4.quarter tiedTo C4.quarter), "c'4~ c'4")
  }

  test("tuplets are grouped") {
    val t = C4.eighth.triplet andThen D4.eighth.triplet andThen E4.eighth.triplet
    assertEquals(fragment(t), "\\tuplet 3/2 { c'8 d'8 e'8 }")
  }

  test("repeats") {
    assertEquals(fragment((C4.whole).repeat(2).withRepeatSigns(2)), "\\repeat volta 2 {\n  c'1 c'1\n}")
    assert(fragment(C4.whole.withRepeatSigns(2, Music.Event(D4.whole), Music.Event(E4.whole))).contains("\\alternative"))
  }

  test("parallel music uses voice separators") {
    assertEquals(fragment(C5.whole alongside C4.whole), "<<\n  {\n    c''1\n  }\n  \\\\\n  {\n    c'1\n  }\n>>")
  }

  test("tempo") {
    assertEquals(fragment(Music.TempoChange(tempo("Allegro", Duration.Quarter, 120))), "\\tempo \"Allegro\" 4 = 120")
    assertEquals(fragment(Music.TempoChange(tempo(Duration.Half, 60))), "\\tempo 2 = 60")
    assertEquals(fragment(Music.TempoChange(tempo("Largo"))), "\\tempo \"Largo\"")
  }

  test("the score structure") {
    val s = score("T") by "C" containing staff("S").withTime(3, 4).withKey(G, Major).withClef(Bass).playing(measure(C3.half.dotted))
    val out = s.toLilyPond
    assert(out.startsWith("\\version \"2.24.0\""), out)
    assert(out.contains("title = \"T\""))
    assert(out.contains("composer = \"C\""))
    assert(out.contains("\\clef bass"))
    assert(out.contains("\\key g \\major"))
    assert(out.contains("\\time 3/4"))
    assert(out.contains("\\layout"))
    assert(out.contains("\\midi"))
  }

  test("options") {
    val s = score("T") containing staff("S").playing(C4.whole)
    val noMidi = s.toLilyPondWith(LilyPondOptions(version = "2.22.1", layout = true, midi = false))
    assert(noMidi.contains("\\version \"2.22.1\""))
    assert(!noMidi.contains("\\midi"))
    val noLayout = s.toLilyPondWith(LilyPondOptions(layout = false, midi = true))
    assert(!noLayout.contains("\\layout"))
    assert(noLayout.contains("\\midi"))
    val wide = s.toLilyPondWith(LilyPondOptions(indent = 4))
    assert(wide.contains("    \\new Staff"))
  }

  test("output never has carriage returns and ends with a newline") {
    GoldenScores.all.foreach { (name, s) =>
      val out = s.toLilyPond
      assert(!out.contains('\r'), name)
      assert(out.endsWith("\n"), name)
    }
  }

  test("serialization is deterministic") {
    GoldenScores.all.foreach((name, s) => assertEquals(s.toLilyPond, s.toLilyPond, name))
  }

  test("every golden score is valid") {
    GoldenScores.all.foreach { (name, s) =>
      val report = s.validate
      assert(report.isValid, s"$name: $report")
    }
  }

  // Golden files. Run with UPDATE_GOLDEN=true to rewrite them after an intentional change, then review the diff.
  private val goldenDirectory: Path = Paths.get("src", "test", "resources", "golden")
  private val update = sys.env.get("UPDATE_GOLDEN").contains("true")

  GoldenScores.all.foreach { (name, s) =>
    test(s"golden: $name") {
      val actual = s.toLilyPond
      val file = goldenDirectory.resolve(s"$name.ly")
      if update then
        Files.createDirectories(goldenDirectory)
        Files.write(file, actual.getBytes(StandardCharsets.UTF_8))
      else
        assert(Files.exists(file), s"missing golden file $file; run with UPDATE_GOLDEN=true")
        val expected = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).replace("\r\n", "\n")
        assertNoDiff(actual, expected)
    }
  }
