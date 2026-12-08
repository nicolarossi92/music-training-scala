\version "2.24.0"

\header {
  title = "Durations"
}

\score {
  <<
    \new Staff \with { instrumentName = "Long" } {
      \clef treble
      \key c \major
      \time 2/1
      c'\breve |
    }
    \new Staff \with { instrumentName = "Short" } {
      \clef treble
      \key c \major
      \cadenzaOn
      c'128 d'64 e'32
    }
  >>
  \layout { }
  \midi { }
}
