package app.cardnest.ui.screens.wallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val BOTTOM = 460f
private const val EXIT = 560f
private const val SCREEN = 800f

class WalletSearchLayoutTest {
  private val geometry = WalletStackGeometry(count = 10, cardHeight = 234f, top = 100f, restLine = 700f, screenBottom = SCREEN, dp = 1f)

  private fun layout(vararg found: Int) = WalletSearchLayout(geometry, found.toList(), BOTTOM, EXIT)

  private fun WalletSearchLayout.visible(scroll: Float = 0f) = (0 until geometry.count).filter { isVisible(it, scroll) }

  @Test
  fun `found cards close up from the top with the newest lowest`() {
    val layout = layout(1, 4, 8)
    assertEquals(listOf(1, 4, 8), layout.visible())
    assertEquals(geometry.topLine, layout.top(8, 0f), 0.01f)
    assertEquals(geometry.topLine + geometry.strip, layout.top(4, 0f), 0.01f)
    assertEquals(geometry.topLine + 2 * geometry.strip, layout.top(1, 0f), 0.01f)
    assertEquals(0f, layout.last, 0f)
  }

  @Test
  fun `the rest hide exactly behind a newer found card or sink out of sight`() {
    val layout = layout(1, 4)
    assertEquals(EXIT, layout.top(0, 0f), 0f)
    for (index in 2..3) assertEquals(layout.top(1, 0f), layout.top(index, 0f), 0f)
    for (index in 5..9) assertEquals(layout.top(4, 0f), layout.top(index, 0f), 0f)
  }

  @Test
  fun `more than fit start at the newest and scroll to the oldest`() {
    val layout = layout(*IntArray(10) { it })
    assertTrue(layout.last > 0f)
    assertTrue(layout.top(0, 0f) + geometry.strip <= BOTTOM)
    assertTrue(layout.isVisible(0, 0f))
    assertFalse(layout.isVisible(9, 0f))
    assertEquals(geometry.topLine, layout.top(9, layout.last), 0.01f)
    for (step in 0..10) {
      val tops = (0..9).map { layout.top(it, layout.last * step / 10f) }
      assertTrue(tops.zipWithNext().all { (newer, older) -> older <= newer + 0.01f })
    }
  }

  @Test
  fun `nothing found leaves nothing in sight`() {
    assertTrue(layout().visible().isEmpty())
    assertEquals(0f, layout().last, 0f)
  }
}
