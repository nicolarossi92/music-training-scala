# DSL reference

Import what you need:

```scala
import io.github.nicolarossi92.musictraining.core.*       // Score, Music, Duration, Interval, …
import io.github.nicolarossi92.musictraining.dsl.*        // the DSL itself
import io.github.nicolarossi92.musictraining.lilypond.*   // score.toLilyPond
import io.github.nicolarossi92.musictraining.validation.* // score.validate
import io.github.nicolarossi92.musictraining.rendering.*  // score.renderTo(...)
```

Everything below is implemented and covered by tests (`DslSuite`, `DslScoringSuite`, `TransformationSuite`, `ExamplesSuite`).

## Differences from the original sketch

`C4 quarter then D4 quarter` is not valid Scala 3: postfix operators are gone and `then` is a keyword. The DSL uses dot notation for durations and the infix operator `andThen`:

```scala
val melody =
  C4.quarter andThen
    D4.quarter andThen
    E4.eighth andThen
    F4.eighth andThen
    G4.half
```

The operator goes at the **end** of the line. All alphanumeric infix operators have the same precedence and associate to the left, so `a andThen b repeat 2` means `(a andThen b) repeat 2`; use parentheses for anything else.

## Pitches

Natural pitches `C0`…`B8` are values of type `Pitch`. Alter them with `.sharp`, `.flat`, `.doubleSharp`, `.doubleFlat`, `.natural`:

```scala
C4.sharp      // C♯4
B4.flat       // B♭4
```

Italian names are available as aliases, with the same octave numbers: `Do0`…`Si8` (`Do Re Mi Fa Sol La Si` = `C D E F G A B`). They are the same values, so they mix freely with the letter names. Italian aliases for accidentals are `.diesis`, `.bemolle`, `.doppioDiesis`, `.doppioBemolle` and `.bequadro`:

```scala
Sol3.diesis.quarter andThen Re4.quarter  // same as G3.sharp.quarter andThen D4.quarter
Mi4.bemolle                              // same as E4.flat
Do4.bequadro                             // same as C4.natural
staff("Violino").withKey(Re.diesis, Minore)
```

## Durations

`.breve`, `.whole`, `.half`, `.quarter`, `.eighth`, `.sixteenth`, `.thirtySecond`, `.sixtyFourth`, `.hundredTwentyEighth` turn a pitch, a chord or a rest into an event. Modifiers on events (the event type is preserved): `.dotted`, `.doubleDotted`, `.triplet`, `.inTuplet(Tuplet.Quintuplet)`.

```scala
C4.quarter              // Note
C4.quarter.dotted       // Note, 3/8
rest.half               // Rest
chord(C4, E4, G4).half  // Chord
chord(C4, E4).eighth.triplet
```

`chord(...)` requires at least one pitch, so an empty chord does not compile. Durations are only available for things that can be timed (`Pitch`, `chord(...)`, `rest`); `42.quarter` does not compile.

## Composition

```scala
val phrase1  = C4.quarter andThen D4.quarter                    // sequence
val harmony  = (C5.half andThen D5.half) alongside C4.whole     // parallel
val repeated = phrase1 repeat 4                                 // expanded copies (n >= 0)
```

- Operands may be events, `Music`, a `tempo(...)` or a `phrase(...)`; other values do not compile (no implicit conversions, only the `ToMusic` type class).
- `andThen` is associative with `Music.empty` as identity; `alongside` is associative. `Music.duration` is the exact sum (sequence) or maximum (parallel).
- A parallel inside a staff is written as simultaneous voices (`<< { … } \\ { … } >>`). For voices that span a whole staff use `playing` several times, see below.

## Measures, repeats, ties

```scala
measure(C4.quarter andThen D4.quarter andThen E4.half)   // one explicit bar
C4.half tiedTo C4.half                                   // a tie
(measure(C4.whole) andThen measure(D4.whole))
  .withRepeatSigns(2, measure(E4.whole), measure(F4.whole)) // \repeat volta 2 { … } \alternative { … }
```

Without `measure`, the voice is just a stream of events and barlines are computed from the time signature. `repeat` copies the music; `withRepeatSigns` keeps it as a repeat structure.

