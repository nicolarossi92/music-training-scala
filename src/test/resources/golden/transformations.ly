\version "2.24.0"

\header {
  title = "Transformations"
}

\score {
  <<
    \new Staff \with { instrumentName = "Motif" } {
      \clef treble
      \key c \major
      \time 4/4
      c'4 d'4 e'4 g'4 |
      g'4 a'4 b'4 d''4 |
      g'4 e'4 d'4 c'4 |
      c'4 bes4 aes4 f4 |
    }
  >>
  \layout { }
  \midi { }
}
