\version "2.24.0"

\header {
  title = "Export"
  composer = "Example"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef treble
      \key c \major
      \time 4/4
      \repeat volta 2 {
        c'4 e'4 g'4 e'4 |
      }
      c'2~ c'2 |
      c'1 |
    }
  >>
  \layout { }
  \midi { }
}
