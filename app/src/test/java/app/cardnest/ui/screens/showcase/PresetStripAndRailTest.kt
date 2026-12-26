package app.cardnest.ui.screens.showcase

import androidx.compose.ui.graphics.Color
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.PresetCollection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PresetStripAndRailTest {
  @Test
  fun familySpansCoverEntire64PresetDeckOrderWithEightPerFamily() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)

    assertEquals(PresetCollection.entries.size, spans.size)
    assertEquals(64, presets.size)
    assertEquals(0, spans.first().startIdx)
    assertEquals(presets.lastIndex, spans.last().endIdx)
    for (span in spans) {
      assertEquals("Expected 8 presets in ${span.collection} for 2x4 family pages", 8, span.count)
    }
  }

  @Test
  fun restingOnBoundaryShowsMultipleTightlyFoldedFannedDecks() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val metalsLast = spans[1].endIdx
    val poses = StackedDeckMath.computeCardPoses(presets, spans, metalsLast.toFloat())

    val neutralsFront = poses[spans[2].startIdx]
    val bluesFront = poses[spans[3].startIdx]
    assertTrue("Next family deck must be fully folded at rest", neutralsFront.foldAmount > 0.99f)
    assertTrue("Second family deck must be visible at rest", bluesFront.visible)
    assertTrue("Second family deck must sit within half-screen reach", bluesFront.xDp < 210f)
  }

  @Test
  fun holdToFoldGathersActiveFamilyIntoDeckAndTightensRailLabels() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val obsidianIdx = presets.indexOfFirst { it.id == "obsidian" }
    val metalsFam = StackedDeckMath.familyIndexForPreset(spans, obsidianIdx)

    val foldedPoses = StackedDeckMath.computeCardPoses(
      presets = presets,
      spans = spans,
      u = obsidianIdx.toFloat(),
      foldAllProgress = 1f,
      foldedFamilyAnchor = metalsFam.toFloat(),
    )

    // Every family must be folded into a compact deck when hold-to-fold is active.
    for (span in spans) {
      assertEquals("Family ${span.collection} must be fully folded", 1f, foldedPoses[span.startIdx].foldAmount, 0.01f)
    }
    assertEquals("Anchored family deck must sit at center", 0f, foldedPoses[obsidianIdx].xDp, 0.5f)
    assertEquals(StackedDeckMath.FOLDED_DECK_STEP_DP, foldedPoses[spans[metalsFam + 1].startIdx].xDp, 0.5f)

    // Tightened label pitch brings more family labels into view on the rail and matches the unified major-tick pitch.
    val normalLabels = StackedDeckMath.computeFamilyLabelX(spans, metalsFam.toFloat(), StackedDeckMath.LABEL_PITCH_DP)
    val foldedLabels = StackedDeckMath.computeFamilyLabelX(spans, metalsFam.toFloat(), StackedDeckMath.HOLD_FOLD_VISUAL_PITCH_DP)
    assertTrue("Hold-to-fold must bring adjacent labels closer", abs(foldedLabels[metalsFam + 2]) < abs(normalLabels[metalsFam + 2]))
    assertTrue("Two families ahead should sit cleanly within 160dp when folded", abs(foldedLabels[metalsFam + 2]) < 160f)

    // Direct scroll-derived rail label stays dead-centered for every preset inside a family.
    for (f in spans.indices) {
      assertEquals(f.toFloat(), StackedDeckMath.compactLabelPositionForScroll(spans, spans[f].startIdx.toFloat()), 0.001f)
      assertEquals(f.toFloat(), StackedDeckMath.compactLabelPositionForScroll(spans, spans[f].endIdx.toFloat()), 0.001f)
    }

    // Left-side families (e.g. Neutrals when on Petrol Frost in Greens) preserve their endIdx front card on Hold-to-Fold with zero re-order!
    val petrolIdx = presets.indexOfFirst { it.id == "petrol_frosted" }
    val greensFam = StackedDeckMath.familyIndexForPreset(spans, petrolIdx)
    val neutralsFam = 2
    val snapshotFronts = IntArray(spans.size) { f ->
      when {
        f < greensFam -> spans[f].endIdx
        f > greensFam -> spans[f].startIdx
        else -> petrolIdx
      }
    }
    assertEquals("Left-side Neutrals deck must keep its last card on front when folding", 0, StackedDeckMath.foldedStackDepth(spans[neutralsFam], snapshotFronts[neutralsFam], spans[neutralsFam].endIdx))
  }

  @Test
  fun morphClearsNeighborDecksRigidlyHorizontallyWithoutVerticalClimb() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val geometry = ExpandedGridGeometry.compute(stageWidthDp = 411f, expandedUpperHeightDp = 516f)
    val obsidianIdx = presets.indexOfFirst { it.id == "obsidian" }
    val metalsFam = StackedDeckMath.familyIndexForPreset(spans, obsidianIdx)
    val neutralsFrontIdx = spans[metalsFam + 1].startIdx
    val compactPoses = StackedDeckMath.computeCardPoses(presets, spans, obsidianIdx.toFloat())
    val compactY = StackedDeckMath.COMPACT_ANCHOR_Y_FROM_BOTTOM_DP - compactPoses[neutralsFrontIdx].yDp

    val midPose = StackedDeckMath.computeGalleryPoseForCard(
      presetIdx = neutralsFrontIdx,
      compactPose = compactPoses[neutralsFrontIdx],
      span = spans[metalsFam + 1],
      geometry = geometry,
      expandedPagePos = metalsFam.toFloat(),
      expandProgress = 0.25f,
      selectedIdx = obsidianIdx,
      selectedFamilyIdx = metalsFam,
    )
    assertEquals("Neighboring folded deck must NOT climb vertically while clearing offscreen", compactY, midPose.yFromBottomDp, 0.01f)
    assertTrue("Neighboring folded deck must slide horizontally outward", midPose.xDp > compactPoses[neutralsFrontIdx].xDp + 60f)

    // Active family morph stays 100% opaque (zero fade-from-nowhere) and unselected collapse keeps all 8 Blues opaque!
    val offscreenMetal = spans[metalsFam].startIdx
    val metalMidPose = StackedDeckMath.computeGalleryPoseForCard(
      presetIdx = offscreenMetal,
      compactPose = compactPoses[offscreenMetal],
      span = spans[metalsFam],
      geometry = geometry,
      expandedPagePos = metalsFam.toFloat(),
      expandProgress = 0.30f,
      selectedIdx = obsidianIdx,
      selectedFamilyIdx = metalsFam,
    )
    assertEquals("Active family cards must stay fully opaque during morph", 1f, metalMidPose.alpha, 0.001f)

    val bluesFam = 3
    for (i in spans[bluesFam].startIdx..spans[bluesFam].endIdx) {
      val blueCollapsePose = StackedDeckMath.computeGalleryPoseForCard(
        presetIdx = i,
        compactPose = compactPoses[i],
        span = spans[bluesFam],
        geometry = geometry,
        expandedPagePos = bluesFam.toFloat(),
        expandProgress = 0.35f,
        selectedIdx = obsidianIdx,
        selectedFamilyIdx = metalsFam,
      )
      assertEquals("Unselected family card $i must stay opaque while folding back into its deck", 1f, blueCollapsePose.alpha, 0.001f)
    }

    // Hold-to-Fold stack depth stays constant around its representative front card regardless of anchor position!
    val fronts = IntArray(spans.size) { if (it == metalsFam) obsidianIdx else spans[it].startIdx }
    val depthLeft = StackedDeckMath.foldedStackDepth(spans[metalsFam], fronts[metalsFam], obsidianIdx)
    assertEquals("Current selected card stays front (depth 0) when holding to fold", 0, depthLeft)
  }

  @Test
  fun expanded2x4GridHasEqual14DpGapsAndHorizontalCardAspectRatio() {
    val geometry = ExpandedGridGeometry.compute(stageWidthDp = 411f, expandedUpperHeightDp = 516f)

    assertEquals(178.5f, geometry.cardWidthDp, 0.1f)
    assertEquals(178.5f / 1.586f, geometry.cardHeightDp, 0.1f)

    val horizGap = (geometry.slotCenterXDp(1) - geometry.slotCenterXDp(0)) - geometry.cardWidthDp
    val vertGap = (geometry.slotCenterYFromBottomDp(0) - geometry.slotCenterYFromBottomDp(2)) - geometry.cardHeightDp
    assertEquals(14f, horizGap, 0.05f)
    assertEquals(14f, vertGap, 0.05f)
    assertEquals("Horizontal and vertical gaps must be identical", horizGap, vertGap, 0.01f)

    // Top row top edge and bottom row bottom edge must sit strictly inside the upper box with zero clip.
    val topEdge = geometry.slotCenterYFromBottomDp(0) + geometry.cardHeightDp * 0.5f
    val bottomEdge = geometry.slotCenterYFromBottomDp(7) - geometry.cardHeightDp * 0.5f
    assertTrue("Top row must not clip upper stage", topEdge < geometry.upperHeightDp - 4f)
    assertTrue("Bottom row must not clip above ruler", bottomEdge > 4f)
  }

  @Test
  fun galleryMorphDealsSelectedCardLikeItsSiblingsAndHitTestsAllEightSlots() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val geometry = ExpandedGridGeometry.compute(stageWidthDp = 411f, expandedUpperHeightDp = 516f)
    val obsidianIdx = presets.indexOfFirst { it.id == "obsidian" }
    val metalsFam = StackedDeckMath.familyIndexForPreset(spans, obsidianIdx)
    val compactPoses = StackedDeckMath.computeCardPoses(presets, spans, obsidianIdx.toFloat())

    val expandedPoses = Array(presets.size) { i ->
      val cp = compactPoses[i]
      StackedDeckMath.computeGalleryPoseForCard(
        presetIdx = i,
        compactPose = cp,
        span = spans[cp.familyIdx],
        geometry = geometry,
        expandedPagePos = metalsFam.toFloat(),
        expandProgress = 1f,
        selectedIdx = obsidianIdx,
        selectedFamilyIdx = metalsFam,
      )
    }

    // At settled expanded view, native-resolution grid cells render every card (including the selected card's engraving).
    assertTrue(expandedPoses[obsidianIdx].visible)
    assertEquals(1f, expandedPoses[obsidianIdx].alpha, 0.01f)

    // Mid-expand: the selected card travels to its slot in full view, the same as the other seven.
    val midExpandSelected = StackedDeckMath.computeGalleryPoseForCard(
      presetIdx = obsidianIdx,
      compactPose = compactPoses[obsidianIdx],
      span = spans[metalsFam],
      geometry = geometry,
      expandedPagePos = metalsFam.toFloat(),
      expandProgress = 0.20f,
      selectedIdx = obsidianIdx,
      selectedFamilyIdx = metalsFam,
    )
    assertTrue("Selected card must stay visible while it deals into its slot", midExpandSelected.visible)
    assertEquals(1f, midExpandSelected.alpha, 0.01f)

    for (i in spans[metalsFam].startIdx..spans[metalsFam].endIdx) {
      assertEquals("Expanded cards must stay horizontal (0 deg)", 0f, expandedPoses[i].rotationDeg, 0.01f)
      if (i != obsidianIdx) {
        assertEquals(1f, expandedPoses[i].alpha, 0.01f)
      }
      val fronts = StackedDeckMath.defaultFamilyFronts(spans, obsidianIdx)
      val hit = hitTestGalleryCard(expandedPoses, spans, fronts, geometry, expandedPoses[i].xDp, expandedPoses[i].yFromBottomDp)
      assertNotNull("Slot $i must be hit-testable (including selected hero slot)", hit)
      assertEquals(i, hit?.presetIdx)
    }
  }

  @Test
  fun holdToFoldPreservesEveryFamilyFrontAndCentersDestinationAcrossAll64FamilyPairs() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val foldLevels = floatArrayOf(0f, 0.005f, 0.01f, 0.011f, 0.5f, 1f)

    for (startFam in spans.indices) {
      val startIdx = spans[startFam].startIdx
      val fronts = StackedDeckMath.defaultFamilyFronts(spans, startIdx)
      for (targetFam in spans.indices) {
        val destIdx = fronts[targetFam]
        // At fold = 1.0 -> 0.0 after snapping scrollIndex = destIdx, destination card stays strictly centered (0dp shift)
        // and EVERY family preserves its exact front card (depth == 0) across all fold levels!
        for (fold in foldLevels) {
          val poses = StackedDeckMath.computeCardPoses(
            presets = presets,
            spans = spans,
            u = destIdx.toFloat(),
            foldAllProgress = fold,
            foldedFamilyAnchor = targetFam.toFloat(),
            familyFrontIndices = fronts,
          )
          assertEquals(
            "Destination front card must stay dead-centered during unfold (start=$startFam, target=$targetFam, fold=$fold)",
            0f,
            poses[destIdx].xDp,
            0.05f,
          )
          for (f in spans.indices) {
            val expectedFront = fronts[f]
            assertEquals(
              "Family $f front card must never swap (start=$startFam, target=$targetFam, fold=$fold)",
              0,
              poses[expectedFront].stackDepth,
            )
          }
        }
      }
    }
  }

  @Test
  fun railFlickDeadzoneSuppressesGentleNudgesAndAllowsFastFlings() {
    assertEquals(0f, StackedDeckMath.projectRailFlickDeltaPresets(vxDpPerSec = 280f, dirSign = 1f, heldStill = false), 0.001f)
    assertEquals(0f, StackedDeckMath.projectRailFlickDeltaPresets(vxDpPerSec = 1400f, dirSign = 1f, heldStill = true), 0.001f)
    val fast = StackedDeckMath.projectRailFlickDeltaPresets(vxDpPerSec = -1600f, dirSign = 1f, heldStill = false)
    assertTrue("Fast flick should project meaningfully forward", fast > 5f && fast <= StackedDeckMath.RAIL_FLICK_MAX_PRESETS)
  }

  @Test
  fun hitTestingRejectsEmptySpaceAndInvisibleFamilyLabels() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val geometry = ExpandedGridGeometry.compute(stageWidthDp = 411f, expandedUpperHeightDp = 516f)
    val compactPoses = StackedDeckMath.computeCardPoses(presets, spans, 0f)
    val posesAtStart = Array(presets.size) { i ->
      val cp = compactPoses[i]
      StackedDeckMath.computeGalleryPoseForCard(
        presetIdx = i,
        compactPose = cp,
        span = spans[cp.familyIdx],
        geometry = geometry,
        expandedPagePos = 0f,
        expandProgress = 0f,
        selectedIdx = 0,
        selectedFamilyIdx = 0,
      )
    }

    val frontsAtStart = StackedDeckMath.defaultFamilyFronts(spans, 0)
    assertNull("Expected empty left half to miss all cards", hitTestGalleryCard(posesAtStart, spans, frontsAtStart, geometry, tapXDp = -110f, tapYFromBottomDp = 47f))
    assertNull("Expected vertical miss outside card bounds", hitTestGalleryCard(posesAtStart, spans, frontsAtStart, geometry, tapXDp = 0f, tapYFromBottomDp = 92f))
    val centerHit = hitTestGalleryCard(posesAtStart, spans, frontsAtStart, geometry, tapXDp = 0f, tapYFromBottomDp = 47f)
    assertNotNull(centerHit)
    assertEquals(0, centerHit?.presetIdx)

    val labelXs = StackedDeckMath.computeFamilyLabelX(spans, 0f)
    assertNull("Expected invisible label at +212dp to be ignored", hitTestVisibleFamilyLabel(labelXs, tapOffsetDp = 170f))
    assertEquals(1, hitTestVisibleFamilyLabel(labelXs, tapOffsetDp = 104f))
  }

  @Test
  fun everyFamilyFoldsIntoItsOwnSlotAndPagesSwapUnseen() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val geometry = ExpandedGridGeometry.compute(393f, 500f)
    val compact = StackedDeckMath.computeCardPoses(presets, spans, 0f)
    val fronts = StackedDeckMath.defaultFamilyFronts(spans, 0)
    assertEquals("One slot per family", 8, spans.size)

    fun pose(i: Int, page: Int, q: Float): GalleryCardPose {
      val f = StackedDeckMath.familyIndexForPreset(spans, i)
      val open = StackedDeckMath.computeGalleryPoseForCard(i, compact[i], spans[f], geometry, page.toFloat(), 1f, selectedIdx = 0, selectedFamilyIdx = 0)
      return StackedDeckMath.computeOverviewPose(open, spans[f], geometry, page, q, i, fronts[f]) { 0f }
    }

    for (f in spans.indices) {
      val front = pose(fronts[f], page = 2, q = 1f)
      assertEquals("Finger over a deck finds its family", f, StackedDeckMath.familyAtPoint(StackedDeckMath.overviewPointAt(front.xDp, front.yFromBottomDp, geometry), spans.size))
    }

    for (i in presets.indices) {
      val a = pose(i, page = 1, q = 1f)
      val b = pose(i, page = 6, q = 1f)
      if (a.visible || b.visible) {
        assertEquals(a.xDp, b.xDp, 0.01f)
        assertEquals(a.yFromBottomDp, b.yFromBottomDp, 0.01f)
        assertEquals(a.scale, b.scale, 0.001f)
        assertEquals(a.rotationDeg, b.rotationDeg, 0.001f)
      }
    }
  }

  @Test
  fun needleRestsOnATickForEveryBrowsedFamily() {
    val spans = StackedDeckMath.computeFamilySpans(CardPresets.deckOrder)
    spans.forEachIndexed { f, span ->
      assertEquals(span.startIdx.toFloat(), StackedDeckMath.continuousPresetIndexForFamilyPage(spans, f.toFloat(), selectedIdx = if (f == 0) 20 else 3), 0.001f)
    }
    assertEquals(20f, StackedDeckMath.continuousPresetIndexForFamilyPage(spans, 2f, selectedIdx = 20), 0.001f)
  }

  @Test
  fun releasedDeckOpensWhileTheRowGlidesToCenter() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val target = 3
    val fronts = StackedDeckMath.defaultFamilyFronts(spans, spans[target].startIdx)
    val dest = fronts[target]
    var previousX = Float.MAX_VALUE

    // Let go 0.4 of a deck off center. Fold and centering run down together.
    for (step in 0..100) {
      val left = 1f - step / 100f
      val poses = StackedDeckMath.computeCardPoses(presets, spans, dest.toFloat(), 0f, left, target - 0.4f * left, fronts)
      val x = poses[dest].xDp
      assertTrue("Front card must head straight for the center", x <= previousX + 0.01f && x >= -0.01f)
      previousX = x
      if (step == 50) {
        assertTrue("Already open halfway", poses[dest + 1].xDp - x > 40f)
        assertTrue("Still gliding halfway", x > 4f)
      }
    }
    assertEquals(0f, previousX, 0.01f)
  }

  @Test
  fun standInControlColorsMapToTheRoomColorsAndTheirBlends() {
    val tonal = Color(0xFF203040)
    val onTonal = Color(0xFFF0E0D0)
    val active = Color(0xFFC0D0E0)
    val onActive = Color(0xFF101820)
    val matrix = controlColorMatrix(tonal, onTonal, active, onActive)

    fun mapped(r: Float, g: Float, b: Float) = List(3) { row -> matrix[row, 0] * r + matrix[row, 1] * g + matrix[row, 2] * b + matrix[row, 4] / 255f }
    fun assertColor(expected: Color, actual: List<Float>) {
      assertEquals(expected.red, actual[0], 0.002f)
      assertEquals(expected.green, actual[1], 0.002f)
      assertEquals(expected.blue, actual[2], 0.002f)
    }

    assertColor(tonal, mapped(0f, 0f, 0f))
    assertColor(onTonal, mapped(1f, 0f, 0f))
    assertColor(active, mapped(0f, 1f, 0f))
    assertColor(onActive, mapped(0f, 0f, 1f))
    // A half-covered edge pixel of active text over the active container.
    val edge = mapped(0f, 0.5f, 0.5f)
    assertEquals((active.red + onActive.red) / 2f, edge[0], 0.002f)
  }

  @Test
  fun dockMarksKeepTheirInkUntilTheRoomIsNearlyMidGrey() {
    assertEquals(0f, inkMix(0.35f), 0f)
    assertEquals(0.5f, inkMix(0.5f), 0.01f)
    assertEquals(1f, inkMix(0.65f), 0f)
  }

  @Test
  fun labelsHoldStillInsideAFamilyAndGlideBetweenThem() {
    val spans = StackedDeckMath.computeFamilySpans(CardPresets.deckOrder)
    val frame = 1f / 120f
    val glide = LabelGlide(0f)

    // Every frame of a swipe, as (from, to, frames), after which the labels get time to rest.
    fun swipe(from: Float, to: Float, frames: Int, rest: Int = 0): List<Float> = (1..frames + rest).map { n ->
      val u = from + (to - from) * (n / frames.toFloat()).coerceAtMost(1f)
      glide.advance(StackedDeckMath.compactLabelPositionForScroll(spans, u), { glide.position }, frame)
      glide.position
    }

    val inside = swipe(spans[0].startIdx.toFloat(), spans[0].endIdx.toFloat(), 4) + swipe(spans[0].endIdx.toFloat(), spans[0].startIdx.toFloat(), 4)
    assertTrue(inside.all { it == 0f })

    val edge = spans[0].endIdx.toFloat()
    val path = listOf(0f) + swipe(edge, edge + 1f, 6) + swipe(edge + 1f, edge, 6) + swipe(edge, edge + 1f, 6, rest = 120)
    path.zipWithNext { a, b -> assertTrue("Jumped from $a to $b", abs(b - a) < 0.09f) }
    assertTrue(path.all { it in 0f..1.001f })
    assertEquals(1f, path.last(), 0f)
  }

  @Test
  fun skippingAFamilyNeverParksItsName() {
    val spans = StackedDeckMath.computeFamilySpans(CardPresets.deckOrder)
    val path = LabelPath(spans)
    val from = spans[0].endIdx.toFloat()
    val to = spans[2].startIdx
    path.fly(from, 0f, to)
    val labels = (0..100).map { path.labelAt(from + (to - from) * it / 100f, isDragging = false, flightTarget = to) }
    labels.zipWithNext { a, b -> assertEquals(0.02f, b - a, 0.001f) }
    assertEquals(2f, labels.last(), 0.001f)

    // Caught halfway, the names wait there and only move the way the finger does.
    val caughtAt = from + (to - from) * 0.4f
    val caught = path.labelAt(caughtAt, isDragging = false, flightTarget = to)
    path.grab(caughtAt, caught)
    assertEquals(caught, path.labelAt(caughtAt, isDragging = true, flightTarget = null), 0.001f)
    val onward = (0..200).map { path.labelAt(caughtAt + (to - caughtAt) * it / 200f, isDragging = true, flightTarget = null) }
    val back = (0..200).map { path.labelAt(caughtAt + (from - caughtAt) * it / 200f, isDragging = true, flightTarget = null) }
    onward.zipWithNext { a, b -> assertTrue(b >= a - 0.0001f) }
    back.zipWithNext { a, b -> assertTrue(b <= a + 0.0001f) }
    assertEquals(2f, onward.last(), 0.001f)
    assertEquals(0f, back.last(), 0.001f)
  }

  @Test
  fun aQuickDragAlongTheTicksDoesNotStopAtEachName() {
    val spans = StackedDeckMath.computeFamilySpans(CardPresets.deckOrder)
    val frame = 1f / 120f
    fun drag(cardsPerSec: Float, onRail: Boolean): List<Float> {
      val path = LabelPath(spans)
      val glide = LabelGlide(0f)
      path.grab(0f, 0f, onRail)
      return (1..(spans[3].startIdx / cardsPerSec / frame).toInt()).map { n ->
        val u = n * frame * cardsPerSec
        path.follow(u, true, frame)
        glide.advance(path.labelAt(u, true, null), { glide.position }, frame)
        glide.position
      }
    }
    // The slowest the names get between the first and last family they pass, in families per second.
    fun slowest(labels: List<Float>) = labels.zipWithNext().filter { (a, _) -> a in 0.6f..2.4f }.minOf { (a, b) -> (b - a) / frame }
    assertTrue(slowest(drag(28f, onRail = true)) > 1.2f)
    assertTrue(slowest(drag(28f, onRail = false)) < 0.6f)
    assertEquals(0f, slowest(drag(5f, onRail = true)), 0.05f)
  }

  @Test
  fun openCardsAreEquallySpacedWhicheverIsChosen() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val span = spans[1]
    for (chosen in span.startIdx..span.endIdx) {
      val poses = StackedDeckMath.computeCardPoses(presets, spans, chosen.toFloat())
      fun half(i: Int) = poses[i].scale * StackedDeckMath.BASE_CARD_WIDTH_DP * 0.5f
      for (i in (chosen - 2).coerceAtLeast(span.startIdx - 1)..(chosen + 1).coerceAtMost(span.endIdx)) {
        val gap = (poses[i + 1].xDp - half(i + 1)) - (poses[i].xDp + half(i))
        assertEquals("Between $i and ${i + 1} with $chosen chosen", StackedDeckMath.CARD_GAP_DP, gap, 0.1f)
      }
    }
  }

  @Test
  fun namesDimOnlyWhileALongRushLasts() {
    val glide = LabelGlide(0f)
    fun lowestFocus(target: (Int) -> Float): Float = (1..240).minOf { n ->
      glide.advance(target(n), { glide.position }, 1f / 120f)
      glide.focus
    }
    assertEquals(1f, lowestFocus { n -> if (n / 12 % 2 == 0) 1f else 0f }, 0f)
    glide.snapTo(0f)
    assertTrue(lowestFocus { n -> (n / 20f).coerceAtMost(6f) } < 0.5f)
    assertEquals(1f, glide.focus, 0f)
  }

  @Test
  fun aPointedDeckSwingsOpenFromBothDirections() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val family = 3
    val front = StackedDeckMath.defaultFamilyFronts(spans, 0)
    val back = (spans[family].startIdx..spans[family].endIdx).first { StackedDeckMath.foldedStackDepth(spans[family], front[family], it) == 1 }

    fun sweep(from: Float, to: Float): List<Float> {
      val sides = FloatArray(spans.size) { 1f }
      return (0..100).map { step ->
        val pos = from + (to - from) * step / 100f
        StackedDeckMath.chooseOpenSides(sides, pos)
        StackedDeckMath.computeCardPoses(presets, spans, 0f, 0f, 1f, pos, front, sides)[back].rotationDeg
      }
    }

    val forward = sweep(1.5f, 4.5f)
    val backward = sweep(4.5f, 1.5f)
    for (i in forward.indices) assertEquals("at $i", forward[i], -backward[i], 0.001f)
    assertTrue("crosses over while it opens", forward[0] * forward[50] < 0f && backward[0] * backward[50] < 0f)
    for (i in 1..100) assertTrue("jumps at $i", abs(forward[i] - forward[i - 1]) < 1.5f)
  }

  @Test
  fun aPointedMiniDeckKeepsItsFrontCardOnTheSameLine() {
    val presets = CardPresets.deckOrder
    val spans = StackedDeckMath.computeFamilySpans(presets)
    val fronts = StackedDeckMath.defaultFamilyFronts(spans, 0)
    val poses = StackedDeckMath.computeCardPoses(presets, spans, 0f, 0f, 1f, 3f, fronts)
    fun bottom(family: Int) = poses[fronts[family]].let { it.yDp + StackedDeckMath.BASE_CARD_HEIGHT_DP * 0.5f * it.scale }
    assertTrue(poses[fronts[3]].scale > poses[fronts[4]].scale)
    assertEquals(bottom(4), bottom(3), 0.01f)
  }
}
