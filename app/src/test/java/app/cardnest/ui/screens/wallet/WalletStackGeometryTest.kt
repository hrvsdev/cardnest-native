package app.cardnest.ui.screens.wallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CARD = 234f
private const val TOP = 100f
private const val DOCK = 800f

class WalletStackGeometryTest {
  private val counts = listOf(1, 2, 3, 7, 10, 30)

  private fun geometry(count: Int) = WalletStackGeometry(count, CARD, TOP, restLine = DOCK, screenBottom = DOCK, dp = 1f)

  private fun WalletStackGeometry.tops(position: Float): List<Float> {
    val scroll = scroll(position)
    val atTop = cardAtTopLine(scroll) { lift(it, position) }
    return (0 until count).map { cardTop(it, scroll, lift(it, position), atTop) }
  }

  @Test
  fun `cards stay in order below the header`() {
    for (count in counts) for (step in 0..(count - 1) * 10) {
      val tops = geometry(count).tops(step / 10f)
      assertTrue(tops.zipWithNext().all { (newer, older) -> older <= newer + 0.01f })
      assertTrue(tops.all { it >= TOP - 0.01f })
    }
  }

  @Test
  fun `the open card is whole and the cards around it show whole strips`() {
    for (count in counts) for (open in 0 until count) {
      val geometry = geometry(count)
      val tops = geometry.tops(open.toFloat())
      assertTrue(tops[open] >= geometry.topLine - 0.01f && tops[open] + CARD < DOCK)
      for (index in 0 until count) {
        val coveredFrom = if (index == 0) DOCK else minOf(tops[index - 1], DOCK)
        val shown = (coveredFrom - tops[index]).coerceAtLeast(0f)
        val isWhole = kotlin.math.abs(shown - geometry.strip) < 0.01f
        assertTrue("$index of $count, $open open, $shown", index == open || isWhole || shown < 12f || (index == 0 && shown > geometry.strip))
      }
    }
  }

  @Test
  fun `the open card always rests in the same place`() {
    val geometry = geometry(30)
    val place = geometry.openPlace
    for (open in 0 until 30) assertEquals(place, geometry.tops(open.toFloat())[open], 0.01f)
  }

  @Test
  fun `the whole stack flows the way the finger goes and nothing jumps`() {
    val geometry = geometry(30)
    var before = geometry.tops(0f)
    for (step in 1..2900) {
      val now = geometry.tops(step / 100f)
      val most = (geometry.opening * 1.26f + geometry.strip) / 100f + 0.01f
      for (index in now.indices) {
        val moved = now[index] - before[index]
        assertTrue("$index at $step", moved in -0.01f..most)
        if (before[index] > geometry.topLine) assertTrue(moved > 0.5f)
      }
      before = now
    }
  }

  @Test
  fun `opening a card moves the ones between as one block`() {
    val geometry = geometry(6)
    val before = geometry.tops(1f)
    val after = geometry.tops(4f)
    val moved = (1..3).map { after[it] - before[it] }
    for (distance in moved) assertEquals(geometry.opening + 3 * geometry.strip, distance, 0.01f)
  }

  @Test
  fun `past either end the stack keeps moving as one piece`() {
    val geometry = geometry(6)
    for (end in listOf(0f, 5f)) for (past in listOf(-0.1f, 0.1f)) {
      val moved = (0..5).map {
        geometry.freeTop(it, geometry.scroll(end + past), geometry.lift(it, end)) - geometry.freeTop(it, geometry.scroll(end), geometry.lift(it, end))
      }
      for (distance in moved) assertEquals(past * geometry.strip, distance, 0.01f)
    }
  }

  @Test
  fun `at every whole card all cards move at the same speed`() {
    val geometry = geometry(10)
    for (index in 0..9) for (at in 1..8) for (side in listOf(-1f, 1f)) {
      assertEquals(geometry.lift(index, at.toFloat()), geometry.lift(index, at + side * 0.01f), 0.001f)
    }
  }

  @Test
  fun `sharing the opening slows the fastest card down`() {
    val geometry = geometry(10)
    fun fastest(spread: Float) = (0..900).maxOf { step -> (0..9).maxOf { geometry.lift(it, (step + 1) / 100f, spread) - geometry.lift(it, step / 100f, spread) } }
    assertTrue(fastest(1.5f) < fastest(0f) * 0.45f)
  }
}
