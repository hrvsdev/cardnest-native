package app.cardnest.ui.screens.wallet

import androidx.compose.animation.core.FloatSpringSpec
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletFlingTest {
  // The path the phone will really draw, one value a millisecond, as distance covered towards the goal.
  private fun path(distance: Float, velocity: Float): List<Float> {
    val spring = WalletFling.spring(distance, velocity)
    val spec = FloatSpringSpec(spring.damping, spring.stiffness, 0.0005f)
    return (0..1500).map { spec.getValueFromNanos(it * 1_000_000L, 0f, distance, spring.velocity) * (if (distance < 0f) -1f else 1f) }
  }

  @Test
  fun `a small swipe always opens exactly the next card`() {
    for (moved in listOf(0.15f, 0.4f, 0.7f, 0.99f, 1.1f)) for (velocity in listOf(4f, 7f, 10f, 14f)) {
      assertEquals("$moved at $velocity", 6, WalletFling.landing(5, 5f, 5f + moved, velocity, 9))
      assertEquals("-$moved at $velocity", 4, WalletFling.landing(5, 5f, 5f - moved, -velocity, 9))
    }
  }

  @Test
  fun `a slow drag goes to the nearest card and harder flicks go further`() {
    assertEquals(5, WalletFling.landing(5, 5f, 5.4f, 1f, 9))
    assertEquals(8, WalletFling.landing(5, 5f, 7.6f, 1f, 9))
    assertEquals(5, WalletFling.landing(5, 5f, 5.6f, -6f, 9))
    assertEquals(9, WalletFling.landing(8, 8f, 8.8f, 40f, 9))
    val reached = listOf(14f, 17f, 25f, 43f).map { WalletFling.landing(5, 5f, 5.6f, it, 29) - 5 }
    assertEquals(listOf(1, 2, 6, 11), reached)
  }

  @Test
  fun `one card settles without a visible bounce`() {
    for (distance in listOf(0.1f, 0.4f, 0.9f, -0.4f)) for (speed in listOf(0f, 5f, 14f, 30f)) {
      val velocity = if (distance < 0f) -speed else speed
      assertTrue("$distance at $speed", path(distance, velocity).max() - abs(distance) <= 0.051f)
    }
  }

  @Test
  fun `a long flick rolls in with one small swing and hardly speeds up`() {
    for (distance in listOf(2.4f, 4.4f, 8.4f, -4.4f)) for (speed in listOf(15f, 22f, 29f, 43f)) {
      val path = path(distance, if (distance < 0f) -speed else speed)
      assertTrue("$distance at $speed", path.max() - abs(distance) <= 0.175f)
      val fastest = path.zipWithNext().maxOf { (a, b) -> b - a } * 1000f
      assertTrue("$distance at $speed ran $fastest", fastest <= maxOf(speed, 10f * abs(distance) * 0.5f) * 1.1f)
    }
  }

  @Test
  fun `letting go while pulled past an end comes straight back`() {
    // Pulled past the last card and still moving outward.
    val path = path(-0.4f, 25f)
    assertTrue(path.min() >= -0.001f && path.max() <= 0.41f)
  }

  @Test
  fun `a second swipe before the first has settled counts too`() {
    // Heading for 6, caught at 5.65 and swiped on.
    assertEquals(7, WalletFling.landing(6, 5.65f, 5.9f, 6f, 9))
    assertEquals(3, WalletFling.landing(4, 4.35f, 4.1f, -6f, 9))
    // Caught a little past its card and swiped back.
    assertEquals(4, WalletFling.landing(5, 5.08f, 5.03f, -8f, 9))
    // Caught and flicked back to where it came from.
    assertEquals(5, WalletFling.landing(6, 5.65f, 5.4f, -6f, 9))
  }

  @Test
  fun `flicked results rest on a whole strip within what can be scrolled`() {
    assertEquals(3f, WalletFling.rollLanding(position = 1.2f, velocity = 8f, last = 9f), 0f)
    assertEquals(9f, WalletFling.rollLanding(position = 6f, velocity = 60f, last = 9f), 0f)
    assertEquals(0f, WalletFling.rollLanding(position = 2f, velocity = -60f, last = 9f), 0f)
    // The end can come closer while they roll.
    assertEquals(2f, WalletFling.rollLanding(position = 2f, velocity = 0f, last = 2f), 0f)
  }
}
