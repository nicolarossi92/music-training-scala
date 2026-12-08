\version "2.24.0"

\header {
  title = "C major scale"
  composer = "Example"
}

\score {
  <<
    \new Staff \with { instrumentName = "Piano" } {
      \clef treble
      \key c \major
      \time 4/4
      c'8 d'8 e'8 f'8 g'8 a'8 b'8 c''8 |
      c''8 b'8 a'8 g'8 f'8 e'8 d'8 c'8 |
    }
  >>
  \layout { }
  \midi { }
}
