# Roadmap

| # | Milestone | Status |
|---|---|---|
| 1 | Project setup and fundamental domain model (`Rational`, `Duration`, `Pitch`, `Note`, `Rest`, `Chord`) | done |
| 2 | DSL for notes, rests, chords and sequences (`andThen`, `alongside`, `repeat`) | done |
| 3 | LilyPond serializer, with golden-file tests | done; golden files are also compiled by real LilyPond |
| 4 | Rendering: PDF, SVG, MIDI, `.ly`; process error handling | done; unit tests with a fake process runner, integration tests with real LilyPond |
| 5 | Advanced structure: key, time, clef, measures, pickup, repeats, staves, piano staff, validation | done |
| 6 | Expressiveness: dynamics, articulations, ties, slurs, phrasing slurs, hairpins, tempo, voices | done |
| 7 | Transformations: transpose, retrograde, invert, augment, diminish, repeat | done |
| 8 | Consolidation: eight examples, documentation | done |

"Done" means implemented, covered by tests, and `sbt compile` / `sbt test` pass (also with `INTEGRATION_TESTS=true` against LilyPond 2.24.4).

## Known limitations and ideas

- Output uses **absolute** pitches. LilyPond's relative mode is not generated.
- Lyrics, figured bass, grace notes, percussion, tablature, cross-staff beams, ornaments (trills etc.), `\ottava`, per-note colours and custom layout blocks are not modelled.
- Barlines are written as `|` checks only when the staff has a time signature; there are no explicit double or final barlines.
- Only `\repeat volta` is supported (no `segno`, `percent` or `tremolo`).
- At most four voices per staff.
- Transformations throw `IllegalArgumentException` when the result would leave the supported octave range or duration set (they are not wrapped in `Either`).
- Tuplets: a tuplet group must be complete inside a bar (validated); nested tuplets are not representable.
- `Phrase` names are organisational only and do not appear in the output.
- Tempo markings are `\tempo` instructions; there is no gradual tempo change (`rit.`, `accel.`).
- Possible next steps: relative output mode, text-based or MusicXML import, a MIDI instrument setting per staff, richer header fields.
