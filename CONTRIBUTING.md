# Contributing

1. Install a JDK and sbt 2.x.
2. `sbt compile` and `sbt test` must pass. Unit tests must run without LilyPond installed.
3. When you touch the serializer or rendering, also run `INTEGRATION_TESTS=true sbt test` (PowerShell: `$env:INTEGRATION_TESTS="true"; sbt test`) with LilyPond installed.
4. Follow the package responsibilities in [ARCHITECTURE.md](ARCHITECTURE.md): `core` stays pure and dependency-free; side effects live only in `rendering`.
5. Prefer immutable ADTs, enums, opaque types and extension methods; no mutable builders, reflection or uncontrolled implicit conversions.
6. Add MUnit tests for new behaviour, and ScalaCheck properties for algebraic laws that genuinely hold.
7. Serializer changes: update the golden files with `UPDATE_GOLDEN=true sbt "testOnly *SerializerSuite"`, **read the diff**, and make sure LilyPond still compiles the result without warnings.
8. Every DSL example in the documentation must compile and should be taken from a test or from `examples`.
9. Do not document features as available until implemented and tested.

## Scala notes

- Top-level extension methods with the same name must live in the same file, otherwise they clash when imported with `dsl.*`. Overloads of `transpose`, `retrograde`, … are therefore all in `Dsl.scala`.
- `then` is a keyword in Scala 3; the DSL uses `andThen`.
- Compiler flags include `-Wunused:all`; keep the build free of warnings.
