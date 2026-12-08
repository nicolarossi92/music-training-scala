package io.github.nicolarossi92.musictraining.validation

import io.github.nicolarossi92.musictraining.core.*

import scala.collection.mutable.ListBuffer

/** Checks a score for musical and structural mistakes before it is serialised.
  *
  * Two ways of describing measures are understood. A voice that uses explicit `measure(...)` bars is checked
  * bar by bar. Any other voice in a staff with a time signature is cut into bars by position, and events that
  * cross a barline are reported. Staves without a time signature are unmetered and get no bar checks.
  */
object Validator:

  def validate(score: Score): ValidationReport =
    val issues = ListBuffer.empty[Issue]
    val staves = score.staves
    if staves.isEmpty then issues += Issue.EmptyScore
    score.metadata.foreach { (key, _) =>
      if !key.matches("[A-Za-z]+") then issues += Issue.InvalidMetadataKey(key)
    }
    staves.foreach(s => issues ++= validate(s).issues)
    ValidationReport(issues.toList)

  def validate(staff: Staff): ValidationReport =
    val issues = ListBuffer.empty[Issue]
    if staff.voices.isEmpty then issues += Issue.StaffWithoutVoices(staff.name)
    if staff.voices.size > 4 then issues += Issue.TooManyVoices(staff.name, staff.voices.size)

    staff.time.filterNot(_.isValid).foreach(t => issues += Issue.InvalidTimeSignature(staff.name, t))
    val barLength = staff.time.filter(_.isValid).map(_.barDuration)

    val pickup = staff.pickup.map(_.value)
    (staff.pickup, staff.time) match
      case (Some(_), None) => issues += Issue.InvalidPickup(staff.name, "a pickup needs a time signature")
      case (Some(_), Some(_)) =>
        for p <- pickup; bar <- barLength if p >= bar do
          issues += Issue.InvalidPickup(staff.name, s"a pickup of $p is not shorter than a bar ($bar)")
      case _ => ()

    staff.voices.zipWithIndex.foreach { (voice, i) =>
      issues ++= validateVoice(staff.name, i + 1, voice, barLength, pickup).issues
    }

    val lengths = staff.voices.filterNot(_.music.events.isEmpty).map(_.music.duration)
    if lengths.distinct.size > 1 then issues += Issue.VoiceLengthMismatch(staff.name, lengths)
    ValidationReport(issues.toList)

  private def validateVoice(
      staff: String,
      number: Int,
      voice: Voice,
      barLength: Option[Rational],
      pickup: Option[Rational]
  ): ValidationReport =
    val issues = ListBuffer.empty[Issue]
    val at = Location(staff, Some(number))
    val music = voice.music
    if music.events.isEmpty then issues += Issue.EmptyVoice(at)

    structure(music, at, issues)
    tuplets(music, at, issues)

    barLength.foreach { length =>
      val validPickup = pickup.filter(_ < length)
      if hasBar(music) then explicitBars(music, staff, number, length, validPickup, issues)
      else autoBars(music.expandRepeats, staff, number, length, validPickup, issues)
    }
    ValidationReport(issues.toList)

  private def children(m: Music): Vector[Music] = m match
    case Music.Event(_) | Music.TempoChange(_) => Vector.empty
    case Music.Sequence(parts)                 => parts
    case Music.Parallel(parts)                 => parts
    case Music.Bar(body)                       => Vector(body)
    case Music.Spanned(_, body)                => Vector(body)
    case Music.Tied(from, to)                  => Vector(from, to)
    case Music.Repeat(body, _, endings)        => body +: endings

  private def hasBar(m: Music): Boolean = m match
    case Music.Bar(_) => true
    case other        => children(other).exists(hasBar)

  private def firstNonEmpty(candidates: Iterator[Vector[MusicalEvent]]): Vector[MusicalEvent] =
    candidates.find(_.nonEmpty).getOrElse(Vector.empty)

  /** The events at the start or end of `m`; every part of a parallel contributes one. */
  private def edgeEvents(m: Music, atStart: Boolean): Vector[MusicalEvent] = m match
    case Music.Event(e)        => Vector(e)
    case Music.Parallel(parts) => parts.flatMap(edgeEvents(_, atStart))
    case Music.Sequence(parts) =>
      firstNonEmpty((if atStart then parts else parts.reverse).iterator.map(edgeEvents(_, atStart)))
    case Music.Tied(from, to) =>
      firstNonEmpty((if atStart then Vector(from, to) else Vector(to, from)).iterator.map(edgeEvents(_, atStart)))
    case Music.Repeat(body, _, endings) =>
      firstNonEmpty((if atStart then Vector(body) else endings.reverse :+ body).iterator.map(edgeEvents(_, atStart)))
    case other => children(other).flatMap(edgeEvents(_, atStart))

  /** Checks that do not depend on the time signature. */
  private def structure(m: Music, at: Location, issues: ListBuffer[Issue]): Unit =
    m match
      case Music.Event(c: Chord) =>
        c.pitches.groupBy(identity).collect { case (p, ps) if ps.size > 1 => p }.foreach { p =>
          issues += Issue.DuplicatePitchInChord(at, p)
        }
      case Music.Spanned(span, body) =>
        val count = body.events.size
        if count == 0 then issues += Issue.InvalidSpan(at, span, "it covers no notes")
        else if count == 1 && (span == Span.Slur || span == Span.PhrasingSlur) then
          issues += Issue.SingleEventSpan(at, span)
      case Music.Tied(from, to) =>
        val ends = edgeEvents(from, atStart = false)
        val starts = edgeEvents(to, atStart = true)
        if ends.isEmpty || starts.isEmpty then issues += Issue.InvalidTie(at, "there is nothing to tie")
        else if (ends ++ starts).exists(_.pitches.isEmpty) then
          issues += Issue.InvalidTie(at, "a rest cannot be tied")
        else if !ends.flatMap(_.pitches).exists(starts.flatMap(_.pitches).contains) then
          issues += Issue.InvalidTie(at, "the tied events share no pitch")
      case Music.Repeat(body, times, endings) =>
        if times < 1 then issues += Issue.InvalidRepeat(at, s"it must play at least once, got $times")
        else if endings.nonEmpty && endings.size != times then
          issues += Issue.InvalidRepeat(at, s"$times repetitions need $times endings, got ${endings.size}")
        else if times == 1 then issues += Issue.RepeatOnce(at)
        if body.events.isEmpty then issues += Issue.InvalidRepeat(at, "the repeated music is empty")
      case Music.TempoChange(t) =>
        if t.metronome.exists(_.perMinute <= 0) then
          issues += Issue.InvalidTempo(at, "beats per minute must be positive")
        if t.text.isEmpty && t.metronome.isEmpty then
          issues += Issue.InvalidTempo(at, "it has neither text nor metronome")
      case _ => ()
    children(m).foreach(structure(_, at, issues))

  /** Durations in playing order, with `None` wherever a tuplet group cannot continue. */
  private def lineDurations(m: Music): Vector[Option[Duration]] = m match
    case Music.Event(e)                 => Vector(Some(e.duration))
    case Music.Sequence(parts)          => parts.flatMap(lineDurations)
    case Music.Spanned(_, body)         => lineDurations(body)
    case Music.Tied(from, to)           => lineDurations(from) ++ lineDurations(to)
    case Music.Bar(body)                => None +: lineDurations(body) :+ None
    case Music.Parallel(parts)          => None +: parts.flatMap(lineDurations(_) :+ None)
    case Music.Repeat(body, _, endings) => None +: (body +: endings).flatMap(lineDurations(_) :+ None)
    case Music.TempoChange(_)           => Vector(None)

  private def tuplets(m: Music, at: Location, issues: ListBuffer[Issue]): Unit =
    var run = Vector.empty[Duration]
    var current = Option.empty[Tuplet]

    def close(): Unit =
      if run.nonEmpty then issues += Issue.InconsistentTuplet(at, current.get)
      run = Vector.empty

    lineDurations(m).foreach {
      case None => close()
      case Some(d) =>
        d.tuplet match
          case None => close()
          case Some(t) =>
            if !current.contains(t) then close()
            current = Some(t)
            run = run :+ d
            if Tuplet.isComplete(run, t) then run = Vector.empty
    }
    close()

  private def explicitBars(
      music: Music,
      staff: String,
      voice: Int,
      barLength: Rational,
      pickup: Option[Rational],
      issues: ListBuffer[Issue]
  ): Unit =
    final case class BarInfo(index: Int, expected: Rational, actual: Rational)
    val bars = ListBuffer.empty[BarInfo]
    var reportedOutside = false
    def loc(bar: Int) = Location(staff, Some(voice), Some(bar))

    def go(m: Music, next: Int, inBar: Boolean): Int = m match
      case Music.Event(_) =>
        if !inBar && !reportedOutside then
          reportedOutside = true
          issues += Issue.EventOutsideMeasure(loc(next))
        next
      case Music.Parallel(parts) => parts.map(go(_, next, inBar)).maxOption.getOrElse(next)
      case Music.Bar(body) =>
        if inBar then issues += Issue.NestedMeasure(loc(next))
        val expected = if next == 1 then pickup.getOrElse(barLength) else barLength
        bars += BarInfo(next, expected, body.duration)
        math.max(next + 1, go(body, next, inBar = true))
      case Music.Tied(from, to)           => go(to, go(from, next, inBar), inBar)
      case Music.Repeat(body, _, endings) => endings.foldLeft(go(body, next, inBar))((n, e) => go(e, n, inBar))
      case other                          => children(other).foldLeft(next)((n, c) => go(c, n, inBar))

    go(music, 1, inBar = false)
    val last = bars.map(_.index).maxOption.getOrElse(0)
    bars.foreach { bar =>
      val at = loc(bar.index)
      if bar.actual > bar.expected then issues += Issue.OverfullMeasure(at, bar.expected, bar.actual)
      else if bar.actual < bar.expected then
        if bar.index == 1 then issues += Issue.IncompleteFirstMeasure(at, bar.expected, bar.actual)
        else if bar.index == last then issues += Issue.IncompleteLastMeasure(at, bar.expected, bar.actual)
        else issues += Issue.InteriorIncompleteMeasure(at, bar.expected, bar.actual)
    }

  private def autoBars(
      music: Music,
      staff: String,
      voice: Int,
      barLength: Rational,
      pickup: Option[Rational],
      issues: ListBuffer[Issue]
  ): Unit =
    val firstBoundary = pickup.getOrElse(barLength)

    def floor(r: Rational): BigInt = r.numerator / r.denominator

    def barOf(position: Rational): Int =
      if position < firstBoundary then 1 else 2 + floor((position - firstBoundary) / barLength).toInt

    def nextBoundary(position: Rational): Rational =
      if position < firstBoundary then firstBoundary
      else firstBoundary + barLength * Rational(floor((position - firstBoundary) / barLength).toLong + 1)

    def walk(m: Music, start: Rational): Rational = m match
      case Music.Event(e) =>
        val end = start + e.duration.value
        if nextBoundary(start) < end then
          issues += Issue.EventCrossesBarline(Location(staff, Some(voice), Some(barOf(start))))
        end
      case Music.Parallel(parts)          => parts.map(walk(_, start)).maxOption.getOrElse(start)
      case Music.Repeat(body, _, endings) => (body +: endings).foldLeft(start)((p, c) => walk(c, p))
      case Music.TempoChange(_)           => start
      case other                          => children(other).foldLeft(start)((p, c) => walk(c, p))

    val total = walk(music, Rational.Zero)
    if total.signum > 0 then
      val at = Location(staff, Some(voice), Some(barOf(total)))
      if total < firstBoundary then issues += Issue.IncompleteFirstMeasure(at, firstBoundary, total)
      else
        val filled = (total - firstBoundary) - barLength * Rational(floor((total - firstBoundary) / barLength).toLong)
        if !filled.isZero then issues += Issue.IncompleteLastMeasure(at, barLength, filled)
