package io.github.nicolarossi92.musictraining.core

import munit.ScalaCheckSuite
import org.scalacheck.Prop.forAll

import Generators.given

class DurationSuite extends ScalaCheckSuite:

  test("base values are successive halvings of the whole note") {
    val values = BaseValue.values.toList.map(_.value)
    assertEquals(
      values,
      List(
        Rational(2), Rational(1), Rational(1, 2), Rational(1, 4), Rational(1, 8), Rational(1, 16), Rational(1, 32),
        Rational(1, 64), Rational(1, 128)
      )
    )
  }

  test("dotted and double-dotted lengths") {
    assertEquals(Duration.Quarter.dotted.value, Rational(3, 8))
    assertEquals(Duration.Half.doubleDotted.value, Rational(7, 8))
    assertEquals(Duration.Whole.dotted.value, Rational(3, 2))
  }

  test("triplet eighth is a third of a quarter") {
    assertEquals(Duration.Eighth.inTuplet(Tuplet.Triplet).value, Rational(1, 12))
  }

  test("three triplet eighths fill a quarter note") {
    val triplet = Duration.Eighth.inTuplet(Tuplet.Triplet)
    assertEquals(Duration.total(List.fill(3)(triplet)), Duration.Quarter.value)
  }

  test("five quintuplet sixteenths fill a quarter note") {
    val q = Duration.Sixteenth.inTuplet(Tuplet.Quintuplet)
    assertEquals(Duration.total(List.fill(5)(q)), Duration.Quarter.value)
  }

  test("a 4/4 bar can be filled exactly by mixed durations") {
    val bar = List(Duration.Quarter.dotted, Duration.Eighth, Duration.Half)
    assertEquals(Duration.total(bar), Rational(1))
  }

  test("invalid tuplets are rejected") {
    assert(Tuplet.of(0, 2).isLeft)
    assert(Tuplet.of(3, -2).isLeft)
    assert(Tuplet.of(3, 3).isLeft)
    assertEquals(Tuplet.of(3, 2), Right(Tuplet.Triplet))
  }

  test("fromValue recovers plain and dotted forms and rejects others") {
    assertEquals(Duration.fromValue(Rational(3, 8)), Some(Duration.Quarter.dotted))
    assertEquals(Duration.fromValue(Rational(1, 2)), Some(Duration.Half))
    assertEquals(Duration.fromValue(Rational(1, 12)), None)
    assertEquals(Duration.fromValue(Rational(1, 128)), Some(Duration.HundredTwentyEighth))
    assertEquals(Duration.fromValue(Rational(1, 256)), None)
  }

  test("doubling and halving move to the neighbouring note value") {
    assertEquals(Duration.Quarter.doubled, Some(Duration.Half))
    assertEquals(Duration.Quarter.dotted.halved, Some(Duration.Eighth.dotted))
    assertEquals(Duration.Breve.doubled, None)
    assertEquals(Duration.HundredTwentyEighth.halved, None)
  }

  property("fromValue round-trips every untupleted duration") {
    forAll { (d: Duration) =>
      val plain = d.copy(tuplet = None)
      Duration.fromValue(plain.value) == Some(plain)
    }
  }

  property("durations are always positive") {
    forAll((d: Duration) => d.value.signum > 0)
  }

  property("dotting never shortens and double dotting is longer than single") {
    forAll { (d: Duration) =>
      val plain = d.copy(dots = Dots.Undotted)
      plain < plain.dotted && plain.dotted < plain.doubleDotted
    }
  }

  property("ordering follows exact value") {
    forAll((a: Duration, b: Duration) => a.compare(b).sign == a.value.compare(b.value).sign)
  }
