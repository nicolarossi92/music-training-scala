\version "2.24.0"

\header {
  title = "Small piano piece"
  composer = "Example"
}

\score {
  <<
    \new PianoStaff \with { instrumentName = "Piano" } <<
      \new Staff \with { instrumentName = "Right hand" } {
        \clef treble
        \key c \major
        \time 3/4
        e''4 d''4 c''4 |
        g'2. |
      }
      \new Staff \with { instrumentName = "Left hand" } {
        \clef bass
        \key c \major
        \time 3/4
        c4 g4 e4 |
        <g, d g>2. |
      }
    >>
  >>
  \layout { }
  \midi { }
}
