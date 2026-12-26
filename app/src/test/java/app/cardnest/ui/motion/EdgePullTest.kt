package app.cardnest.ui.motion

import app.cardnest.ui.screens.showcase.GridDrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

class EdgePullTest {
  // Shaped like the preset rail: a short drag moves the row a long way.
  private fun rail(onEdge: () -> Unit = {}) = EdgePull(last = 30f, fingerPx = 50f, contentPx = 330f, reachPx = 170f, tickPx = 18f, onEdge = onEdge)

  @Test
  fun followsExactlyInsideTheRow() {
    for (raw in listOf(0f, 0.3f, 14.5f, 30f)) assertEquals(raw, rail().shown(raw), 0f)
  }

  @Test
  fun givesLessThanTheFingerAndNeverMoreThanItsReach() {
    val pull = rail()
    var previous = 30f
    for (step in 1..400) {
      val raw = 30f + step * 0.1f
      val shown = pull.shown(raw)
      assertTrue(shown > previous)
      assertTrue((shown - 30f) * 330f < (raw - 30f) * 50f * 0.51f)
      assertTrue((shown - 30f) * 330f < 170f)
      assertEquals(shown - 30f, -pull.shown(30f - raw), 1e-4f)
      previous = shown
    }
  }

  @Test
  fun catchingAPulledRowDoesNotMoveIt() {
    val pull = rail()
    for (raw in listOf(-6f, -0.4f, 12f, 31f, 38f)) assertEquals(pull.shown(raw), pull.shown(pull.raw(pull.shown(raw))), 1e-3f)
  }

  @Test
  fun ticksOncePerVisitToAnEnd() {
    var ticks = 0
    val pull = rail { ticks++ }
    pull.raw(27f)
    listOf(28f, 29.4f).forEach { pull.drag(it) }
    assertEquals(0, ticks)
    assertTrue(pull.isNewEnd(30))
    assertFalse(pull.isNewEnd(29))
    listOf(29.6f, 30.5f, 34f, 29.8f, 32f).forEach { pull.drag(it) }
    assertEquals(1, ticks)
    assertFalse(pull.isNewEnd(30))
    listOf(29f, 30f).forEach { pull.drag(it) }
    assertEquals(2, ticks)
  }

  @Test
  fun aDragThatBeginsAtTheEndTicksOnlyWhenPulled() {
    var ticks = 0
    val pull = rail { ticks++ }
    pull.raw(30f)
    listOf(29.9f, 30.1f).forEach { pull.drag(it) }
    assertEquals(0, ticks)
    pull.drag(30.6f)
    assertEquals(1, ticks)
  }

  @Test
  fun aFlickIntoTheEndStaysWithinReach() {
    val pull = rail()
    val stiffness = 175f
    val w = sqrt(stiffness)
    for (from in listOf(20f, 27f, 29.8f)) {
      val v = pull.release(45f, from, 30f, stiffness)
      val start = from - 30f
      val furthest = (0..2000).maxOf { val t = it / 1000f; (start + (v + w * start) * t) * exp(-w * t) }
      assertTrue(furthest * 330f < 170f)
    }
    assertEquals(0f, pull.release(12f, 30.2f, 30f, stiffness), 0f)
    assertEquals(-12f, pull.release(-12f, 30.2f, 28f, stiffness), 0f)
    assertEquals(45f, pull.release(45f, 10f, 14f, stiffness), 0f)
    assertTrue(abs(pull.release(-45f, 0.2f, 0f, stiffness)) < 45f)
  }

  @Test
  fun aTremblingFingerKnocksOnce() {
    var ticks = 0
    val pull = rail { ticks++ }
    pull.raw(3f)
    repeat(20) { pull.drag(if (it % 2 == 0) 0.49f else 0.51f) }
    assertEquals(1, ticks)
  }

  @Test
  fun theOtherEndIsNewWhereverTheDragBegan() {
    val pull = rail()
    pull.raw(0f)
    pull.drag(0.4f)
    assertTrue(pull.isNewEnd(30))
    assertFalse(pull.isNewEnd(0))
  }

  @Test
  fun theGridNeedsTheSameShareOfADragBothWays() {
    val drag = GridDrag()
    drag.start(0f, isHeadingOpen = false)
    assertFalse(drag.moveBy(0.34f))
    assertTrue(drag.moveBy(0.02f))
    assertTrue(drag.wouldOpen)
    assertFalse(drag.moveBy(-0.02f))
    assertTrue(drag.moveBy(-0.04f))
    drag.start(1f, isHeadingOpen = true)
    assertFalse(drag.moveBy(-0.34f))
    assertTrue(drag.moveBy(-0.02f))
    assertFalse(drag.wouldOpen)
    assertFalse(drag.moveBy(0.02f))
  }

  @Test
  fun aGridCaughtOnItsWayKeepsGoingThereUntilPulledBack() {
    val drag = GridDrag()
    drag.start(0.4f, isHeadingOpen = true)
    assertFalse(drag.moveBy(-0.05f))
    assertTrue(drag.wouldOpen)
    assertTrue(drag.moveBy(-0.08f))
    drag.start(0.04f, isHeadingOpen = true)
    assertTrue(drag.moveBy(-0.1f))
    drag.start(0.6f, isHeadingOpen = false)
    assertFalse(drag.moveBy(0.05f))
    assertFalse(drag.wouldOpen)
  }

  @Test
  fun aRowOfOneTicksOnceHoweverFarItIsPulled() {
    for (side in listOf(1f, -1f)) {
      var ticks = 0
      val pull = EdgePull(last = 0f, fingerPx = 140f, contentPx = 58f, reachPx = 56f, tickPx = 6f) { ticks++ }
      pull.raw(0f)
      for (step in 1..60) pull.drag(side * step * 0.05f)
      assertEquals(1, ticks)
    }
  }
}
