package io.github.nicolarossi92.musictraining.core

import munit.ScalaCheckSuite
import org.scalacheck.Prop.forAll

import Generators.given

class RationalSuite extends ScalaCheckSuite:

  test("is normalised to lowest terms with positive denominator") {
    val r = Rational(6, -8)
    assertEquals(r.numerator, BigInt(-3))
    assertEquals(r.denominator, BigInt(4))
  }

  test("equal values are equal regardless of representation") {
    assertEquals(Rational(1, 2), Rational(2, 4))
    assertEquals(Rational(0, 5), Rational.Zero)
  }

  test("zero denominator is rejected") {
    intercept[ArithmeticException](Rational(1, 0))
  }

  test("1/3 + 1/6 is exactly 1/2") {
    assertEquals(Rational(1, 3) + Rational(1, 6), Rational(1, 2))
  }

  test("ten times 1/10 is exactly one (no floating-point drift)") {
    assertEquals(Rational.sum(List.fill(10)(Rational(1, 10))), Rational.One)
  }

  test("toString") {
    assertEquals(Rational(3, 4).toString, "3/4")
    assertEquals(Rational(4, 2).toString, "2")
  }

  property("addition is commutative") {
    forAll((a: Rational, b: Rational) => a + b == b + a)
  }

  property("addition is associative") {
    forAll((a: Rational, b: Rational, c: Rational) => (a + b) + c == a + (b + c))
  }

  property("zero is the additive identity and negation is the inverse") {
    forAll((a: Rational) => a + Rational.Zero == a && a + (-a) == Rational.Zero)
  }

  property("multiplication distributes over addition") {
    forAll((a: Rational, b: Rational, c: Rational) => a * (b + c) == a * b + a * c)
  }

  property("division inverts multiplication for non-zero divisors") {
    forAll(Generators.genRational, Generators.genNonZeroRational) { (a, b) =>
      (a * b) / b == a
    }
  }

  property("ordering is consistent with subtraction sign") {
    forAll((a: Rational, b: Rational) => a.compare(b).sign == (a - b).signum)
  }
