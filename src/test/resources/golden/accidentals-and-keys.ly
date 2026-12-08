\version "2.24.0"

\header {
  title = "Keys"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef alto
      \key d \minor
      \time 2/4
      cis'8 bes8 fisis'8 eeses'8 |
      a2 |
    }
  >>
  \layout { }
  \midi { }
}
