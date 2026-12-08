\version "2.24.0"

\header {
  title = "A \"quoted\" title \\ with backslash"
  composer = "Gabriel Fauré"
  subtitle = "Opus 1"
}

\score {
  <<
    \new Staff \with { instrumentName = "Staff \"1\"" } {
      \clef treble
      \key c \major
      \time 4/4
      c'1^"a \"b\"" |
    }
  >>
  \layout { }
  \midi { }
}
