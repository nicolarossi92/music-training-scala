package io.github.nicolarossi92.musictraining.examples

import io.github.nicolarossi92.musictraining.lilypond.*
import io.github.nicolarossi92.musictraining.rendering.*
import io.github.nicolarossi92.musictraining.validation.*

/** Prints the LilyPond source of every example: `sbt "runMain io.github.nicolarossi92.musictraining.examples.printAll"`. */
@main def printAll(): Unit =
  Examples.all.foreach { (name, s) =>
    println(s"%%% $name")
    println(s.toLilyPond)
  }

/** Renders a score to PDF and MIDI in the `target/examples` directory; needs LilyPond installed.
  * Pass an example name (see [[Examples.all]]) or nothing to render the C major scale.
  */
@main def exportExample(name: String*): Unit =
  val wanted = name.headOption.getOrElse("c-major-scale")
  Examples.all.find(_._1 == wanted) match
    case None => println(s"Unknown example '$wanted'. Available: ${Examples.all.map(_._1).mkString(", ")}")
    case Some((n, s)) =>
      val report = s.validate
      if report.issues.nonEmpty then println(report)
      List("pdf", "mid").foreach { ext =>
        s.renderTo(s"target/examples/$n.$ext") match
          case Right(result) => println(s"Wrote ${result.files.mkString(", ")}")
          case Left(error)   => println(s"Could not render $ext: ${error.message}")
      }
