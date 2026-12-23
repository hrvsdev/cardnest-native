package app.cardnest.ui.screens.showcase

import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.PresetCollection
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetStripAndRailTest {
  @Test
  fun familySpansCoverEntireDeckOrderContiguously() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    assertEquals(PresetCollection.entries.size, spans.size)
    assertEquals(0, spans.first().startIdx)
    assertEquals(presets.lastIndex, spans.last().endIdx)
    assertEquals(presets.size, spans.sumOf { it.count })
    for (i in 1 until spans.size) {
      assertEquals(spans[i - 1].endIdx + 1, spans[i].startIdx)
    }
  }

  @Test
  fun restingOnBoundaryShowsMultipleTightlyFoldedFannedDecks() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val obsidianIdx = presets.indexOfFirst { it.id == "obsidian" }
    val neutralsSpan = spans.first { it.collection == PresetCollection.NEUTRALS }
    val bluesSpan = spans.first { it.collection == PresetCollection.BLUES }

    assertEquals(0f, StackedDeckMath.familyOpenness(neutralsSpan, obsidianIdx.toFloat()), 0.001f)
    assertEquals(0f, StackedDeckMath.familyOpenness(bluesSpan, obsidianIdx.toFloat()), 0.001f)

    val poses = StackedDeckMath.computeCardPoses(presets, spans, obsidianIdx.toFloat())
    assertEquals(0f, poses[obsidianIdx].xDp, 0.001f)
    assertTrue("Expected Neutrals front card visible", poses[neutralsSpan.startIdx].visible)
    assertTrue("Expected Neutrals rear cards fanned with non-zero rotation", abs(poses[neutralsSpan.startIdx + 1].rotationDeg) > 4f)
    assertTrue("Expected Blues deck peeking cleanly on 411dp screen", poses[bluesSpan.startIdx].visible)
    assertTrue("Expected Blues deck center within 205dp of focus", poses[bluesSpan.startIdx].xDp <= 205f)
  }

  @Test
  fun railFlickDeadzoneSuppressesGentleNudgesAndAllowsFastFlings() {
    assertEquals(0f, StackedDeckMath.projectRailFlickDeltaPresets(250f, 1f, heldStill = false), 0.001f)
    assertEquals(0f, StackedDeckMath.projectRailFlickDeltaPresets(-320f, 1f, heldStill = false), 0.001f)
    assertEquals(0f, StackedDeckMath.projectRailFlickDeltaPresets(-1800f, 1f, heldStill = true), 0.001f)

    val fastForward = StackedDeckMath.projectRailFlickDeltaPresets(-1500f, 1f, heldStill = false)
    assertTrue("Expected fast fling to advance multiple presets, got $fastForward", fastForward in 5f..9f)

    val capped = StackedDeckMath.projectRailFlickDeltaPresets(-5000f, 1f, heldStill = false)
    assertEquals(StackedDeckMath.RAIL_FLICK_MAX_PRESETS, capped, 0.001f)
  }

  @Test
  fun smoothedLabelTrackLocksActiveFamilyDeadCenterAndRailMapsEveryPreset() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val railPos = StackedDeckMath.computeRailPositionsDp(presets)
    assertEquals(presets.size, railPos.size)

    for (i in presets.indices) {
      val dp = StackedDeckMath.railDpForContinuousIndex(railPos, i.toFloat())
      assertEquals(i.toFloat(), StackedDeckMath.continuousIndexForRailDp(railPos, dp), 0.001f)
    }

    for (f in spans.indices) {
      val labelXs = StackedDeckMath.computeFamilyLabelX(spans, f.toFloat())
      assertEquals("Expected ${spans[f].collection} label dead-centered under needle", 0f, labelXs[f], 0.001f)
    }
  }

  @Test
  fun deckDealingIsContinuousAndCalmAcrossNineCardBoundaries() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)

    for (spanIdx in 1 until spans.size) {
      val boundary = spans[spanIdx].startIdx.toFloat()
      val before = StackedDeckMath.computeCardPoses(presets, spans, boundary - 0.001f)
      val after = StackedDeckMath.computeCardPoses(presets, spans, boundary + 0.001f)
      for (i in presets.indices) {
        val jumpX = abs(after[i].xDp - before[i].xDp)
        val jumpRot = abs(after[i].rotationDeg - before[i].rotationDeg)
        assertTrue("Unexpected X discontinuity ($jumpX dp) for card $i at boundary $boundary", jumpX < 3f)
        assertTrue("Unexpected rotation discontinuity ($jumpRot deg) for card $i at boundary $boundary", jumpRot < 0.5f)
      }
    }

    // Verify 9-card Light family deals calmly (outer off-screen gaps stay capped instead of launching Metals 850dp away).
    val lightEnd = spans[0].endIdx
    val posesAtLightEntry = StackedDeckMath.computeCardPoses(presets, spans, 0f)
    val metalsStart = spans[1].startIdx
    assertTrue("Expected Metals deck distance capped calmly on Light entry, got ${posesAtLightEntry[metalsStart].xDp}", posesAtLightEntry[metalsStart].xDp < 450f)
    assertTrue("Expected Light cards beyond slot 2 to stay off-screen without overlapping slot 2", posesAtLightEntry[3].xDp > 250f)
    assertEquals(lightEnd, spans[0].endIdx)
  }

  @Test
  fun travelSuppressionKeepsPassingThumbnailsFlatUntilStop() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val obsidianIdx = presets.indexOfFirst { it.id == "obsidian" }

    val resting = StackedDeckMath.computeCardPoses(presets, spans, obsidianIdx.toFloat(), travelSuppression = 0f)[obsidianIdx]
    val flying = StackedDeckMath.computeCardPoses(presets, spans, obsidianIdx.toFloat(), travelSuppression = 1f)[obsidianIdx]

    assertEquals(1f, resting.focusProx, 0.001f)
    assertEquals(0f, flying.focusProx, 0.001f)
    assertEquals(1f, flying.scale, 0.001f)
  }

  @Test
  fun hitTestingRejectsEmptySpaceAndInvisibleFamilyLabels() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)

    // At the start of the library (index 0), the left half of the deck is empty space.
    val posesAtStart = StackedDeckMath.computeCardPoses(presets, spans, 0f)
    assertNull("Expected empty left half to miss all cards", hitTestStackedTarget(posesAtStart, spans, tapXDp = -110f, tapYDp = 0f))
    assertNull("Expected vertical miss outside card bounds", hitTestStackedTarget(posesAtStart, spans, tapXDp = 0f, tapYDp = 46f))
    val centerHit = hitTestStackedTarget(posesAtStart, spans, tapXDp = 0f, tapYDp = 0f)
    assertNotNull(centerHit)
    assertEquals(0, centerHit?.presetIdx)

    // Invisible family label at +212dp must not be tappable from +170dp.
    val labelXs = StackedDeckMath.computeFamilyLabelX(spans, 0f)
    assertNull("Expected invisible label at +212dp to be ignored", hitTestVisibleFamilyLabel(labelXs, tapOffsetDp = 170f))
    assertEquals(1, hitTestVisibleFamilyLabel(labelXs, tapOffsetDp = 104f))
  }
}
