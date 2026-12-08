package io.github.nicolarossi92.musictraining.validation

import io.github.nicolarossi92.musictraining.core.Score

extension (score: Score)
  /** Checks the score; see [[Validator]]. */
  def validate: ValidationReport = Validator.validate(score)
