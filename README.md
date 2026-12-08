# music-training

A type-safe, declarative Scala 3 library that wraps [LilyPond](https://lilypond.org). You describe music with immutable values and a fluent internal DSL; the library validates it, serializes it to LilyPond source and, if you ask, runs LilyPond to produce PDF, SVG or MIDI. LilyPond is only an external engraving engine: the library never reimplements it and never installs it.

```scala
import io.github.nicolarossi92.musictraining.core.*
import io.github.nicolarossi92.musictraining.dsl.*
import io.github.nicolarossi92.musictraining.rendering.*

val ode =
  score("Ode to Joy") by "Ludwig van Beethoven" containing (
    staff("Melody")
      .withKey(C, Major)
      .withTime(4, 4)
      .playing(
        measure(E4.quarter andThen E4.quarter andThen F4.quarter andThen G4.quarter) andThen
          measure(G4.quarter andThen F4.quarter andThen E4.quarter andThen D4.quarter) andThen
          measure(C4.quarter andThen C4.quarter andThen D4.quarter andThen E4.quarter) andThen
          measure(E4.quarter.dotted andThen D4.eighth andThen D4.half)
      )
  )

ode.renderTo("ode.pdf") // Either[RenderingError, RenderingResult]
ode.renderTo("ode.mid")
```

## Status

All eight milestones of the [roadmap](ROADMAP.md) are implemented and tested: domain model, DSL, LilyPond serializer, rendering, structure (keys, clefs, measures, pickups, repeats, staves, piano staves), validation, expressiveness (dynamics, articulations, ties, slurs, tempo), transformations and examples. The serializer's output is checked against golden files **and** compiled by a real LilyPond 2.24 in the integration tests.

## Quick tour

| Task | Code |
|---|---|
| A note, a rest, a chord | `C4.quarter`, `rest.half`, `chord(C4, E4, G4).whole` |
| Sequence, parallel, repeat | `a andThen b`, `a alongside b`, `a repeat 4` |
| Expression | `C4.quarter.mf.staccato`, `(a andThen b).legato`, `(a andThen b).crescendo` |
| Structure | `staff("Piano").withClef(Bass).withKey(D, Minor).withTime(3, 4).playing(...)` |
| Transform | `motif.transpose(7)`, `motif.retrograde`, `motif.invert(C4)`, `motif.augment` |
| Check | `score.validate` |
| LilyPond source | `score.toLilyPond` |
| Files | `score.renderTo("out.pdf")` (`.pdf`, `.svg`, `.mid`, `.midi`, `.ly`) |

The complete list is in [DSL_REFERENCE.md](DSL_REFERENCE.md). Eight runnable scores are in the `examples` package; print their LilyPond source or export one with:

```
sbt "runMain io.github.nicolarossi92.musictraining.examples.printAll"
sbt "runMain io.github.nicolarossi92.musictraining.examples.exportExample ode-to-joy"
```

`exportExample` writes `target/examples/<name>.pdf` and `.mid`.

## Build and test

Requires a JDK and [sbt](https://www.scala-sbt.org/) 2.x.

```
sbt compile
sbt test
```

Unit tests never require LilyPond. Integration tests, which run the real executable, are skipped unless you opt in:

```
INTEGRATION_TESTS=true sbt test                   # bash
$env:INTEGRATION_TESTS="true"; sbt test           # PowerShell
```

When enabled, LilyPond must be reachable (see below) or the integration tests fail. Golden files live in `src/test/resources/golden`; after an intentional change to the serializer, regenerate them with `UPDATE_GOLDEN=true sbt test` and review the diff.

## LilyPond

Only `.pdf`, `.svg` and `.mid`/`.midi` output needs LilyPond; `.ly` output and `toLilyPond` do not. Install it from <https://lilypond.org/download.html> (or `apt install lilypond`, `brew install lilypond`) and check `lilypond --version`. The library was verified with 2.24.4 and emits `\version "2.24.0"` by default (`LilyPondOptions.version`).

The executable is found in this order:

1. `RenderingConfig(executable = Some(Path.of("C:/path/to/lilypond.exe")))`
2. the first `lilypond` (on Windows also `.exe`, `.bat`, `.cmd`) on the `PATH`

```scala
import java.nio.file.Paths
import scala.concurrent.duration.*

val config = RenderingConfig(
  executable = Some(Paths.get("/opt/lilypond/bin/lilypond")),
  outputDirectory = Paths.get("build/scores"),
  timeout = 60.seconds
)
ode.renderTo("ode.pdf", config)
```

Rendering returns an `Either[RenderingError, RenderingResult]` and does not throw for expected failures: LilyPond not found, invalid score, non-zero exit (with its messages), timeout, no output, I/O failure.

## Documentation

- [DSL_REFERENCE.md](DSL_REFERENCE.md): every DSL operation, with its limits
- [ARCHITECTURE.md](ARCHITECTURE.md): packages, design decisions, what the serializer emits
- [ROADMAP.md](ROADMAP.md)
- [CONTRIBUTING.md](CONTRIBUTING.md)
