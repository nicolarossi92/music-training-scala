package io.github.nicolarossi92.musictraining.dsl

import io.github.nicolarossi92.musictraining.core.{
  Articulation, Chord, Duration, Dynamic, Interval, Music, MusicalEvent, Note, Phrase, Pitch, Rest, Span, Tempo, Tuplet
}

/** A non-empty set of pitches that becomes a [[Chord]] once given a duration. */
final case class Pitches(head: Pitch, tail: List[Pitch]):
  def toList: List[Pitch] = head :: tail

/** Marker for a silence that becomes a [[Rest]] once given a duration. */
case object Silence

/** A chord of one or more pitches, e.g. `chord(C4, E4, G4).half`. */
def chord(first: Pitch, others: Pitch*): Pitches = Pitches(first, others.toList)

/** A silence, e.g. `rest.quarter`. */
val rest: Silence.type = Silence

/** Evidence that an `A` can be given a duration, producing the event type `Out`. */
trait Timed[A]:
  type Out <: MusicalEvent
  def at(a: A, duration: Duration): Out

object Timed:

  type Aux[A, O <: MusicalEvent] = Timed[A] { type Out = O }

  given Aux[Pitch, Note] = new Timed[Pitch]:
    type Out = Note
    def at(a: Pitch, duration: Duration): Note = Note(a, duration)

  given Aux[Pitches, Chord] = new Timed[Pitches]:
    type Out = Chord
    def at(a: Pitches, duration: Duration): Chord = Chord(a.head, a.tail, duration)

  given Aux[Silence.type, Rest] = new Timed[Silence.type]:
    type Out = Rest
    def at(a: Silence.type, duration: Duration): Rest = Rest(duration)

extension [A](a: A)(using t: Timed[A])
  def breve: t.Out = t.at(a, Duration.Breve)
  def whole: t.Out = t.at(a, Duration.Whole)
  def half: t.Out = t.at(a, Duration.Half)
  def quarter: t.Out = t.at(a, Duration.Quarter)
  def eighth: t.Out = t.at(a, Duration.Eighth)
  def sixteenth: t.Out = t.at(a, Duration.Sixteenth)
  def thirtySecond: t.Out = t.at(a, Duration.ThirtySecond)
  def sixtyFourth: t.Out = t.at(a, Duration.SixtyFourth)
  def hundredTwentyEighth: t.Out = t.at(a, Duration.HundredTwentyEighth)

extension [E <: MusicalEvent](event: E)
  def dotted: event.Self = event.withDuration(event.duration.dotted)
  def doubleDotted: event.Self = event.withDuration(event.duration.doubleDotted)
  def triplet: event.Self = event.withDuration(event.duration.inTuplet(Tuplet.Triplet))
  def inTuplet(tuplet: Tuplet): event.Self = event.withDuration(event.duration.inTuplet(tuplet))

  def pp: event.Self = event.withExpression(event.expression.withDynamic(Dynamic.PP))
  def p: event.Self = event.withExpression(event.expression.withDynamic(Dynamic.P))
  def mp: event.Self = event.withExpression(event.expression.withDynamic(Dynamic.MP))
  def mf: event.Self = event.withExpression(event.expression.withDynamic(Dynamic.MF))
  def f: event.Self = event.withExpression(event.expression.withDynamic(Dynamic.F))
  def ff: event.Self = event.withExpression(event.expression.withDynamic(Dynamic.FF))

  def staccato: event.Self = event.withExpression(event.expression.withArticulation(Articulation.Staccato))
  def staccatissimo: event.Self =
    event.withExpression(event.expression.withArticulation(Articulation.Staccatissimo))
  def tenuto: event.Self = event.withExpression(event.expression.withArticulation(Articulation.Tenuto))
  def accent: event.Self = event.withExpression(event.expression.withArticulation(Articulation.Accent))
  def marcato: event.Self = event.withExpression(event.expression.withArticulation(Articulation.Marcato))
  def fermata: event.Self = event.withExpression(event.expression.withArticulation(Articulation.Fermata))

  /** A text annotation printed above the event. */
  def text(annotation: String): event.Self = event.withExpression(event.expression.withText(annotation))

/** The same marks on whole passages. Dynamics and text go on the first event, a fermata on the last one,
  * and articulations on every event.
  */
