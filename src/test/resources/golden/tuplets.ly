\version "2.24.0"

\header {
  title = "Tuplets"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef treble
      \key c \major
      \time 4/4
      \tuplet 3/2 { c'8 d'8 e'8 } f'2. |
      \tuplet 5/4 { c'16 d'16 e'16 f'16 g'16 } g'2. |
    }
  >>
  \layout { }
  \midi { }
}
