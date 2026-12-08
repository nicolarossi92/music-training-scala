\version "2.24.0"

\header {
  title = "Ode to Joy"
  composer = "Ludwig van Beethoven"
}

\score {
  <<
    \new Staff \with { instrumentName = "Melody" } {
      \clef treble
      \key c \major
      \time 4/4
      e'4 e'4 f'4 g'4 |
      g'4 f'4 e'4 d'4 |
      c'4 c'4 d'4 e'4 |
      e'4. d'8 d'2 |
      e'4 e'4 f'4 g'4 |
      g'4 f'4 e'4 d'4 |
      c'4 c'4 d'4 e'4 |
      d'4. c'8 c'2 |
    }
  >>
  \layout { }
  \midi { }
}
