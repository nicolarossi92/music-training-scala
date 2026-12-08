\version "2.24.0"

\header {
  title = "Upbeat"
}

\score {
  <<
    \new Staff \with { instrumentName = "Melody" } {
      \clef treble
      \key c \major
      \time 3/4
      \partial 4
      g'4 |
      c''2 e''4 |
      d''2. |
    }
  >>
  \layout { }
  \midi { }
}
