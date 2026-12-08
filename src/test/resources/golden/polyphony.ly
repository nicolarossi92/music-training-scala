\version "2.24.0"

\header {
  title = "Polyphony"
}

\score {
  <<
    \new Staff \with { instrumentName = "Lead" } {
      \clef treble
      \key c \major
      \time 4/4
      <<
        {
          c''2 d''2
        }
        \\
        {
          c'1
        }
      >>
      |
    }
  >>
  \layout { }
  \midi { }
}
