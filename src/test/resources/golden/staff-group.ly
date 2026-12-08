\version "2.24.0"

\header {
  title = "Quartet"
}

\score {
  <<
    \new StaffGroup \with { instrumentName = "Strings" } <<
      \new Staff \with { instrumentName = "Violin" } {
        \clef treble
        \key c \major
        \time 4/4
        g''1 |
      }
      \new Staff \with { instrumentName = "Cello" } {
        \clef bass
        \key c \major
        \time 4/4
        c1 |
      }
    >>
  >>
  \layout { }
  \midi { }
}
