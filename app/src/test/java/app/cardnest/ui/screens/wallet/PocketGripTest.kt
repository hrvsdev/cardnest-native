package app.cardnest.ui.screens.wallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketGripTest {
  private val grip = PocketGrip(DEPTH)
  private val heights = mutableListOf<Float>()

  @Test
  fun `one flick leaves the card partway out and a few take it out`() {
    for ((distance, seconds) in listOf(95f to 0.085f, 135f to 0.085f, 170f to 0.095f)) {
      val grip = PocketGrip(DEPTH)
      grip.swipe(distance, seconds)
      grip.rest(0.6f)
      assertFalse(grip.isLoose)
      assertTrue("$distance dp stopped at ${grip.height}", grip.height in PocketGrip.SEAT..0.8f * DEPTH)
      assertFalse(grip.isBusy)
      repeat(2) {
        grip.swipe(distance, seconds)
        grip.rest(0.6f)
      }
      assertTrue("$distance dp stopped at ${grip.height}", grip.isLoose)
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
  fun `let go almost out it waits in the pocket`() {
    grip.grab()
    while (grip.progress < 0.9f) {
      grip.pull(1f)
      grip.step(FRAME)
    }
    repeat(20) { grip.step(FRAME) }
    grip.letGo()
    grip.rest(1f)
    assertFalse(grip.isLoose)
    assertTrue(grip.progress >= 0.9f)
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
    grip.swipe(70f, 0.5f)
    grip.rest(0.4f)
    assertTrue(grip.height > PocketGrip.SEAT)
    grip.swipe(-90f, 0.5f)
    grip.rest(0.4f)
    assertEquals(0f, grip.height, 0f)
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
