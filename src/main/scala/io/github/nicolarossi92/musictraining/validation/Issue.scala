package io.github.nicolarossi92.musictraining.validation

import io.github.nicolarossi92.musictraining.core.{Pitch, Rational, Span, TimeSignature, Tuplet}

enum Severity:
  case Error, Warning

/** Where an issue was found. Voices and bars are numbered from 1. */
final case class Location(staff: String, voice: Option[Int] = None, bar: Option[Int] = None):
  override def toString: String =
    val parts = List(s"staff \"$staff\"") ++ voice.map(v => s"voice $v") ++ bar.map(b => s"bar $b")
    parts.mkString(", ")

/** A problem found in a score. Errors would give wrong or unusable output; warnings are suspicious but legal. */
enum Issue(val severity: Severity):
  case EmptyScore extends Issue(Severity.Error)
  case StaffWithoutVoices(staff: String) extends Issue(Severity.Error)
  case TooManyVoices(staff: String, count: Int) extends Issue(Severity.Error)
  case InvalidTimeSignature(staff: String, time: TimeSignature) extends Issue(Severity.Error)
  case InvalidPickup(staff: String, reason: String) extends Issue(Severity.Error)
  case OverfullMeasure(at: Location, expected: Rational, actual: Rational) extends Issue(Severity.Error)
  case EventCrossesBarline(at: Location) extends Issue(Severity.Error)
  case InteriorIncompleteMeasure(at: Location, expected: Rational, actual: Rational) extends Issue(Severity.Error)
  case EventOutsideMeasure(at: Location) extends Issue(Severity.Error)
  case NestedMeasure(at: Location) extends Issue(Severity.Error)
  case InvalidTie(at: Location, reason: String) extends Issue(Severity.Error)
  case InvalidSpan(at: Location, span: Span, reason: String) extends Issue(Severity.Error)
  case InconsistentTuplet(at: Location, tuplet: Tuplet) extends Issue(Severity.Error)
  case InvalidTempo(at: Location, reason: String) extends Issue(Severity.Error)
  case InvalidRepeat(at: Location, reason: String) extends Issue(Severity.Error)
  case InvalidMetadataKey(key: String) extends Issue(Severity.Error)

  case IncompleteFirstMeasure(at: Location, expected: Rational, actual: Rational) extends Issue(Severity.Warning)
  case IncompleteLastMeasure(at: Location, expected: Rational, actual: Rational) extends Issue(Severity.Warning)
  case DuplicatePitchInChord(at: Location, pitch: Pitch) extends Issue(Severity.Warning)
  case SingleEventSpan(at: Location, span: Span) extends Issue(Severity.Warning)
  case EmptyVoice(at: Location) extends Issue(Severity.Warning)
  case VoiceLengthMismatch(staff: String, lengths: List[Rational]) extends Issue(Severity.Warning)
  case RepeatOnce(at: Location) extends Issue(Severity.Warning)

  def message: String = this match
    case EmptyScore                          => "the score contains no staves"
    case StaffWithoutVoices(s)               => s"staff \"$s\" has no music"
    case TooManyVoices(s, n)                 => s"staff \"$s\" has $n voices; at most 4 are supported"
    case InvalidTimeSignature(s, t)          =>
      s"staff \"$s\" has an invalid time signature ${t.numerator}/${t.denominator}: the numerator must be positive and the denominator a power of two up to 128"
    case InvalidPickup(s, r)                 => s"staff \"$s\" has an invalid pickup: $r"
    case OverfullMeasure(at, e, a)           => s"$at: measure is too long, expected $e of a whole note but found $a"
    case EventCrossesBarline(at)             => s"$at: an event crosses a barline; split it into tied notes"
    case InteriorIncompleteMeasure(at, e, a) => s"$at: measure is too short, expected $e of a whole note but found $a"
    case EventOutsideMeasure(at)             => s"$at: music outside a measure, but this voice is written in explicit measures"
    case NestedMeasure(at)                   => s"$at: a measure inside another measure"
    case InvalidTie(at, r)                   => s"$at: invalid tie: $r"
    case InvalidSpan(at, sp, r)              => s"$at: invalid $sp: $r"
    case InconsistentTuplet(at, t)           => s"$at: incomplete ${t.actual}:${t.normal} tuplet group"
    case InvalidTempo(at, r)                 => s"$at: invalid tempo: $r"
    case InvalidRepeat(at, r)                => s"$at: invalid repeat: $r"
    case InvalidMetadataKey(k)               => s"metadata key \"$k\" must be non-empty and contain only letters"
    case IncompleteFirstMeasure(at, e, a)    => s"$at: first measure is short, expected $e but found $a"
    case IncompleteLastMeasure(at, e, a)     => s"$at: last measure is short, expected $e but found $a"
    case DuplicatePitchInChord(at, p)        => s"$at: chord contains $p more than once"
    case SingleEventSpan(at, sp)             => s"$at: $sp over a single event has no visible effect"
    case EmptyVoice(at)                      => s"$at: voice is empty"
    case VoiceLengthMismatch(s, ls)          => s"staff \"$s\": voices have different lengths (${ls.mkString(", ")})"
    case RepeatOnce(at)                      => s"$at: repeat played only once"

/** The outcome of validating a score. */
final case class ValidationReport(issues: List[Issue]):
  def errors: List[Issue] = issues.filter(_.severity == Severity.Error)
  def warnings: List[Issue] = issues.filter(_.severity == Severity.Warning)

  /** True when there are no errors. Warnings do not make a score invalid. */
  def isValid: Boolean = errors.isEmpty

  def ++(that: ValidationReport): ValidationReport = ValidationReport(issues ++ that.issues)

  override def toString: String =
    if issues.isEmpty then "no issues"
    else issues.map(i => s"${i.severity.toString.toUpperCase}: ${i.message}").mkString("\n")
