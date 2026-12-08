\version "2.24.0"

\header {
  title = "Expression"
  composer = "Example"
}

\score {
  <<
    \new Staff \with { instrumentName = "Violin" } {
      \clef treble
      \key c \major
      \time 4/4
      \tempo "Andante" 4 = 80
      c'4\mp( d'4 e'4 f'4) |
      g'4-.\< g'4-. a'4-> b'4\! |
      c''2\fermata\f r2 |
    }
  >>
  \layout { }
  \midi { }
}
