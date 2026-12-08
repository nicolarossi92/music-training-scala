package io.github.nicolarossi92.musictraining.rendering

import io.github.nicolarossi92.musictraining.core.Score

import java.nio.file.{Path, Paths}

extension (score: Score)
  /** Renders to `target`, choosing the format from the extension: `.pdf`, `.svg`, `.mid`, `.midi` or `.ly`. */
  def renderTo(target: Path): Either[RenderingError, RenderingResult] =
    LilyPondRenderer().render(score, target)

  def renderTo(target: Path, config: RenderingConfig): Either[RenderingError, RenderingResult] =
    LilyPondRenderer(config).render(score, target)

  def renderTo(target: String): Either[RenderingError, RenderingResult] =
    renderTo(Paths.get(target))

  def renderTo(target: String, config: RenderingConfig): Either[RenderingError, RenderingResult] =
    renderTo(Paths.get(target), config)