extension (music: Music)
  def pp: Music = music.mapFirstEvent(e => e.withExpression(e.expression.withDynamic(Dynamic.PP)))
  def p: Music = music.mapFirstEvent(e => e.withExpression(e.expression.withDynamic(Dynamic.P)))
  def mp: Music = music.mapFirstEvent(e => e.withExpression(e.expression.withDynamic(Dynamic.MP)))
  def mf: Music = music.mapFirstEvent(e => e.withExpression(e.expression.withDynamic(Dynamic.MF)))
  def f: Music = music.mapFirstEvent(e => e.withExpression(e.expression.withDynamic(Dynamic.F)))
  def ff: Music = music.mapFirstEvent(e => e.withExpression(e.expression.withDynamic(Dynamic.FF)))

  def staccato: Music = articulated(Articulation.Staccato)
  def staccatissimo: Music = articulated(Articulation.Staccatissimo)
  def tenuto: Music = articulated(Articulation.Tenuto)
  def accent: Music = articulated(Articulation.Accent)
  def marcato: Music = articulated(Articulation.Marcato)

  def fermata: Music =
    music.mapLastEvent(e => e.withExpression(e.expression.withArticulation(Articulation.Fermata)))

  def text(annotation: String): Music =
    music.mapFirstEvent(e => e.withExpression(e.expression.withText(annotation)))

  private def articulated(articulation: Articulation): Music =
    music.mapEvents(e => e.withExpression(e.expression.withArticulation(articulation)))

/** Evidence that an `A` denotes music; used instead of implicit conversions. */
trait ToMusic[-A]:
  def music(a: A): Music

object ToMusic:
  given [E <: MusicalEvent]: ToMusic[E] = event => Music.Event(event)
  given ToMusic[Music] = identity(_)
  given ToMusic[Tempo] = tempo => Music.TempoChange(tempo)
  given ToMusic[Phrase] = phrase => phrase.music

/** A tempo indication that can be placed in a sequence: `tempo("Allegro", Duration.Quarter, 120)`. */
def tempo(text: String): Tempo = Tempo.text(text)
def tempo(beat: Duration, perMinute: Int): Tempo = Tempo.metronome(beat, perMinute)
def tempo(text: String, beat: Duration, perMinute: Int): Tempo = Tempo(text, beat, perMinute)

/** An explicit measure. In a staff with a time signature, its content must fill exactly one bar. */
def measure[A](content: A)(using t: ToMusic[A]): Music = Music.Bar(t.music(content))

/** A named passage. The name is for organising the source; it does not change the printed score. */
def phrase[A](name: String)(content: A)(using t: ToMusic[A]): Phrase = Phrase(name, t.music(content))

extension [A](a: A)(using ta: ToMusic[A])
  /** Sequential composition: `a andThen b` plays `b` after `a`. Associative, with [[Music.empty]] as identity. */
  infix def andThen[B](b: B)(using tb: ToMusic[B]): Music =
    Music.sequence(ta.music(a), tb.music(b))

  /** Parallel composition: `a alongside b` plays both from the same starting point. */
  infix def alongside[B](b: B)(using tb: ToMusic[B]): Music =
    Music.parallel(ta.music(a), tb.music(b))

  /** Plays the music `times` times in a row. */
  infix def repeat(times: Int): Music = ta.music(a).repeat(times)

  /** Ties the last note of this music to the first note of `b`. */
  infix def tiedTo[B](b: B)(using tb: ToMusic[B]): Music = Music.Tied(ta.music(a), tb.music(b))

  /** A legato slur over the music. */
  def legato: Music = Music.Spanned(Span.Slur, ta.music(a))

  /** A phrase mark over the music. */
  def phrased: Music = Music.Spanned(Span.PhrasingSlur, ta.music(a))

  def crescendo: Music = Music.Spanned(Span.Crescendo, ta.music(a))

  def diminuendo: Music = Music.Spanned(Span.Diminuendo, ta.music(a))

  /** Repeat signs, optionally with one alternative ending per repetition. */
  def withRepeatSigns(times: Int, endings: Music*): Music = Music.Repeat(ta.music(a), times, endings.toVector)

  def transpose(semitones: Int): Music = ta.music(a).transpose(semitones)
  def transposeBy(interval: Interval): Music = ta.music(a).transposeBy(interval)
  def retrograde: Music = ta.music(a).retrograde
  def invert(axis: Pitch): Music = ta.music(a).invert(axis)
  def augment: Music = ta.music(a).augment
  def diminish: Music = ta.music(a).diminish
