package app.cardnest.ui.screens.wallet

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GatheredTopsTest {
  // Front card first, the last ones close behind each other.
  private val rest = floatArrayOf(1160f, 1010f, 860f, 710f, 560f, 410f, 380f, 355f, 340f)

  private fun at(edge: Float, gathered: Float, hold: Float = 1f) = gatheredTops(rest, edge, softness = 150f, hold = hold, gathered = gathered)

  @Test
  fun `cards lie still at first`() = assertArrayEquals(rest, at(1650f, gathered = 0f), 0.01f)

  @Test
  fun `cards below the new one from the start do not jump`() = assertArrayEquals(rest, at(1100f, gathered = 0f, hold = 0f), 0.01f)

  @Test
  fun `in the end the new card covers all of them, wherever it is`() = assertArrayEquals(FloatArray(rest.size) { 600f }, at(600f, gathered = 1f), 0.01f)

  @Test
  fun `older cards come down to it, and none shows below it or passes another`() {
    var before = rest
    for (step in 0..100) {
      val edge = 1650f - 10f * step
      val tops = at(edge, gathered = step / 100f)
      for (index in tops.indices) {
        assertTrue(tops[index] <= edge + 0.01f)
        if (index > 0) assertTrue(tops[index] <= tops[index - 1] + 0.01f)
      }
      if (step in 1..50) assertTrue(tops.last() >= before.last())
      before = tops
    }
  }
}
