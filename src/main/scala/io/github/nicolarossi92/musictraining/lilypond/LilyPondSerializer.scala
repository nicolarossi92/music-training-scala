package io.github.nicolarossi92.musictraining.lilypond

import io.github.nicolarossi92.musictraining.core.*

/** Turns the domain model into LilyPond source text.
  *
  * Pure and deterministic: the same input always gives the same text. It writes absolute pitches with an
  * explicit duration on every event, one line per bar. It does not validate; use `Validator` first.
  */
object LilyPondSerializer:

  /** A complete `.ly` file for the score. */
  def serialize(score: Score, options: LilyPondOptions = LilyPondOptions()): String =
    val writer = new Writer(options)
    val lines = Vector.newBuilder[String]
    lines += s"""\\version ${quote(options.version)}"""
    lines += ""
    val header = headerFields(score)
    if header.nonEmpty then
      lines += "\\header {"
      header.foreach((k, v) => lines += s"${writer.pad(1)}$k = ${quote(v)}")
      lines += "}"
      lines += ""
    lines += "\\score {"
    lines += s"${writer.pad(1)}<<"
    score.elements.foreach(e => lines ++= writer.element(e, 2))
    lines += s"${writer.pad(1)}>>"
    if options.layout then lines += s"${writer.pad(1)}\\layout { }"
    if options.midi then lines += s"${writer.pad(1)}\\midi { }"
    lines += "}"
    lines.result().mkString("", "\n", "\n")

  /** Just the notes of a piece of music, as it appears inside a staff. Useful for tests and for embedding. */
  def serializeMusic(music: Music, options: LilyPondOptions = LilyPondOptions()): String =
    new Writer(options).music(music, 0, barChecks = true).mkString("\n")

  /** LilyPond pitch name in absolute mode, e.g. `cis'` for C#4. */
  def pitch(p: Pitch): String =
    val letter = p.pitchClass.toString.toLowerCase
    val accidental = p.accidental match
      case Accidental.DoubleFlat  => "eses"
      case Accidental.Flat        => "es"
      case Accidental.Natural     => ""
      case Accidental.Sharp       => "is"
      case Accidental.DoubleSharp => "isis"
    val shift = p.octave.number - 3
    val marks = if shift >= 0 then "'" * shift else "," * -shift
    letter + accidental + marks

  /** LilyPond duration, e.g. `4.` for a dotted quarter. Tuplets are written around the notes, not here. */
  def duration(d: Duration): String =
    val base = if d.base == BaseValue.Breve then "\\breve" else d.base.value.reciprocal.numerator.toString
    base + "." * d.dots.count

  /** A quoted LilyPond string with backslashes and quotes escaped. */
  def quote(s: String): String =
    "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", " ").replace("\n", " ") + "\""

  private def headerFields(score: Score): List[(String, String)] =
    val title = if score.title.isEmpty then Nil else List("title" -> score.title)
    title ++ score.composer.map("composer" -> _).toList ++ score.metadata

  private def noteName(n: NoteName): String =
    val accidental = n.accidental match
      case Accidental.DoubleFlat  => "eses"
      case Accidental.Flat        => "es"
      case Accidental.Natural     => ""
      case Accidental.Sharp       => "is"
      case Accidental.DoubleSharp => "isis"
    n.pitchClass.toString.toLowerCase + accidental

  private def tempoText(t: Tempo): String =
    val text = t.text.map(quote)
    val metronome = t.metronome.map(m => s"${duration(m.beat.copy(tuplet = None))} = ${m.perMinute}")
    ("\\tempo" :: (text.toList ++ metronome.toList)).mkString(" ")

  private def articulationText(a: Articulation): String = a match
    case Articulation.Staccato      => "-."
    case Articulation.Staccatissimo => "-!"
    case Articulation.Tenuto        => "--"
    case Articulation.Accent        => "->"
    case Articulation.Marcato       => "-^"
    case Articulation.Fermata       => "\\fermata"

  private def isHairpin(span: Span): Boolean = span == Span.Crescendo || span == Span.Diminuendo

  /** Span marks and ties collected for one event while walking the tree. */
  private final case class Marks(starts: Vector[Span] = Vector.empty, ends: Vector[Span] = Vector.empty, tie: Boolean = false):
    def ++(that: Marks): Marks = Marks(starts ++ that.starts, ends ++ that.ends, tie || that.tie)

  private val noMarks = Marks()

  private enum Tok:
    case Ev(event: MusicalEvent, marks: Marks)
    case Raw(text: String)
    case Bar
    case Par(parts: Vector[Vector[Tok]])
    case Rep(body: Vector[Tok], times: Int, endings: Vector[Vector[Tok]])
    case Group(tuplet: Tuplet, body: Vector[Tok.Ev])

  private def emit(music: Music, first: Marks, last: Marks): Vector[Tok] = music match
    case Music.Event(e) => Vector(Tok.Ev(e, first ++ last))
    case Music.Sequence(parts) =>
      val withEvents = parts.indices.filter(i => parts(i).events.nonEmpty)
      parts.zipWithIndex.flatMap { (part, i) =>
        val f = if withEvents.headOption.contains(i) then first else noMarks
        val l = if withEvents.lastOption.contains(i) then last else noMarks
        emit(part, f, l)
      }
    case Music.Parallel(parts) =>
      parts.map(emit(_, first, last)) match
        case Vector(single) => single
        case many           => Vector(Tok.Par(many))
    case Music.Bar(body)            => emit(body, first, last) :+ Tok.Bar
    case Music.Spanned(span, body)  => emit(body, first.copy(starts = first.starts :+ span), last.copy(ends = last.ends :+ span))
    case Music.Tied(from, to) =>
      if from.events.isEmpty || to.events.isEmpty then emit(Music.sequence(from, to), first, last)
      else emit(from, first, Marks(tie = true)) ++ emit(to, noMarks, last)
    case Music.Repeat(body, times, endings) =>
      val lastWithEvents = endings.lastIndexWhere(_.events.nonEmpty)
      val bodyLast = if lastWithEvents < 0 then last else noMarks
      val endingToks = endings.zipWithIndex.map((e, i) => emit(e, noMarks, if i == lastWithEvents then last else noMarks))
      Vector(Tok.Rep(emit(body, first, bodyLast), times, endingToks))
    case Music.TempoChange(t) => Vector(Tok.Raw(tempoText(t)))

  private def complete(run: Vector[Tok.Ev], tuplet: Tuplet): Boolean =
    Tuplet.isComplete(run.map(_.event.duration), tuplet)

  /** Wraps runs of tuplet events in `\tuplet` groups, closing a group once it holds a whole number of tuplets. */
  private def group(toks: Vector[Tok]): Vector[Tok] =
    val out = Vector.newBuilder[Tok]
    var run = Vector.empty[Tok.Ev]
    var current: Option[Tuplet] = None

    def flush(): Unit =
      if run.nonEmpty then out += Tok.Group(current.get, run)
      run = Vector.empty

    toks.foreach {
      case ev: Tok.Ev =>
        ev.event.duration.tuplet match
          case None =>
            flush()
            out += ev
          case Some(t) =>
            if !current.contains(t) then flush()
            current = Some(t)
            run = run :+ ev
            if complete(run, t) then flush()
      case Tok.Par(parts) =>
        flush()
        out += Tok.Par(parts.map(group))
      case Tok.Rep(body, times, endings) =>
        flush()
        out += Tok.Rep(group(body), times, endings.map(group))
      case other =>
        flush()
        out += other
    }
    flush()
    out.result()

  private final class Writer(options: LilyPondOptions):

    def pad(level: Int): String = " " * (level * options.indent)

    def music(m: Music, level: Int, barChecks: Boolean): Vector[String] =
      lines(group(emit(m, noMarks, noMarks)), level, barChecks)

    def element(e: ScoreElement, level: Int): Vector[String] = e match
      case s: Staff => staff(s, level)
      case PianoStaff(name, upper, lower) =>
        container("PianoStaff", name, Vector(upper, lower).flatMap(staff(_, level + 1)), level)
      case StaffGroup(name, elements) =>
        container("StaffGroup", name, elements.toVector.flatMap(element(_, level + 1)), level)

    private def container(kind: String, name: String, body: Vector[String], level: Int): Vector[String] =
      Vector(s"${pad(level)}\\new $kind${instrumentName(name)} <<") ++ body :+ s"${pad(level)}>>"

    private def instrumentName(name: String): String =
      if name.isEmpty then "" else s" \\with { instrumentName = ${quote(name)} }"

    private def staff(s: Staff, level: Int): Vector[String] =
      val inner = level + 1
      val clef = s.clef.toString.toLowerCase
      val key = s"\\key ${noteName(s.key.tonic)} \\${s.key.mode.toString.toLowerCase}"
      val metric = s.time.isDefined
      val time = s.time.fold("\\cadenzaOn")(t => s"\\time ${t.numerator}/${t.denominator}")
      val partial = if metric then s.pickup.map(p => s"\\partial ${duration(p)}").toVector else Vector.empty
      val prefix = (Vector(s"\\clef $clef", key, time) ++ partial).map(pad(inner) + _)
      val voices = s.voices match
        case Nil           => Vector.empty
        case single :: Nil => music(single.music, inner, metric)
        case several =>
          val voiceCommands = Vector("\\voiceOne", "\\voiceTwo", "\\voiceThree", "\\voiceFour")
          val blocks = several.zipWithIndex.flatMap { (voice, i) =>
            val command = voiceCommands.lift(i).map(c => Vector(pad(inner + 2) + c)).getOrElse(Vector.empty)
            Vector(s"${pad(inner + 1)}\\new Voice {") ++ command ++ music(voice.music, inner + 2, metric) :+
              s"${pad(inner + 1)}}"
          }
          Vector(s"${pad(inner)}<<") ++ blocks :+ s"${pad(inner)}>>"
      Vector(s"${pad(level)}\\new Staff${instrumentName(s.name)} {") ++ prefix ++ voices :+ s"${pad(level)}}"

    private def lines(toks: Vector[Tok], level: Int, barChecks: Boolean): Vector[String] =
      val out = Vector.newBuilder[String]
      val current = new StringBuilder

      def flush(): Unit =
        if current.nonEmpty then out += pad(level) + current.toString
        current.clear()

      def atom(s: String): Unit =
        if current.nonEmpty && level * options.indent + current.length + 1 + s.length > options.lineWidth then flush()
        if current.nonEmpty then current.append(' ')
        current.append(s)

      toks.foreach {
        case Tok.Ev(e, marks) => atom(event(e, marks))
        case Tok.Group(t, body) =>
          atom(s"\\tuplet ${t.actual}/${t.normal} {")
          body.foreach(ev => atom(event(ev.event, ev.marks)))
          atom("}")
        case Tok.Raw(text) =>
          flush()
          atom(text)
          flush()
        case Tok.Bar =>
          if barChecks then atom("|")
          flush()
        case Tok.Par(parts) =>
          flush()
          out += s"${pad(level)}<<"
          parts.zipWithIndex.foreach { (part, i) =>
            if i > 0 then out += s"${pad(level + 1)}\\\\"
            out += s"${pad(level + 1)}{"
            out ++= lines(part, level + 2, barChecks)
            out += s"${pad(level + 1)}}"
          }
          out += s"${pad(level)}>>"
        case Tok.Rep(body, times, endings) =>
          flush()
          out += s"${pad(level)}\\repeat volta $times {"
          out ++= lines(body, level + 1, barChecks)
          out += s"${pad(level)}}"
          if endings.nonEmpty then
            out += s"${pad(level)}\\alternative {"
            endings.foreach { ending =>
              out += s"${pad(level + 1)}{"
              out ++= lines(ending, level + 2, barChecks)
              out += s"${pad(level + 1)}}"
            }
            out += s"${pad(level)}}"
      }
      flush()
      out.result()

  private def event(e: MusicalEvent, marks: Marks): String =
    val body = e match
      case Note(p, d, _)        => pitch(p) + duration(d)
      case Rest(d, _)           => "r" + duration(d)
      case c: Chord             => c.pitches.map(pitch).mkString("<", " ", ">") + duration(c.duration)
    body + postfix(e.expression, marks)

  private def postfix(expression: Expression, marks: Marks): String =
    val out = new StringBuilder
    expression.articulations.toList.sortBy(_.ordinal).foreach(a => out ++= articulationText(a))
    expression.dynamic.foreach(d => out ++= "\\" + d.toString.toLowerCase)
    expression.text.foreach(t => out ++= "^" + quote(t))

    def hairpin(starts: Boolean): Option[Span] =
      (if starts then marks.starts else marks.ends).find(isHairpin)
    def has(span: Span, starts: Boolean): Boolean = (if starts then marks.starts else marks.ends).contains(span)

    // A slur that starts and ends on the same event has no extent, so it is left out.
    def slurEnd(span: Span, open: String) = if has(span, starts = false) && !has(span, starts = true) then out ++= open
    def slurStart(span: Span, open: String) = if has(span, starts = true) && !has(span, starts = false) then out ++= open

    val hairStart = hairpin(starts = true)
    val hairEnd = hairpin(starts = false)
    val hairEndText = if expression.dynamic.isDefined then "" else "\\!"
    val sameHairpin = hairStart.isDefined && hairStart == hairEnd

    if hairEnd.isDefined && !sameHairpin then out ++= hairEndText
    slurEnd(Span.Slur, ")")
    slurEnd(Span.PhrasingSlur, "\\)")
    hairStart.foreach(h => out ++= (if h == Span.Crescendo then "\\<" else "\\>"))
    if sameHairpin then out ++= hairEndText
    slurStart(Span.Slur, "(")
    slurStart(Span.PhrasingSlur, "\\(")
    if marks.tie then out ++= "~"
    out.result()
