\version "2.24.0"

\header {
  title = "I - IV - V - I"
}

\score {
  <<
    \new Staff \with { instrumentName = "Chords" } {
      \clef treble
      \key c \major
      \time 4/4
      <c' e' g'>1 |
      <c' f' a'>1 |
      <b d' g'>1 |
      <c' e' g'>1 |
    }
  >>
  \layout { }
  \midi { }
}
