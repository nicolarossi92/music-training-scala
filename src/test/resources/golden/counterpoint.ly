\version "2.24.0"

\header {
  title = "Two voices"
}

\score {
  <<
    \new Staff \with { instrumentName = "Duet" } {
      \clef treble
      \key c \major
      \time 4/4
      <<
        \new Voice {
          \voiceOne
          e''2 d''2 |
          c''1 |
        }
        \new Voice {
          \voiceTwo
          c'2 b2 |
          c'1 |
        }
      >>
    }
  >>
  \layout { }
  \midi { }
}
