package app.cardnest.ui.screens.wallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketGripTest {
  private val grip = PocketGrip(DEPTH)
  private val heights = mutableListOf<Float>()

  @Test
  fun `one flick is not enough and the card falls back in`() {
    for ((distance, seconds) in listOf(95f to 0.085f, 135f to 0.085f, 170f to 0.095f)) {
      val grip = PocketGrip(DEPTH)
      grip.swipe(distance, seconds)
      assertTrue(grip.height > 0f)
      grip.rest(0.9f)
      assertFalse(grip.isLoose)
      assertEquals(0f, grip.height, 0f)
      assertFalse(grip.isBusy)
    }
  }

  @Test
  fun `an unhurried pull takes the card out in one go`() {
    for (seconds in listOf(0.35f, 0.6f, 1.2f)) assertTrue(PocketGrip(DEPTH).apply { swipe(220f, seconds) }.isLoose)
  }

  @Test
  fun `the card never jumps while it is held`() {
    grip.swipe(150f, 0.9f)
    val steps = heights.zipWithNext { a, b -> b - a }
    assertTrue("largest step ${steps.max()}", steps.max() < 2f)
    assertTrue(steps.min() >= 0f)
  }

  @Test
  fun `let go almost out it still falls back in`() {
    grip.grab()
    while (grip.progress < 0.9f) {
      grip.pull(1f)
      grip.step(FRAME)
    }
    repeat(20) { grip.step(FRAME) }
    grip.letGo()
    grip.rest(1f)
    assertFalse(grip.isLoose)
    assertEquals(0f, grip.height, 0f)
  }

  @Test
  fun `a small nudge slides back in`() {
    grip.swipe(20f, 0.2f)
    grip.rest(0.6f)
    assertEquals(0f, grip.height, 0f)
    assertFalse(grip.isBusy)
  }

  @Test
  fun `the card can be pushed back in`() {
    grip.grab()
    repeat(60) {
      grip.pull(1f)
      grip.step(FRAME)
    }
    val from = grip.height
    repeat(60) {
      grip.pull(-0.4f)
      grip.step(FRAME)
    }
    assertTrue(grip.height in 1f..from - 1f)
  }

  @Test
  fun `it can be caught while it falls`() {
    grip.swipe(110f, 0.5f)
    val from = grip.height
    grip.rest(0.15f)
    assertTrue(grip.height in 1f..from - 1f)
    grip.grab()
    val caught = grip.height
    repeat(10) { grip.step(FRAME) }
    assertEquals(caught, grip.height, 0f)
  }

  private fun PocketGrip.swipe(distance: Float, seconds: Float) {
    val frames = (seconds / FRAME).toInt()
    grab()
    repeat(frames) {
      pull(distance / frames)
      step(FRAME)
      heights += height
    }
    letGo()
  }

  private fun PocketGrip.rest(seconds: Float) = repeat((seconds / FRAME).toInt()) { step(FRAME) }

  private companion object {
    const val DEPTH = 82f
    const val FRAME = 1f / 120f
  }
}
