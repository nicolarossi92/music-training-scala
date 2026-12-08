# Architecture

Single sbt project; modules are packages under `io.github.nicolarossi92.musictraining`.

| Package | Responsibility |
|---|---|
| `core` | Immutable domain model and music algebra: `Rational`, `Duration`, `Pitch`, `Interval`, `MusicalEvent` (`Note`, `Rest`, `Chord`), `Expression`, `Key`, `Clef`, `TimeSignature`, the `Music` AST with its transformations, and the `Score` model (`Voice`, `Staff`, `PianoStaff`, `StaffGroup`, `Score`). No dependency on any other package, the filesystem or processes. |
| `dsl` | Fluent API, extension methods, operators. Builds immutable values only. |
| `validation` | Pure semantic validation of a `Score`. Returns a `ValidationReport` with errors (blocking) and warnings. |
| `lilypond` | Deterministic, pure serialization of a `Score` or `Music` to LilyPond source. |
| `rendering` | The only package with side effects. Validates, serializes, writes a temporary file, runs LilyPond with structured arguments (never through a shell), copies the results. Errors are an ADT: `Either[RenderingError, RenderingResult]`. |
| `examples` | Eight runnable scores and two `@main` entry points. |

Dependency direction: `dsl`, `validation`, `lilypond` → `core`; `rendering` → `lilypond`, `validation`, `core`. `core` depends on nothing.

## Data flow

```
DSL ──▶ Music / Score (core) ──▶ Validator ──▶ LilyPondSerializer ──▶ .ly text
                                                                          │
                                       LilyPondRenderer ── ProcessRunner ─┴─▶ lilypond ──▶ PDF / SVG / MIDI
```

## Design decisions

- **Exact time.** `Duration.value` is a `Rational` (a fraction of a whole note). The written form (base value, dots, tuplet ratio) is kept so it can be engraved faithfully.
- **Make illegal states unrepresentable.** `Chord` is `head + tail` (never empty); `Tuplet` and `Octave` have checked constructors; dots are a three-case enum; `Octave` literals are range-checked at compile time.
- **Spelling is preserved.** `Pitch` keeps note name and accidental, so C♯ ≠ D♭ as values; `isEnharmonicWith` compares sound.
- **`Music` is one small AST.** `Event`, `Sequence`, `Parallel`, `Bar`, `Spanned` (slur, phrasing slur, crescendo, diminuendo), `Tied`, `Repeat` and `TempoChange`. Everything else (legato, measure, retrograde…) is built from or interpreted over these. Smart constructors flatten nesting and drop empty music, which makes `andThen` associative with `Music.empty` as identity.
- **Transformations are structural.** Retrograde reverses structure, swaps crescendo/diminuendo and reverses ties; it is an involution. Repeats with endings are expanded before reversing. Inversion mirrors diatonically around an axis pitch and keeps the chromatic distance (C D E F G inverted around C4 gives C4 B♭3 A♭3 G3 F3). Transposition by semitones spells black keys with sharps going up and flats going down; transposition by `Interval` spells correctly.
- **Validation is separate from construction.** You can build any score; `Validator` decides whether it is renderable. The serializer does not validate (so you can inspect the output of an invalid score), but `LilyPondRenderer` refuses invalid scores with `RenderingError.InvalidScore`.
- **Time model of a staff.** With a time signature the staff is *metered*: explicit `measure(...)` bars are checked individually (overfull, interior underfull, first/last short as warnings); without explicit bars the voice is cut at barlines by position, and events that cross a barline are reported. Without a time signature the staff is *unmetered*: the serializer writes `\cadenzaOn` and no bar checks.
- **Pickup.** `withPickup(duration)` sets the length of the first bar and emits `\partial`. It requires a time signature.
- **Side effects behind a seam.** `ProcessRunner` is a trait; `SystemProcessRunner` is the real implementation, tests use a fake one. Rendering works in a fresh temporary directory, never in the user's directory, and removes it afterwards (unless `keepTemporaryFiles`).
- **Process safety.** Arguments are passed as a list (no shell, so paths with spaces or quotes are safe), stdin is closed, stdout and stderr are drained concurrently, and a timeout destroys the process and its descendants.

## What the serializer emits

```
\version "2.24.0"
\header { title = "…" composer = "…" … }
\score {
  <<
    \new Staff \with { instrumentName = "…" } {
      \clef treble  \key c \major  \time 4/4  [\partial 4]
      c'4 d'4 e'4 f'4 |
    }
  >>
  \layout { }
  \midi { }
}
```

- Absolute pitches (`c'` is middle C); Dutch note names (`fis`, `bes`, `cisis`); an explicit duration on every event.
- Tuplets as `\tuplet a/b { … }`, repeats as `\repeat volta n { … } \alternative { { … } { … } }`, simultaneous voices as `<< { … } \\ { … } >>`; several voices on a staff as `<< \new Voice { \voiceOne … } \new Voice { \voiceTwo … } >>`.
- Text is escaped (`"` and `\`).
- For rendering, PDF and SVG use only `\layout`, MIDI only `\midi`, so one run produces one kind of file.
- No `\relative`.
