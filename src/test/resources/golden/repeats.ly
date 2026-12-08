\version "2.24.0"

\header {
  title = "Repeats"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef treble
      \key c \major
      \time 4/4
      \repeat volta 2 {
        c'1 |
        d'1 |
      }
      \alternative {
        {
          e'1 |
        }
        {
          f'1 |
        }
      }
      g'1 |
    }
  >>
  \layout { }
  \midi { }
}