## Expression

```scala
C4.quarter.mf.staccato                 // dynamics: pp p mp mf f ff
C4.quarter.tenuto.text("dolce")        // articulations: staccato staccatissimo tenuto accent marcato fermata
(C4.quarter andThen D4.quarter).legato // slur
(C4.quarter andThen D4.quarter).phrased        // phrasing slur
(C4.quarter andThen D4.quarter).crescendo      // hairpins
(C4.quarter andThen D4.quarter).diminuendo
tempo("Allegro")                        // text only
tempo(Duration.Quarter, 120)            // metronome only
tempo("Andante", Duration.Quarter, 80)  // both
```

Dynamics and `text` on a `Music` go on its **first** event, `fermata` on its **last**, the other articulations on **every** event. A slur over a single event is dropped in the output and reported as a validation warning.

`phrase("name")(music)` gives a named piece of music that composes like any other. The name is organisational only; it is not engraved.

## Scores

```scala
val s =
  (score("Title") by "Composer").withMetadata("subtitle", "Opus 1") containing (
    staff("Violin")
      .withClef(Treble)          // Treble, Bass, Alto, Tenor
      .withKey(D, Minor)         // C D E F G A B, with .sharp / .flat; Major / Minor
      .withTime(3, 4)
      .withPickup(Duration.Quarter)
      .playing(music)            // call again for more voices (up to 4)
  )
```

- `playingVoice("name", music)` is `playing` with a voice name.
- `pianoStaff("Piano", upperStaff, lowerStaff)` and `staffGroup("Strings", staff1, staff2)` can be passed to `containing`.
- `withMetadata` adds a LilyPond header field; the key must contain only letters.
- A staff without `withTime` is unmetered (free time). Defaults: treble clef, C major.

## Transformations

All are available on events and on `Music` and return `Music`:

```scala
val motif = C4.quarter andThen D4.quarter andThen E4.quarter andThen G4.quarter
motif.transpose(7)            // semitones, up or down
motif.transposeBy(Interval.PerfectFifth)  // spelled correctly
motif.retrograde              // reverses; swaps crescendo/diminuendo, reverses ties
motif.invert(C4)              // mirror around an axis pitch
motif.augment                 // doubles every duration
motif.diminish                // halves every duration
```

These throw `IllegalArgumentException` if the result would be outside the supported octave range or duration set. Intervals are `Interval(steps, semitones)` with constants such as `MajorThird`, `PerfectFifth`, and `.down`.

## Output

```scala
score.validate               // ValidationReport(issues): errors, warnings, isValid
score.toLilyPond             // String
score.toLilyPondWith(LilyPondOptions(version = "2.24.0", indent = 2, layout = true, midi = true))
music.toLilyPondFragment     // just the notes
score.renderTo("out.pdf")    // also .svg .mid .midi .ly; Either[RenderingError, RenderingResult]
score.renderTo("out.pdf", RenderingConfig(executable = Some(path), timeout = 30.seconds))
```

`renderTo` validates first; any error returns `Left(RenderingError.InvalidScore(report))` without running LilyPond.

# Core API

## Rational

```scala
Rational(1, 3) + Rational(1, 6) // 1/2
```
Operators `+ - * /`, unary `-`, `reciprocal`, `abs`, `signum`, `max`, `min`, comparison. Always normalised.

## Duration

```scala
Duration.Quarter.dotted.value                  // 3/8
Duration.Eighth.inTuplet(Tuplet.Triplet).value // 1/12
Duration.total(durations)                      // exact sum
Duration.fromValue(Rational(3, 8))             // Some(dotted quarter)
Tuplet.of(5, 4)                                // Either[String, Tuplet]
```

## Pitch

```scala
Pitch(PitchClass.C, Accidental.Sharp, Octave(4)).midi // 61
Octave(12)               // compile error
Octave.fromInt(12)       // None
```

## Events

```scala
Note(pitch, duration)
Rest(duration)
Chord.of(duration, c4, e4, g4)        // at least one pitch
Chord.fromPitches(pitches, duration)  // Option[Chord]
```
