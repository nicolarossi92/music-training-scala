package io.github.nicolarossi92.musictraining.core

/** Music as a tree: events combined sequentially and in parallel, plus structure and markings.
  *
  * The structural cases only add information: `Bar` marks an explicit measure, `Spanned` a slur or hairpin,
  * `Tied` a tie, `Repeat` repeat signs and `TempoChange` a tempo indication.
  */
enum Music:
  case Event(event: MusicalEvent)
  case Sequence(parts: Vector[Music])
  case Parallel(parts: Vector[Music])

  /** An explicit measure. */
  case Bar(body: Music)

  case Spanned(span: Span, body: Music)

  /** Ties the last event of `from` to the first event of `to`. */
  case Tied(from: Music, to: Music)

  /** Repeat signs. `endings` is empty, or holds one alternative ending per repetition. */
  case Repeat(body: Music, times: Int, endings: Vector[Music])

  case TempoChange(tempo: Tempo)

  /** Length in whole notes; parallel parts take the longest. */
  def duration: Rational = this match
    case Event(e)                 => e.duration.value
    case Sequence(parts)          => parts.foldLeft(Rational.Zero)(_ + _.duration)
    case Parallel(parts)          => parts.foldLeft(Rational.Zero)(_ `max` _.duration)
    case Bar(body)                => body.duration
    case Spanned(_, body)         => body.duration
    case Tied(from, to)           => from.duration + to.duration
    case Repeat(body, times, ends) => body.duration * Rational(times.toLong) + ends.foldLeft(Rational.Zero)(_ + _.duration)
    case TempoChange(_)           => Rational.Zero

  /** True when there is nothing to play and nothing to print. */
  def isEmpty: Boolean = this match
    case Event(_)              => false
    case Sequence(parts)       => parts.forall(_.isEmpty)
    case Parallel(parts)       => parts.forall(_.isEmpty)
    case Bar(_)                => false
    case Spanned(_, body)      => body.isEmpty
    case Tied(from, to)        => from.isEmpty && to.isEmpty
    case Repeat(body, _, ends) => body.isEmpty && ends.forall(_.isEmpty)
    case TempoChange(_)        => false

  /** Plays the music `times` times in a row. */
  def repeat(times: Int): Music =
    require(times >= 0, s"cannot repeat $times times")
    Music.sequence(Vector.fill(times)(this)*)

  /** Rebuilds this node with `f` applied to each direct child. */
  def mapParts(f: Music => Music): Music = this match
    case Event(_)                  => this
    case Sequence(parts)           => Sequence(parts.map(f))
    case Parallel(parts)           => Parallel(parts.map(f))
    case Bar(body)                 => Bar(f(body))
    case Spanned(span, body)       => Spanned(span, f(body))
    case Tied(from, to)            => Tied(f(from), f(to))
    case Repeat(body, times, ends) => Repeat(f(body), times, ends.map(f))
    case TempoChange(_)            => this

  /** Replaces every event with `f(event)`. */
  def mapEvents(f: MusicalEvent => MusicalEvent): Music = this match
    case Event(e) => Event(f(e))
    case other    => other.mapParts(_.mapEvents(f))

  def mapPitches(f: Pitch => Pitch): Music = mapEvents(_.mapPitches(f))

  /** Applies `f` to the first event in time; to the first event of each part when parallel. */
  def mapFirstEvent(f: MusicalEvent => MusicalEvent): Music = mapEdge(f, atStart = true)._1

  /** Applies `f` to the last event in time; to the last event of each part when parallel. */
  def mapLastEvent(f: MusicalEvent => MusicalEvent): Music = mapEdge(f, atStart = false)._1

  private def mapEdge(f: MusicalEvent => MusicalEvent, atStart: Boolean): (Music, Boolean) =
    def inOrder(parts: Vector[Music]): (Vector[Music], Boolean) =
      val indices = if atStart then parts.indices else parts.indices.reverse
      indices.foldLeft((parts, false)) { case ((acc, done), i) =>
        if done then (acc, true)
        else
          val (updated, applied) = acc(i).mapEdge(f, atStart)
          (acc.updated(i, updated), applied)
      }

    this match
      case Event(e)            => (Event(f(e)), true)
      case Sequence(parts)     => val (ps, ok) = inOrder(parts); (Sequence(ps), ok)
      case Parallel(parts)     =>
        val results = parts.map(_.mapEdge(f, atStart))
        (Parallel(results.map(_._1)), results.exists(_._2))
      case Bar(body)           => val (b, ok) = body.mapEdge(f, atStart); (Bar(b), ok)
      case Spanned(span, body) => val (b, ok) = body.mapEdge(f, atStart); (Spanned(span, b), ok)
      case Tied(from, to)      =>
        val (ps, ok) = inOrder(Vector(from, to))
        (Tied(ps(0), ps(1)), ok)
      case Repeat(body, times, ends) =>
        if atStart then
          val (b, ok) = body.mapEdge(f, atStart)
          (Repeat(b, times, ends), ok)
        else
          val (es, okEnds) = inOrder(ends)
          if okEnds then (Repeat(body, times, es), true)
          else
            val (b, ok) = body.mapEdge(f, atStart)
            (Repeat(b, times, ends), ok)
      case TempoChange(_)      => (this, false)

  /** Every event, in order of appearance (parallel parts one after the other). */
  def events: Vector[MusicalEvent] = this match
    case Event(e)                  => Vector(e)
    case Sequence(parts)           => parts.flatMap(_.events)
    case Parallel(parts)           => parts.flatMap(_.events)
    case Bar(body)                 => body.events
    case Spanned(_, body)          => body.events
    case Tied(from, to)            => from.events ++ to.events
    case Repeat(body, _, ends)     => body.events ++ ends.flatMap(_.events)
    case TempoChange(_)            => Vector.empty

  /** Writes repeats out in full, as they are played. */
  def expandRepeats: Music = this match
    case Repeat(body, times, ends) =>
      val passes = (0 until times).map { i =>
        Music.sequence(body.expandRepeats +: ends.lift(i).map(_.expandRepeats).toVector*)
      }
      Music.sequence(passes*)
    case Sequence(parts) => Music.sequence(parts.map(_.expandRepeats)*)
    case Parallel(parts) => Music.parallel(parts.map(_.expandRepeats)*)
    case other           => other.mapParts(_.expandRepeats)

  /** Plays the music backwards. Applying it twice gives back the original. */
  def retrograde: Music = this match
    case Event(_)                      => this
    case Sequence(parts)               => Sequence(parts.reverse.map(_.retrograde))
    case Parallel(parts)               => Parallel(parts.map(_.retrograde))
    case Bar(body)                     => Bar(body.retrograde)
    case Spanned(span, body)           => Spanned(span.reversed, body.retrograde)
    case Tied(from, to)                => Tied(to.retrograde, from.retrograde)
    case Repeat(body, times, ends) if ends.isEmpty => Repeat(body.retrograde, times, ends)
    case _: Repeat                     => expandRepeats.retrograde
    case TempoChange(_)                => this

  /** Moves every pitch by `semitones`.
    *
    * @throws IllegalArgumentException if a pitch would leave the supported octave range
    */
  def transpose(semitones: Int): Music =
    mapPitches(p => p.transposeSemitones(semitones).getOrElse(Music.outOfRange(p)))

  /** Moves every pitch by an interval, keeping spelling consistent.
    *
    * @throws IllegalArgumentException if a pitch would leave the supported octave range
    */
  def transposeBy(interval: Interval): Music =
    mapPitches(p => p.transpose(interval).getOrElse(Music.outOfRange(p)))

  /** Mirrors every pitch around `axis`.
    *
    * @throws IllegalArgumentException if a pitch would leave the supported octave range
    */
  def invert(axis: Pitch): Music =
    mapPitches(p => p.invert(axis).getOrElse(Music.outOfRange(p)))

  /** Doubles every note value.
    *
    * @throws IllegalArgumentException if a value is already a breve
    */
  def augment: Music =
    mapEvents(e => e.withDuration(e.duration.doubled.getOrElse(Music.unrepresentable(e.duration))))

  /** Halves every note value.
    *
    * @throws IllegalArgumentException if a value is already the shortest supported
    */
  def diminish: Music =
    mapEvents(e => e.withDuration(e.duration.halved.getOrElse(Music.unrepresentable(e.duration))))

object Music:

  val empty: Music = Music.Sequence(Vector.empty)

  /** Sequential composition that flattens nested sequences, drops empty parts and unwraps singletons. */
  def sequence(parts: Music*): Music =
    val flat = parts.toVector.flatMap {
      case Music.Sequence(inner) => inner
      case other                 => Vector(other)
    }.filterNot(_.isEmpty)
    flat match
      case Vector()  => empty
      case Vector(m) => m
      case many      => Music.Sequence(many)

  /** Parallel composition that flattens nested parallels, drops empty parts and unwraps singletons. */
  def parallel(parts: Music*): Music =
    val flat = parts.toVector.flatMap {
      case Music.Parallel(inner) => inner
      case other                 => Vector(other)
    }.filterNot(_.isEmpty)
    flat match
      case Vector()  => empty
      case Vector(m) => m
      case many      => Music.Parallel(many)

  private def outOfRange(p: Pitch): Nothing =
    throw new IllegalArgumentException(s"transformation moves $p outside the supported octave range")

  private def unrepresentable(d: Duration): Nothing =
    throw new IllegalArgumentException(s"cannot scale $d: the result is not a supported note value")
