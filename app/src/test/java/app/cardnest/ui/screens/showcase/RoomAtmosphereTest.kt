package app.cardnest.ui.screens.showcase

import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomAtmosphereTest {
  private val omega = sqrt(240f)

  @Test
  fun `spring reaches its goal without overshooting`() {
    val now = floatArrayOf(0f)
    val velocity = floatArrayOf(0f)
    var last = 0f
    var frames = 0
    while (!springStep(now, velocity, floatArrayOf(1f), omega, 1f / 120f)) {
      assertTrue(now[0] in last..1f)
      last = now[0]
      frames++
      assertTrue("still moving after $frames frames", frames < 120)
    }
    assertEquals(1f, now[0], 0f)
    assertEquals(0f, velocity[0], 0f)
  }

  @Test
  fun `spring path does not depend on the frame rate`() {
    val smooth = floatArrayOf(0f)
    val smoothVelocity = floatArrayOf(0f)
    repeat(12) { springStep(smooth, smoothVelocity, floatArrayOf(1f), omega, 1f / 120f) }
    val rough = floatArrayOf(0f)
    val roughVelocity = floatArrayOf(0f)
    springStep(rough, roughVelocity, floatArrayOf(1f), omega, 0.1f)
    assertEquals(smooth[0], rough[0], 1e-4f)
    assertEquals(smoothVelocity[0], roughVelocity[0], 1e-3f)
  }

  @Test
  fun `spring keeps its speed when the goal moves`() {
    val now = floatArrayOf(0f)
    val velocity = floatArrayOf(0f)
    repeat(6) { springStep(now, velocity, floatArrayOf(1f), omega, 1f / 120f) }
    val before = now[0]
    val speed = velocity[0]
    assertFalse(springStep(now, velocity, floatArrayOf(-1f), omega, 0.0001f))
    assertEquals(before + speed * 0.0001f, now[0], 1e-4f)
  }

  @Test
  fun `the animation speed setting stretches time and off arrives at once`() {
    assertEquals(0.01f, motionSeconds(10_000_000L, durationScale = 1f), 1e-6f)
    assertEquals(0.005f, motionSeconds(10_000_000L, durationScale = 2f), 1e-6f)

    val now = floatArrayOf(0f)
    val goal = floatArrayOf(1f)
    assertTrue(springStep(now, floatArrayOf(0f), goal, omega = 15.5f, seconds = motionSeconds(0L, durationScale = 0f)))
    assertEquals(1f, now[0], 1e-4f)
  }
}
