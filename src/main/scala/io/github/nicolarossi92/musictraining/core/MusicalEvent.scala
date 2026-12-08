package io.github.nicolarossi92.musictraining.core

/** Anything that occupies time in a musical line. */
sealed trait MusicalEvent:

  /** The concrete event type, so that re-timing preserves it. */
  type Self <: MusicalEvent

  def duration: Duration

  def expression: Expression

  def withDuration(duration: Duration): Self

  def withExpression(expression: Expression): Self

  /** Applies `f` to every pitch of this event; rests are unchanged. */
  def mapPitches(f: Pitch => Pitch): Self

  def pitches: List[Pitch]

/** A single pitched event. */
final case class Note(pitch: Pitch, duration: Duration, expression: Expression = Expression.empty)
    extends MusicalEvent:
  type Self = Note
  def withDuration(duration: Duration): Note = copy(duration = duration)
  def withExpression(expression: Expression): Note = copy(expression = expression)
  def mapPitches(f: Pitch => Pitch): Note = copy(pitch = f(pitch))
  def pitches: List[Pitch] = List(pitch)

/** A silence. */
final case class Rest(duration: Duration, expression: Expression = Expression.empty) extends MusicalEvent:
  type Self = Rest
  def withDuration(duration: Duration): Rest = copy(duration = duration)
  def withExpression(expression: Expression): Rest = copy(expression = expression)
  def mapPitches(f: Pitch => Pitch): Rest = this
  def pitches: List[Pitch] = Nil

/** Several pitches sounded together. A chord always contains at least one pitch. */
final case class Chord(head: Pitch, tail: List[Pitch], duration: Duration, expression: Expression = Expression.empty)
    extends MusicalEvent:
  type Self = Chord

  def pitches: List[Pitch] = head :: tail

  def withDuration(duration: Duration): Chord = copy(duration = duration)
  def withExpression(expression: Expression): Chord = copy(expression = expression)
  def mapPitches(f: Pitch => Pitch): Chord = copy(head = f(head), tail = tail.map(f))

object Chord:

  def of(duration: Duration, first: Pitch, rest: Pitch*): Chord = Chord(first, rest.toList, duration)

  /** Returns `None` when `pitches` is empty. */
  def fromPitches(pitches: Seq[Pitch], duration: Duration): Option[Chord] =
    pitches.toList match
      case Nil          => None
      case head :: tail => Some(Chord(head, tail, duration))
