package io.github.nicolarossi92.musictraining.dsl

import io.github.nicolarossi92.musictraining.core.*

class DslScoringSuite extends munit.FunSuite:

  test("dynamics and articulations on events") {
    val n = C4.quarter.mf.staccato.accent
    assertEquals(n.expression.dynamic, Some(Dynamic.MF))
    assertEquals(n.expression.articulations, Set(Articulation.Staccato, Articulation.Accent))
    assertEquals(rest.quarter.fermata.expression.articulations, Set(Articulation.Fermata))
    assertEquals(C4.quarter.text("dolce").expression.text, Some("dolce"))
  }

  test("a dynamic on music goes on its first event, a fermata on its last") {
    val m = (C4.quarter andThen D4.quarter andThen E4.quarter).mf.fermata
    val events = m.events.toList
    assertEquals(events.head.expression.dynamic, Some(Dynamic.MF))
    assertEquals(events(1).expression.dynamic, None)
    assert(events.last.expression.articulations.contains(Articulation.Fermata))
    assert(!events.head.expression.articulations.contains(Articulation.Fermata))
  }

  test("articulations on music go on every event") {
    val m = (C4.quarter andThen D4.quarter).staccato
    assert(m.events.forall(_.expression.articulations.contains(Articulation.Staccato)))
  }

  test("spanners") {
    val m = C4.quarter andThen D4.quarter
    assertEquals(m.legato, Music.Spanned(Span.Slur, m))
    assertEquals(m.phrased, Music.Spanned(Span.PhrasingSlur, m))
    assertEquals(m.crescendo, Music.Spanned(Span.Crescendo, m))
    assertEquals(m.diminuendo, Music.Spanned(Span.Diminuendo, m))
  }

  test("ties") {
    val t = C4.half tiedTo C4.half
    assertEquals(t.duration, Rational(1))
    assert(t.isInstanceOf[Music.Tied])
  }

  test("measures wrap their content") {
    assertEquals(measure(C4.whole), Music.Bar(Music.Event(C4.whole)))
  }

  test("tempo is music with zero duration") {
    val m = tempo("Allegro", Duration.Quarter, 120) andThen C4.whole
    assertEquals(m.duration, Rational(1))
    assertEquals(tempo(Duration.Half, 60), Tempo(None, Some(Metronome(Duration.Half, 60))))
    assertEquals(tempo("Largo"), Tempo(Some("Largo"), None))
  }

  test("phrases are named music") {
    val p = phrase("antecedent")(C4.quarter andThen D4.quarter)
    assertEquals(p.name, "antecedent")
    assertEquals((p andThen E4.half).duration, Rational(1))
  }

  test("scores, staves and voices") {
    val s = score("T") by "Me" containing staff("A").withClef(Bass).withKey(G, Minor).withTime(3, 4).playing(C3.whole)
    assertEquals(s.title, "T")
    assertEquals(s.composer, Some("Me"))
    val st = s.staves.head
    assertEquals(st.clef, Clef.Bass)
    assertEquals(st.key, Key(NoteName(PitchClass.G), Mode.Minor))
    assertEquals(st.time, Some(TimeSignature(3, 4)))
    assertEquals(st.voices.size, 1)
  }

  test("a staff with several voices") {
    val st = staff("A").playing(C4.whole).playingVoice("second", E4.whole)
    assertEquals(st.voices.map(_.name), List(None, Some("second")))
  }

  test("piano staves and groups expose their staves") {
    val p = pianoStaff("Piano", staff("R"), staff("L"))
    val g = staffGroup("Strings", staff("V"), staff("C"))
    assertEquals((score("T") containing (p, g)).staves.map(_.name), List("R", "L", "V", "C"))
  }

  test("metadata") {
    assertEquals(score("T").withMetadata("subtitle", "x").metadata, List("subtitle" -> "x"))
  }

  test("Italian names are aliases of the letter names") {
    assertEquals(
      List(Do4, Re4, Mi4, Fa4, Sol4, La4, Si4),
      List(C4, D4, E4, F4, G4, A4, B4)
    )
    assertEquals(Do0, C0)
    assertEquals(Si8, B8)
    assertEquals(Sol3.sharp.quarter, G3.sharp.quarter)
    assertEquals(Re4.quarter andThen Mi4.quarter, D4.quarter andThen E4.quarter)
    assertEquals(Sol.sharp, G.sharp)
    assertEquals((Do, Maggiore, Re, Minore, Mi, Fa, La, Si), (C, Major, D, Minor, E, F, A, B))
  }

  test("Italian accidental names are aliases of the English names") {
    assertEquals(Sol4.diesis, G4.sharp)
    assertEquals(Si3.bemolle, B3.flat)
    assertEquals(Fa4.doppioDiesis, F4.doubleSharp)
    assertEquals(Mi4.doppioBemolle, E4.doubleFlat)
    assertEquals(Do4.bequadro, C4.natural)
    assertEquals(Re.diesis, D.sharp)
    assertEquals(La.bemolle, A.flat)
    assertEquals(Si.doppioDiesis, B.doubleSharp)
    assertEquals(Mi.doppioBemolle, E.doubleFlat)
    assertEquals(Fa.bequadro, F.natural)
    assertEquals(Sol4.diesis.quarter, G4.sharp.quarter)
  }

  test("note names build keys") {
    assertEquals(C.sharp, NoteName(PitchClass.C, Accidental.Sharp))
    assertEquals(B.flat, NoteName(PitchClass.B, Accidental.Flat))
  }

  test("transformations through the DSL") {
    val m = C4.quarter andThen E4.quarter
    assertEquals(m.transpose(2).events.toList.flatMap(_.pitches), List(D4, F4.sharp))
    assertEquals(m.retrograde.events.toList.flatMap(_.pitches), List(E4, C4))
    assertEquals(m.augment.duration, Rational(1))
    assertEquals(m.diminish.duration, Rational(1, 4))
    assertEquals(C4.quarter.transpose(12), Music.Event(C5.quarter))
  }

  test("repeat signs") {
    val r = C4.whole.withRepeatSigns(2, Music.Event(D4.whole), Music.Event(E4.whole))
    assertEquals(r, Music.Repeat(Music.Event(C4.whole), 2, Vector(Music.Event(D4.whole), Music.Event(E4.whole))))
  }
