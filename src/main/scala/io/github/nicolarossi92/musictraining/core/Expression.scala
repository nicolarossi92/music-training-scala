package io.github.nicolarossi92.musictraining.core

/** Per-note markings. Declared in the order LilyPond output uses for them. */
enum Articulation:
  case Staccato, Staccatissimo, Tenuto, Accent, Marcato, Fermata

/** Dynamic levels. */
enum Dynamic:
  case PP, P, MP, MF, F, FF

/** Marks attached to a single event: articulations, a dynamic level and a text annotation. */
final case class Expression(
    articulations: Set[Articulation] = Set.empty,
    dynamic: Option[Dynamic] = None,
    text: Option[String] = None
):
  def withArticulation(articulation: Articulation): Expression =
    copy(articulations = articulations + articulation)

  def withDynamic(level: Dynamic): Expression = copy(dynamic = Some(level))

  def withText(annotation: String): Expression = copy(text = Some(annotation))

object Expression:
  val empty: Expression = Expression()

/** Marks that extend over a stretch of music. */
enum Span:
  /** Legato slur. */
  case Slur

  /** Phrase mark (phrasing slur). */
  case PhrasingSlur

  case Crescendo

  case Diminuendo

  /** The span as seen when the music is played backwards. */
  def reversed: Span = this match
    case Crescendo  => Diminuendo
    case Diminuendo => Crescendo
    case other      => other

/** A metronome mark: `beat = perMinute`. */
final case class Metronome(beat: Duration, perMinute: Int)

/** A tempo indication: an agogic text such as "Allegro", a metronome mark, or both. */
final case class Tempo(text: Option[String], metronome: Option[Metronome])

object Tempo:
  def text(text: String): Tempo = Tempo(Some(text), None)
  def metronome(beat: Duration, perMinute: Int): Tempo = Tempo(None, Some(Metronome(beat, perMinute)))
  def apply(text: String, beat: Duration, perMinute: Int): Tempo =
    Tempo(Some(text), Some(Metronome(beat, perMinute)))
