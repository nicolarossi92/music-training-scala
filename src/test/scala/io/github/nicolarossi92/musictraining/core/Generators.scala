package io.github.nicolarossi92.musictraining.core

import org.scalacheck.{Arbitrary, Gen}

object Generators:

  val genRational: Gen[Rational] =
    for
      n <- Gen.choose(-1000L, 1000L)
      d <- Gen.choose(1L, 1000L)
    yield Rational(n, d)

  val genNonZeroRational: Gen[Rational] = genRational.suchThat(!_.isZero)

  val genTuplet: Gen[Tuplet] =
    Gen.oneOf(Tuplet.Triplet, Tuplet.Quintuplet, Tuplet.Sextuplet, Tuplet.Septuplet)

  val genDuration: Gen[Duration] =
    for
      base <- Gen.oneOf(BaseValue.values.toSeq)
      dots <- Gen.oneOf(Dots.values.toSeq)
      tuplet <- Gen.option(genTuplet)
    yield Duration(base, dots, tuplet)

  val genPitch: Gen[Pitch] =
    for
      pc <- Gen.oneOf(PitchClass.values.toSeq)
      acc <- Gen.oneOf(Accidental.values.toSeq)
      oct <- Gen.choose(Octave.Min, Octave.Max).map(n => Octave.fromInt(n).get)
    yield Pitch(pc, acc, oct)

  given Arbitrary[Rational] = Arbitrary(genRational)
  given Arbitrary[Duration] = Arbitrary(genDuration)
  given Arbitrary[Pitch] = Arbitrary(genPitch)
