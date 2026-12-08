\version "2.24.0"

\header {
  title = "Free time"
}

\score {
  <<
    \new Staff \with { instrumentName = "Voice" } {
      \clef treble
      \key c \major
      \cadenzaOn
      c'4 d'2. e'8-.
    }
  >>
  \layout { }
  \midi { }
}
