package app.cardnest.ui.components.card

import org.junit.Assert.assertEquals
import org.junit.Test

class CardFlipTest {
  @Test
  fun `a short slow drag goes back and a long one turns the card`() {
    assertEquals(0, CardFlip.restAfterDrag(0f, 0, 20f, 0f))
    assertEquals(1, CardFlip.restAfterDrag(0f, 0, 60f, 0f))
    assertEquals(-1, CardFlip.restAfterDrag(0f, 0, -60f, 0f))
  }

  @Test
  fun `a flick turns the card however short, but not a jab`() {
    assertEquals(1, CardFlip.restAfterDrag(0f, 0, 12f, 500f))
    assertEquals(0, CardFlip.restAfterDrag(0f, 0, 3f, 500f))
  }

  @Test
  fun `throwing the card back undoes a long drag`() {
    assertEquals(0, CardFlip.restAfterDrag(0f, 0, 80f, -500f))
  }

  @Test
  fun `catching a turning card and letting go keeps the face it was going to`() {
    assertEquals(1, CardFlip.restAfterDrag(80f, 1, 0f, 0f))
    assertEquals(1, CardFlip.restAfterDrag(80f, 1, 43f, 0f))
  }

  @Test
  fun `a caught card can be turned back or sent on`() {
    assertEquals(0, CardFlip.restAfterDrag(80f, 1, -43f, 0f))
    assertEquals(1, CardFlip.restAfterDrag(80f, 1, 12f, 500f))
    assertEquals(2, CardFlip.restAfterDrag(184f, 1, 43f, 0f))
  }

  @Test
  fun `dragging a caught card slightly past flat does not turn it again`() {
    assertEquals(1, CardFlip.restAfterDrag(100f, 1, 85f, 0f))
    assertEquals(0, CardFlip.restAfterDrag(80f, 1, -85f, 0f))
    assertEquals(1, CardFlip.restAfterDrag(100f, 1, 85f, 500f))
    assertEquals(2, CardFlip.restAfterDrag(100f, 1, 130f, 0f))
  }

  @Test
  fun `asking for a face turns forward from rest and takes the short way midway`() {
    assertEquals(0, CardFlip.restForFace(0f, 0, wantsBack = false))
    assertEquals(1, CardFlip.restForFace(-2f, 0, wantsBack = true))
    assertEquals(2, CardFlip.restForFace(178f, 1, wantsBack = false))
    assertEquals(0, CardFlip.restForFace(80f, 1, wantsBack = false))
    assertEquals(-1, CardFlip.restForFace(-100f, 0, wantsBack = true))
  }
}
