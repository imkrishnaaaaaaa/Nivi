package com.nivi.app

import com.nivi.app.ui.shell.KnotMotion
import com.nivi.app.ui.shell.KnotPaths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KnotTest {
  private val pieces = KnotPaths.PIECES

  @Test fun nineWholePieces() = assertEquals(9, pieces.size)

  // Each of the 9 under crossings leaves a gap of 10.5 on both sides.
  @Test fun piecesPlusGapsMakeTheLoop() =
    assertEquals(KnotPaths.TOTAL, pieces.sumOf { it.length.toDouble() }.toFloat() + 9 * 21f, 0.5f)

  @Test fun drawingStartsAtTheOrigin() = assertEquals(0f, pieces.first().start, 0.01f)

  @Test fun untiedShowsNothing() = pieces.forEach { assertEquals(0f, KnotMotion.shown(it, 0f), 0.001f) }

  @Test fun tiedShowsEverything() = pieces.forEach { assertEquals(it.length, KnotMotion.shown(it, 1f), 0.001f) }

  @Test fun halfwayShowsFirstNotLast() {
    assertEquals(pieces.first().length, KnotMotion.shown(pieces.first(), 0.5f), 0.001f)
    assertEquals(0f, KnotMotion.shown(pieces.last(), 0.5f), 0.001f)
  }

  @Test fun turnsIntoPlace() {
    assertEquals(-28f, KnotMotion.turn(0f), 0.001f)
    assertEquals(0f, KnotMotion.turn(1f), 0.001f)
  }

  @Test fun growsToFullSize() {
    assertEquals(0.9f, KnotMotion.grow(0f), 0.001f)
    assertEquals(1f, KnotMotion.grow(1f), 0.001f)
  }

  @Test fun lightAtTheOriginWrapsOntoTheLastPiece() {
    val start = KnotMotion.lightSpan(pieces.first(), 0f, 40f)!!
    assertEquals(0f, start.start, 0.01f)
    assertEquals(20f, start.endInclusive, 0.01f)
    // A swell of 80 reaches 40 back: past the 21 wide gap before the origin, and 19 onto the end of the last piece.
    val end = KnotMotion.lightSpan(pieces.last(), 0f, 80f)!!
    assertEquals(pieces.last().length, end.endInclusive, 0.01f)
    assertEquals(pieces.last().length - 19f, end.start, 0.3f)
  }

  @Test fun lightInsideAGapLightsNothing() {
    val gapMiddle = pieces[0].start + pieces[0].length + 10.5f
    assertNull(KnotMotion.lightSpan(pieces[0], gapMiddle, 4f))
    assertNull(KnotMotion.lightSpan(pieces[1], gapMiddle, 4f))
  }
}
