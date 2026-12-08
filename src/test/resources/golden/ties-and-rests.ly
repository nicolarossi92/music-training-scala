\version "2.24.0"

\header {
  title = "Ties"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef treble
      \key c \major
      \time 4/4
      c'2 r4 d'4 |
      d'2~ d'4 r8 r8 |
    }
  >>
  \layout { }
  \midi { }
}
