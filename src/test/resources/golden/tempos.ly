\version "2.24.0"

\header {
  title = "Tempo"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef treble
      \key c \major
      \time 4/4
      \tempo "Allegro"
      c'1 |
      \tempo 4. = 60
      d'1 |
    }
  >>
  \layout { }
  \midi { }
}
