package com.nivi.app.ui.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** The maths of the knot's motion, kept apart from drawing so it can be tested on its own. */
internal object KnotMotion {
  private fun inOut(p: Float) = if (p < 0.5f) 4 * p * p * p else 1 - (-2 * p + 2).pow(3) / 2
  private fun out(p: Float) = 1 - (1 - p).pow(3)

  /** How much of [piece] the moving tip has drawn at [tie] (0 untied, 1 tied). The tip eases in and out. */
  fun shown(piece: KnotPiece, tie: Float) =
    (inOut(tie.coerceIn(0f, 1f)) * KnotPaths.TOTAL - piece.start).coerceIn(0f, piece.length)

  /** The whole mark turns into place from -28 degrees, so the tying reads as a pull, not a trace. */
  fun turn(tie: Float) = -28f * (1 - out(tie.coerceIn(0f, 1f)))

  fun grow(tie: Float) = 0.9f + 0.1f * out(tie.coerceIn(0f, 1f))

  /**
   * The part of [piece] lit by a swell [swell] long centred at [head] (distance along the line), or null.
   * The line is a closed loop, so a swell near the start also reaches back onto the last piece.
   */
  fun lightSpan(piece: KnotPiece, head: Float, swell: Float): ClosedFloatingPointRange<Float>? {
    val total = KnotPaths.TOTAL
    val d = ((head - piece.start) % total + total) % total
    for (c in floatArrayOf(d, d - total)) {
      val lo = max(0f, c - swell / 2)
      val hi = min(piece.length, c + swell / 2)
      if (lo < hi) return lo..hi
    }
    return null
  }
}

private const val SWELL = 70f
private const val SLICES = 12
private val LINE = Stroke(KnotPaths.STROKE, cap = StrokeCap.Butt, join = StrokeJoin.Round)

/**
 * The Nivi mark: the endless knot as one solid line with true over and under crossings.
 * [tie] runs from 0 (untied) to 1 (the still mark). [light] below 0 means no light; 0 to 1 is where
 * the light is along the line. Both are read only while drawing, so animating them never rebuilds the screen.
 */
@Composable
fun NiviMark(size: Dp, color: Color, modifier: Modifier = Modifier, tie: () -> Float = { 1f }, light: () -> Float = { -1f }) {
  val paths = remember { KnotPaths.PIECES.map { PathParser().parsePathString(it.path).toPath() } }
  val part = remember { Path() }
  val measure = remember { PathMeasure() }
  Canvas(modifier.size(size).semantics { contentDescription = "Nivi" }) {
    val t = tie()
    val head = light()
    val k = this.size.minDimension / KnotPaths.GRID
    fun DrawScope.segment(i: Int, from: Float, to: Float, stroke: Stroke, c: Color) {
      part.reset()
      measure.setPath(paths[i], false)
      measure.getSegment(from, to, part, true)
      drawPath(part, c, style = stroke)
    }
    withTransform({
      rotate(KnotMotion.turn(t), center)
      scale(KnotMotion.grow(t) * k, KnotMotion.grow(t) * k, center)
      translate(center.x - KnotPaths.GRID / 2, center.y - KnotPaths.GRID / 2)
    }) {
      KnotPaths.PIECES.forEachIndexed { i, p ->
        if (t >= 1f) drawPath(paths[i], color, style = LINE) else KnotMotion.shown(p, t).takeIf { it > 0f }?.let { segment(i, 0f, it, LINE, color) }
      }
      if (head < 0f) return@withTransform
      // The light is a swell drawn in thin slices, widest in the middle, after every piece, so its glow
      // sits on top. Pieces stop at under crossings, so the light dips under there by itself.
      val at = head * KnotPaths.TOTAL
      for (j in 0 until SLICES) {
        val o = -SWELL / 2 + (j + 0.5f) * SWELL / SLICES
        val bell = cos(PI * o / SWELL).pow(2).toFloat()
        KnotPaths.PIECES.forEachIndexed { i, p ->
          KnotMotion.lightSpan(p, at + o, SWELL / SLICES + 0.5f)?.let { r ->
            segment(i, r.start, r.endInclusive, Stroke(KnotPaths.STROKE + 26f * bell), color.copy(alpha = 0.24f * color.alpha))
            segment(i, r.start, r.endInclusive, Stroke(KnotPaths.STROKE + 9f * bell), color)
          }
        }
      }
    }
  }
}
