package io.github.nicolarossi92.musictraining.lilypond

import io.github.nicolarossi92.musictraining.core.{Music, Score}

extension (score: Score)
  /** The LilyPond source for this score, with default options. */
  def toLilyPond: String = LilyPondSerializer.serialize(score)

  def toLilyPondWith(options: LilyPondOptions): String = LilyPondSerializer.serialize(score, options)

extension (music: Music)
  /** Just the notes, without any staff or score around them. */
  def toLilyPondFragment: String = LilyPondSerializer.serializeMusic(music)
