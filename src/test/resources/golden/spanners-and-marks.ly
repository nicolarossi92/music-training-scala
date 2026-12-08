\version "2.24.0"

\header {
  title = "Marks"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef treble
      \key c \major
      \time 4/4
      c'4( d'4 e'4 f'4) |
      g'4\( a'4 b'4 c''4\) |
      c''4\pp\> b'4 a'4 g'4\ff |
      r4\fermata c'4--^"dolce" d'4-^ e'4-! |
    }
  >>
  \layout { }
  \midi { }
}
