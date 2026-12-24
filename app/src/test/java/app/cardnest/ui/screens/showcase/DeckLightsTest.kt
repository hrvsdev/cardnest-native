package app.cardnest.ui.screens.showcase

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckLightsTest {
  private val frame = 1f / 120f

  private fun DeckLights.advance(seconds: Float) {
    repeat((seconds / frame).toInt()) { step(frame) }
  }

  @Test
  fun aDeckOpensWithTheFingerAndNotOnlyAtTheBorder() {
    val lights = DeckLights(8)
    val seen = mutableListOf<Float>()
    for (i in 0..60) {
      lights.moveTo(Offset(i / 60f, 0f))
      lights.step(frame)
      seen += lights.level(1)
    }
    assertTrue("opens already before the border", seen[33] > 0.1f)
    assertTrue("keeps up with the finger", seen.last() > 0.9f)
    for (i in 1 until seen.size) assertTrue("jumps at $i", seen[i] - seen[i - 1] in -0.01f..0.08f)
  }

  @Test
  fun aFingerRestingBetweenDecksOpensOnlyOne() {
    val lights = DeckLights(8)
    lights.moveTo(Offset(0.5f, 1.5f))
    lights.advance(1.5f)
    for (deck in 0..7) for (layer in 0 until DeckLights.LAYERS) {
      assertEquals(if (deck == lights.pointed) 1f else 0f, lights.level(deck, layer), 0f)
    }
  }

  @Test
  fun theRailOpensEachDeckItPasses() {
    val lights = DeckLights(8)
    lights.pointAt(0)
    lights.advance(0.5f)
    for (i in 0..70) {
      lights.slideTo(i / 10f)
      lights.advance(0.05f)
      if (i % 10 == 0) assertTrue("deck ${i / 10}", lights.level(i / 10) > 0.8f)
    }
    lights.advance(1.5f)
    for (deck in 0..7) assertEquals(if (deck == 7) 1f else 0f, lights.level(deck), 0f)
  }

  @Test
  fun backCardsFollowTheFrontOne() {
    val lights = DeckLights(8)
    lights.pointAt(3)
    lights.advance(0.035f)
    assertTrue(lights.level(3, 0) > lights.level(3, 1))
    assertTrue(lights.level(3, 1) > lights.level(3, 2))
  }

  @Test
  fun lateFramesNeverSwingWildly() {
    val lights = DeckLights(8)
    lights.pointAt(5)
    repeat(30) {
      lights.step(0.05f)
      for (layer in 0 until DeckLights.LAYERS) assertTrue(lights.level(5, layer) in 0f..1.12f)
    }
    assertEquals(1f, lights.level(5), 0.002f)
  }

  @Test
  fun aFingerOnTheBorderKeepsItsDeck() {
    val border = Offset(0.5f, 1.52f)
    val first = StackedDeckMath.familyAtPoint(border, 8)
    for (wobble in listOf(-0.06f, 0.05f, -0.04f, 0.06f)) {
      assertEquals(first, StackedDeckMath.familyAtPoint(border + Offset(wobble, wobble), 8, current = first))
    }
    assertEquals(6, StackedDeckMath.familyAtPoint(Offset(0f, 3f), 8, current = 1))
  }
}
