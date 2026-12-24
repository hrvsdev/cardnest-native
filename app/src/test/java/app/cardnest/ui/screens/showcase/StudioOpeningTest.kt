package app.cardnest.ui.screens.showcase

import androidx.compose.ui.graphics.Color
import app.cardnest.ui.components.card.CardPresets
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioOpeningTest {
  private val rest = HandoverPose(540f, 900f, 970f)
  private val stripCenterY = 2030f
  private val slots = listOf(HandoverPose(287f, 987f, 465f), HandoverPose(793f, 987f, 465f), HandoverPose(287f, 1985f, 465f), HandoverPose(793f, 1985f, 465f))

  private fun assertSame(message: String, a: HandoverPose, b: HandoverPose, tolerance: Float = 0.5f) {
    assertTrue("$message: $a vs $b", abs(a.centerX - b.centerX) < tolerance && abs(a.centerY - b.centerY) < tolerance && abs(a.width - b.width) < tolerance)
  }

  @Test
  fun everyMotionStartsAtTheHeroAndEndsInTheSlot() {
    for (slot in slots) {
      assertSame("seat start", rest, OpeningMath.seatHero(rest, OpeningMath.seatTray(540f, stripCenterY, slot, 0f), 0f))
      assertSame("seat end", slot, OpeningMath.seatHero(rest, OpeningMath.seatTray(540f, stripCenterY, slot, 1f), 1f))
    }
  }

  @Test
  fun heroOnlyShrinksAndNeverTurnsBackSideways() {
    for (slot in slots) {
      var last = rest
      for (step in 1..1000) {
        val pose = OpeningMath.seatHero(rest, OpeningMath.seatTray(540f, stripCenterY, slot, step / 1000f), step / 1000f)
        assertTrue("side", (pose.centerX - last.centerX) * (slot.centerX - rest.centerX) >= -0.01f)
        assertTrue("width", pose.width <= last.width + 0.001f)
        last = pose
      }
    }
  }

  @Test
  fun noCardPassesOverAnotherWhileTheGridDeals() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val geometry = ExpandedGridGeometry.compute(stageWidthDp = 393f, expandedUpperHeightDp = 500f)
    val span = spans[1]
    for (selected in span.startIdx..span.endIdx) {
      val compact = StackedDeckMath.computeCardPoses(presets, spans, selected.toFloat())
      for (step in 1..100) {
        val poses = (span.startIdx..span.endIdx).map { i ->
          StackedDeckMath.computeGalleryPoseForCard(i, compact[i], span, geometry, 1f, step / 100f, selected, 1, timing = OpeningMath.deal(OpenMotion.SEAT))
        }
        for (a in poses.indices) for (b in 0 until a) {
          if (a == selected - span.startIdx || b == selected - span.startIdx) continue
          if (abs(poses[a].xDp) > 270f || abs(poses[b].xDp) > 270f) continue
          val overlapX = geometry.cardWidthDp * (poses[a].scale + poses[b].scale) * 0.5f - abs(poses[a].xDp - poses[b].xDp)
          val overlapY = geometry.cardHeightDp * (poses[a].scale + poses[b].scale) * 0.5f - abs(poses[a].yFromBottomDp - poses[b].yFromBottomDp)
          assertTrue("$a over $b at $step for ${selected - span.startIdx}: $overlapX x $overlapY", minOf(overlapX, overlapY) < 4f)
        }
      }
    }
  }

  @Test
  fun aCardLikeTheDockKeepsMoreOfItsTrace() {
    val dark = Color(0xFF1D2026)
    fun share(id: String, dock: Color) = OpeningMath.traceShare(CardPresets.fromPreset(CardPresets.deckOrder.first { it.id == id }), dock)
    assertTrue(share("obsidian", dark) > share("porcelain_pearl", dark))
    assertTrue(share("porcelain_pearl", Color(0xFFF1F0ED)) > share("porcelain_pearl", dark))
  }

  @Test
  fun thumbnailFadesToATraceEarlyAndIsWholeAtTheLanding() {
    for (step in 200 until 920) {
      assertTrue("at $step", OpeningMath.thumbnailFade(OpenMotion.SEAT, step / 1000f) == 1f)
    }
    val landing = OpeningMath.SEAT_AT
    assertTrue(OpeningMath.thumbnailFade(OpenMotion.SEAT, landing) == 0f && OpeningMath.thumbnailShadow(landing) == 1f && OpeningMath.heroDockShadow(OpenMotion.SEAT, landing) == 0f)
  }
}
