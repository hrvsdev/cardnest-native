package app.cardnest.ui.screens.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerCompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.cardnest.domain.model.CardRecord
import app.cardnest.ui.components.card.CardColorRecipe
import app.cardnest.ui.components.card.CardFrontFaceThumbnail
import app.cardnest.ui.components.card.CardPalette
import app.cardnest.ui.components.card.CardPreset
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.EngravingMask
import app.cardnest.ui.components.card.PresetCollection
import app.cardnest.ui.components.card.drawEngravedMark
import app.cardnest.ui.components.card.drawStaticCardSlab
import app.cardnest.ui.components.card.forgetEngravingMask
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.EdgePull
import app.cardnest.ui.theme.CardFonts
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private val DECK_FADE = 46.dp
private val DECK_FADE_STOPS = List(13) { 1f - (1f - it / 12f).pow(1.6f) }

internal data class FamilySpan(
  val collection: PresetCollection,
  val startIdx: Int,
  val endIdx: Int,
) {
  val count: Int get() = endIdx - startIdx + 1
}

internal data class StackedCardPose(
  val xDp: Float,
  val yDp: Float,
  val rotationDeg: Float,
  val scale: Float,
  val zIndex: Float,
  val focusProx: Float,
  val foldAmount: Float,
  val familyIdx: Int,
  val sideSign: Float,
  val stackDepth: Int,
  val backCardShade: Float,
  val visible: Boolean,
)

internal data class ExpandedGridGeometry(
  val cardWidthDp: Float,
  val cardHeightDp: Float,
  val gapDp: Float,
  val pagePitchDp: Float,
  val upperHeightDp: Float,
) {
  val gridHeightDp: Float get() = cardHeightDp * 4f + gapDp * 3f

  fun slotCenterXDp(localIdx: Int): Float {
    val col = localIdx % 2
    val halfPitch = (cardWidthDp + gapDp) * 0.5f
    return if (col == 0) -halfPitch else halfPitch
  }

  fun slotCenterYFromBottomDp(localIdx: Int): Float {
    val row = (localIdx / 2).coerceIn(0, 3)
    val gridCenterY = upperHeightDp * 0.5f
    val row0CenterY = gridCenterY + gridHeightDp * 0.5f - cardHeightDp * 0.5f
    return row0CenterY - row * (cardHeightDp + gapDp)
  }

  companion object {
    const val CARD_ASPECT_RATIO = 1.586f
    const val HORIZONTAL_MARGIN_DP = 20f
    const val EQUAL_GAP_DP = 14f
    const val VERTICAL_PADDING_DP = 24f

    fun compute(stageWidthDp: Float, expandedUpperHeightDp: Float): ExpandedGridGeometry {
      val widthDrivenCardW = ((stageWidthDp - HORIZONTAL_MARGIN_DP * 2f - EQUAL_GAP_DP) * 0.5f).coerceAtLeast(110f)
      val maxRowHeight = ((expandedUpperHeightDp - VERTICAL_PADDING_DP - EQUAL_GAP_DP * 3f) / 4f).coerceAtLeast(68f)
      val heightDrivenCardW = maxRowHeight * CARD_ASPECT_RATIO
      val cardW = minOf(widthDrivenCardW, heightDrivenCardW)
      val cardH = cardW / CARD_ASPECT_RATIO
      val pagePitch = (stageWidthDp - 16f).coerceAtLeast(cardW * 2f + EQUAL_GAP_DP + 20f)
      return ExpandedGridGeometry(
        cardWidthDp = cardW,
        cardHeightDp = cardH,
        gapDp = EQUAL_GAP_DP,
        pagePitchDp = pagePitch,
        upperHeightDp = expandedUpperHeightDp,
      )
    }
  }
}

internal data class GalleryCardPose(
  val xDp: Float,
  val yFromBottomDp: Float,
  val rotationDeg: Float,
  val scale: Float,
  val zIndex: Float,
  val focusProx: Float,
  val foldAmount: Float,
  val recessAlphaFactor: Float,
  val familyIdx: Int,
  val sideSign: Float,
  val stackDepth: Int,
  val backCardShade: Float,
  val alpha: Float,
  val visible: Boolean,
  // 0 = whole, 1 = paled to a trace, while the hero is on its way to it.
  val fade: Float = 0f,
  val shadow: Float = 1f,
)

internal class PresetStageBoundsHolder {
  var centerX: Float = 0f
  var bottomY: Float = 0f
  var widthPx: Float = 0f
  var stageTopInRootY: Float = 0f

  var hasBounds: Boolean = false

  /** Kept as they are while the page is carried away, as the card is lifted from where it lay. */
  var isHeld: () -> Boolean = { false }

  // Whether the strip or its folding is still moving on its own.
  var isGliding: () -> Boolean = { false }

  // The one finger that moves the strip, the rail or the grid. A second finger is ignored until it lets go.
  val gestureOwner = mutableStateOf<Any?>(null)

  var heroRest: HandoverPose = HandoverPose(0f, 0f, 0f)
  var dockTopInRootY: Float = 0f

  /** [pagesAway] is how far the slot's page is from the middle, so a swipe during the opening takes the chosen card along. */
  fun slotPose(geometry: ExpandedGridGeometry, localIdx: Int, density: Float, dirSign: Float, pagesAway: Float = 0f): HandoverPose = HandoverPose(
    centerX = centerX + (geometry.slotCenterXDp(localIdx) + pagesAway * geometry.pagePitchDp) * density * dirSign,
    centerY = bottomY - geometry.slotCenterYFromBottomDp(localIdx) * density,
    width = geometry.cardWidthDp * density,
  )

  fun heroPose(motion: OpenMotion, slot: HandoverPose, density: Float, p: Float): HandoverPose = when (motion) {
    OpenMotion.SEAT -> OpeningMath.seatHero(heroRest, OpeningMath.seatTray(centerX, bottomY - StackedDeckMath.COMPACT_ANCHOR_Y_FROM_BOTTOM_DP * density, slot, p), p)
    OpenMotion.COVER -> heroRest
  }

  // The selected thumbnail's own path, where it differs from its neighbours'.
  fun thumbnailPose(motion: OpenMotion, open: GalleryCardPose, compact: StackedCardPose, geometry: ExpandedGridGeometry, localIdx: Int, density: Float, dirSign: Float, p: Float, pagesAway: Float = 0f): GalleryCardPose {
    if (motion == OpenMotion.COVER || !hasBounds || p <= 0.0005f || (p >= 0.9995f && !isHeld())) return open
    val fade = OpeningMath.thumbnailFade(motion, p, isHeld())
    val shadow = OpeningMath.thumbnailShadow(p, isHeld())
    val slot = slotPose(geometry, localIdx, density, dirSign, pagesAway)
    val strip = HandoverPose(
      centerX = centerX + compact.xDp * density * dirSign,
      centerY = bottomY - (StackedDeckMath.COMPACT_ANCHOR_Y_FROM_BOTTOM_DP - compact.yDp) * density,
      width = compact.scale * StackedDeckMath.BASE_CARD_WIDTH_DP * density,
    )
    val at = if (p >= OpeningMath.SEAT_AT) {
      heroPose(motion, slot, density, p)
    } else {
      OpeningMath.seatTray(strip.centerX, strip.centerY, slot, p).copy(width = OpeningMath.seatTrayWidth(strip.width, slot.width, p))
    }
    return atPose(open, at, geometry, density, dirSign).copy(fade = fade, shadow = shadow)
  }

  private fun atPose(open: GalleryCardPose, at: HandoverPose, geometry: ExpandedGridGeometry, density: Float, dirSign: Float): GalleryCardPose = open.copy(
    xDp = (at.centerX - centerX) / density * dirSign,
    yFromBottomDp = (bottomY - at.centerY) / density,
    scale = at.width / (geometry.cardWidthDp * density),
    rotationDeg = 0f,
    focusProx = 1f,
    recessAlphaFactor = 0f,
    alpha = 1f,
    visible = true,
  )
}

internal object StackedDeckMath {
  // The rising dock covers the hero, which sinks back a little on the way.
  fun coveredHeroScale(p: Float): Float = 1f - 0.06f * smoothstep(p)

  // One tilt formula for a card in the strip, in the grid, and between them.
  fun cardTilt(phoneTilt: Offset, localIdx: Int, focusProx: Float, p: Float, onVisiblePage: Boolean): Offset {
    val compactWeight = 0.32f + 0.36f * focusProx
    val expandedWeight = if (onVisiblePage) 0.45f else 0f
    val weight = lerpF(compactWeight, expandedWeight, p)
    val slotX = (localIdx % 2 - 0.5f) * 0.12f * p
    val slotY = (localIdx / 2 - 1.5f) * 0.045f * p
    return Offset(
      x = (slotX + phoneTilt.x * weight).coerceIn(-0.85f, 0.85f),
      y = (-0.10f * focusProx * (1f - p) + slotY + phoneTilt.y * weight).coerceIn(-0.85f, 0.85f),
    )
  }

  // A selected face and its name label share one line of the card, so they trade places without overlapping.
  fun printAlpha(selection: Float): Float = smoothstep((selection - 0.42f) / 0.58f)

  fun nameAlpha(selection: Float): Float = 1f - smoothstep(selection / 0.38f)

  // Compact deck geometry (preserved cleanly from committed 57115d0).
  const val BASE_CARD_WIDTH_DP = 84f
  const val BASE_CARD_HEIGHT_DP = 53f
  const val COMPACT_ANCHOR_Y_FROM_BOTTOM_DP = 47f
  const val FOCUSED_CARD_WIDTH_DP = 104f
  const val FOLDED_CARD_WIDTH_DP = 78f
  const val CARD_GAP_DP = 12f
  const val FOLDED_DECK_STEP_DP = 97f

  // From the chosen card to the next one.
  const val OPEN_STEP_DP = (FOCUSED_CARD_WIDTH_DP + BASE_CARD_WIDTH_DP) * 0.5f + CARD_GAP_DP
  const val UNFOLD_WINDOW = 1.0f
  const val DEAL_FULL_RADIUS = 2.1f
  const val DEAL_TAPER_SPAN = 1.0f
  const val FOCUS_SCALE = FOCUSED_CARD_WIDTH_DP / BASE_CARD_WIDTH_DP
  const val FOLDED_FRONT_SCALE = FOLDED_CARD_WIDTH_DP / BASE_CARD_WIDTH_DP

  // Hold-to-fold family scrubber constants (smooth 1:1 hard-clamped scrubbing across 0..7 with all 64 ticks preserved).
  const val HOLD_FOLD_DELAY_MS = 240L
  const val HOLD_FOLD_DECK_STEP_DP = 88f
  const val OVERVIEW_DECK_SCALE = 0.87f
  const val OVERVIEW_DECK_GROWTH = 0.06f
  const val DECK_GROWTH = 0.08f

  // How far the back cards of a resting grid deck stick out above the front one.
  const val OVERVIEW_DECK_PEEK_DP = 8.3f
  const val OVERVIEW_ROW_STRETCH_DP = 2.8f
  const val OVERVIEW_DECK_DROP_DP = 4f

  const val HOLD_FOLD_RAIL_STEP_DP = 44f
  const val HOLD_FOLD_VISUAL_PITCH_DP = 78f

  // Continuous 64-tick ruler rail constants.
  const val RAIL_DRAG_STEP_DP = 16.5f
  const val RAIL_EXPANDED_FAMILY_STEP_DP = 54f
  const val RAIL_PRESET_STEP_DP = 16f
  const val RAIL_FLICK_DEADZONE_DP_PER_SEC = 340f
  const val RAIL_FLICK_GAIN = 0.095f
  const val RAIL_FLICK_MAX_PRESETS = 10f
  const val LABEL_PITCH_DP = 106f
  const val LABEL_FADE_START_DP = 128f
  const val LABEL_FADE_END_DP = 176f
  const val HOLD_FOLD_LABEL_FADE_START_DP = 152f
  const val HOLD_FOLD_LABEL_FADE_END_DP = 198f
  const val LABEL_HIT_MAX_DIST_DP = 48f
  const val EXPAND_VERTICAL_SLOPE = 1.7f

  // Expanded Presets dock chrome budget below the card grid (4dp gap + 58dp rail + 8dp column pad).
  const val STAGE_RAIL_AND_CHROME_DP = 70f

  private fun smoothstep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
  }

  private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

  fun computeFamilySpans(presets: List<CardPreset>): List<FamilySpan> {
    if (presets.isEmpty()) return emptyList()
    val spans = mutableListOf<FamilySpan>()
    var start = 0
    for (i in 1..presets.size) {
      if (i == presets.size || presets[i].collection != presets[start].collection) {
        spans.add(FamilySpan(presets[start].collection, start, i - 1))
        start = i
      }
    }
    return spans
  }

  fun familyIndexForPreset(spans: List<FamilySpan>, presetIdx: Int): Int {
    for (f in spans.indices) {
      if (presetIdx in spans[f].startIdx..spans[f].endIdx) return f
    }
    return 0
  }

  // Directly derives the centered rail label coordinate from continuous scrollIndex (zero lagging spring!):
  // - Dead-centered on `f` for every preset inside family `f`.
  // - Smoothly slides `f -> f + 1` only across the single 1-preset boundary between families.
  fun compactLabelPositionForScroll(spans: List<FamilySpan>, u: Float): Float {
    if (spans.isEmpty()) return 0f
    if (u <= spans.first().endIdx) return 0f
    if (u >= spans.last().startIdx) return spans.lastIndex.toFloat()
    for (f in spans.indices) {
      val s = spans[f]
      if (u <= s.endIdx) return f.toFloat()
      if (f < spans.lastIndex) {
        val nextStart = spans[f + 1].startIdx
        if (u < nextStart) {
          val t = ((u - s.endIdx) / (nextStart - s.endIdx).toFloat()).coerceIn(0f, 1f)
          return f + smoothstep(t)
        }
      }
    }
    return spans.lastIndex.toFloat()
  }

  // Browsing rests the needle on the family's own tall mark. Its middle falls between two ticks, which looks like a miss.
  fun continuousPresetIndexForFamilyPage(spans: List<FamilySpan>, familyPos: Float, selectedIdx: Int): Float {
    if (spans.isEmpty()) return 0f
    val clamped = familyPos.coerceIn(0f, spans.lastIndex.toFloat())
    val lo = floor(clamped).toInt().coerceIn(0, spans.lastIndex)
    val hi = (lo + 1).coerceAtMost(spans.lastIndex)
    val t = clamped - lo
    val loTarget = if (selectedIdx in spans[lo].startIdx..spans[lo].endIdx) selectedIdx.toFloat() else spans[lo].startIdx.toFloat()
    val hiTarget = if (selectedIdx in spans[hi].startIdx..spans[hi].endIdx) selectedIdx.toFloat() else spans[hi].startIdx.toFloat()
    return loTarget + (hiTarget - loTarget) * t
  }

  // A grid caught on its way can be pulled either way.
  fun isGridMoving(progress: Float): Boolean = progress > 0.001f && progress < 0.999f

  fun shouldCaptureVerticalExpand(totalDx: Float, dyFromStart: Float, touchSlop: Float): Boolean =
    dyFromStart <= -touchSlop && abs(dyFromStart) >= totalDx * EXPAND_VERTICAL_SLOPE

  fun shouldCaptureVerticalCollapse(totalDx: Float, dyFromStart: Float, touchSlop: Float): Boolean =
    dyFromStart >= touchSlop && abs(dyFromStart) >= totalDx * EXPAND_VERTICAL_SLOPE

  fun projectRailFlickDeltaPresets(vxDpPerSec: Float, dirSign: Float, heldStill: Boolean): Float {
    if (heldStill) return 0f
    val speed = abs(vxDpPerSec)
    if (speed <= RAIL_FLICK_DEADZONE_DP_PER_SEC) return 0f
    val excess = speed - RAIL_FLICK_DEADZONE_DP_PER_SEC
    val rawPresets = (excess / RAIL_DRAG_STEP_DP) * RAIL_FLICK_GAIN
    return -sign(vxDpPerSec * dirSign) * rawPresets.coerceAtMost(RAIL_FLICK_MAX_PRESETS)
  }

  fun projectExpandedRailFlickDeltaFamilies(vxDpPerSec: Float, dirSign: Float, heldStill: Boolean): Float {
    if (heldStill) return 0f
    val speed = abs(vxDpPerSec)
    if (speed <= RAIL_FLICK_DEADZONE_DP_PER_SEC) return 0f
    val excess = speed - RAIL_FLICK_DEADZONE_DP_PER_SEC
    val rawFamilies = (excess / RAIL_EXPANDED_FAMILY_STEP_DP) * 0.14f
    return -sign(vxDpPerSec * dirSign) * rawFamilies.coerceAtMost(4f)
  }

  // Stable, side-independent card depth around a family's representative front card so Hold-to-Fold stacks NEVER swap front cards or flash z-index when passing center!
  fun foldedStackDepth(span: FamilySpan, frontIdx: Int, cardIdx: Int): Int {
    val clampedFront = frontIdx.coerceIn(span.startIdx, span.endIdx)
    if (cardIdx == clampedFront) return 0
    val targetDist = abs(cardIdx - clampedFront)
    var rank = 1
    for (c in span.startIdx..span.endIdx) {
      if (c == clampedFront || c == cardIdx) continue
      val d = abs(c - clampedFront)
      if (d < targetDist || (d == targetDist && c > clampedFront && cardIdx < clampedFront)) {
        rank++
      }
    }
    return rank
  }

  fun opennessForFamily(span: FamilySpan, u: Float): Float {
    val distToFamily = when {
      u < span.startIdx -> span.startIdx - u
      u > span.endIdx -> u - span.endIdx
      else -> 0f
    }
    return smoothstep(1f - (distToFamily / UNFOLD_WINDOW).coerceIn(0f, 1f))
  }

  fun defaultFamilyFronts(spans: List<FamilySpan>, selectedIdx: Int): IntArray {
    if (spans.isEmpty()) return IntArray(0)
    val selFam = familyIndexForPreset(spans, selectedIdx)
    return IntArray(spans.size) { f ->
      when {
        f < selFam -> spans[f].endIdx
        f > selFam -> spans[f].startIdx
        else -> selectedIdx.coerceIn(spans[f].startIdx, spans[f].endIdx)
      }
    }
  }

  // A resting deck fans away from the needle. It opens toward the opposite side, so its back cards swing across from
  // whichever side it comes in. The side is only chosen while the deck is still closed, so it never flips half open.
  fun chooseOpenSides(openSides: FloatArray, foldedFamilyPos: Float) {
    for (f in openSides.indices) {
      val distance = f - foldedFamilyPos
      if (abs(distance) >= 1f) openSides[f] = -sign(distance)
    }
  }

  fun computeCardPoses(
    presets: List<CardPreset>,
    spans: List<FamilySpan>,
    u: Float,
    travelSuppression: Float = 0f,
    foldAllProgress: Float = 0f,
    foldedFamilyAnchor: Float = 0f,
    familyFrontIndices: IntArray? = null,
    openSides: FloatArray? = null,
  ): Array<StackedCardPose> {
    val n = presets.size
    if (n == 0 || spans.isEmpty()) return emptyArray()

    val clampedU = u.coerceIn(0f, (n - 1).toFloat())
    val foldAll = foldAllProgress.coerceIn(0f, 1f)
    val resolvedFronts = if (familyFrontIndices != null && familyFrontIndices.size == spans.size) {
      familyFrontIndices
    } else {
      defaultFamilyFronts(spans, clampedU.roundToInt().coerceIn(0, n - 1))
    }

    val openness = FloatArray(spans.size) { f ->
      opennessForFamily(spans[f], clampedU) * (1f - foldAll)
    }

    val focusGain = (1f - travelSuppression.coerceIn(0f, 1f)) * (1f - foldAll)

    // Cards are spaced by the width they are drawn at, so the gap beside a small card equals the one beside the chosen card.
    fun widthDp(i: Int, open: Float): Float {
      val resting = lerpF(FOLDED_CARD_WIDTH_DP, BASE_CARD_WIDTH_DP, open)
      return lerpF(resting, FOCUSED_CARD_WIDTH_DP, smoothstep(1f - abs(i - clampedU).coerceIn(0f, 1f)) * focusGain)
    }

    val rawX = FloatArray(n)
    var cursor = 0f
    for (i in 0 until n) {
      if (i > 0) {
        val prevFam = familyIndexForPreset(spans, i - 1)
        val curFam = familyIndexForPreset(spans, i)
        if (prevFam == curFam) {
          val o = openness[curFam]
          val distToSpanEnd = minOf(abs(clampedU - i), abs(clampedU - (i - 1)))
          val localDeal = if (o > 0.001f) {
            1f - smoothstep(((distToSpanEnd - DEAL_FULL_RADIUS) / DEAL_TAPER_SPAN).coerceIn(0f, 1f))
          } else {
            0f
          }
          cursor += ((widthDp(i - 1, o) + widthDp(i, o)) * 0.5f + CARD_GAP_DP) * o * localDeal
        } else {
          val a = openness[prevFam]
          val b = openness[curFam]
          val gap = lerpF(FOLDED_DECK_STEP_DP - FOLDED_CARD_WIDTH_DP, CARD_GAP_DP, minOf(1f, a + b))
          cursor += (widthDp(i - 1, a) + widthDp(i, b)) * 0.5f + gap
        }
      }
      rawX[i] = cursor
    }

    val lo = floor(clampedU).toInt().coerceIn(0, n - 1)
    val hi = (lo + 1).coerceAtMost(n - 1)
    val frac = clampedU - lo
    val normalAnchorX = rawX[lo] + (rawX[hi] - rawX[lo]) * frac + (u - clampedU) * OPEN_STEP_DP

    val clampedFam = foldedFamilyAnchor.coerceIn(0f, spans.lastIndex.toFloat())
    val famLo = floor(clampedFam).toInt().coerceIn(0, spans.lastIndex)
    val famHi = (famLo + 1).coerceAtMost(spans.lastIndex)
    val famFrac = clampedFam - famLo
    val loFront = resolvedFronts[famLo].coerceIn(spans[famLo].startIdx, spans[famLo].endIdx)
    val hiFront = resolvedFronts[famHi].coerceIn(spans[famHi].startIdx, spans[famHi].endIdx)
    val foldedAnchorX = rawX[loFront] +
      (rawX[hiFront] - rawX[loFront]) * famFrac +
      (foldedFamilyAnchor - clampedFam) * FOLDED_DECK_STEP_DP
    val anchorX = lerpF(normalAnchorX, foldedAnchorX, foldAll)

    val normalCenterFam = familyIndexForPreset(spans, clampedU.roundToInt().coerceIn(0, n - 1)).toFloat()
    val centerFamFloat = lerpF(normalCenterFam, foldedFamilyAnchor, foldAll)

    return Array(n) { i ->
      val fIdx = familyIndexForPreset(spans, i)
      val span = spans[fIdx]
      val o = openness[fIdx]
      val foldAmount = 1f - o
      val distFromU = abs(i - u)
      val focusProx = smoothstep(1f - distFromU.coerceIn(0f, 1f)) * focusGain

      val normalSideSign = if (span.endIdx < clampedU) -1f else 1f
      // Smooth continuous fan sign across center during Hold-to-Fold so stacks never snap/invert mid-crossing.
      val foldedSideSign = ((fIdx - foldedFamilyAnchor) * 1.15f).coerceIn(-1f, 1f)
      val sideSign = lerpF(normalSideSign, foldedSideSign, foldAll)

      // One persistent, side-independent front card per family eliminates every front-card swap across fold/unfold/release.
      val frontIdx = resolvedFronts[fIdx].coerceIn(span.startIdx, span.endIdx)
      val depth = foldedStackDepth(span, frontIdx, i)
      val clampedDepth = depth.coerceAtMost(2)

      val foldedCenterProx = if (foldAll > 0.001f) {
        smoothstep(1f - abs(fIdx - foldedFamilyAnchor).coerceIn(0f, 1f)) * foldAll
      } else {
        0f
      }

      val openSide = openSides?.get(fIdx) ?: 1f
      // The deck under the needle spreads its cards. All others keep their resting shape.
      val fanOffsetX = when (clampedDepth) {
        1 -> (4.5f * sideSign + 6.5f * openSide * foldedCenterProx) * foldAmount
        2 -> (-3.8f * sideSign - 5.6f * openSide * foldedCenterProx) * foldAmount
        else -> 0f
      }
      val fanRotationDeg = when (clampedDepth) {
        1 -> (6.5f * sideSign + 6.5f * openSide * foldedCenterProx) * foldAmount
        2 -> (-5.8f * sideSign - 6f * openSide * foldedCenterProx) * foldAmount
        else -> 0f
      }
      val fanY = when (clampedDepth) {
        0 -> 4.5f
        1 -> -1.5f
        else -> -4.0f
      }

      val xDp = rawX[i] - anchorX + fanOffsetX
      val openY = 3.0f - 6.5f * focusProx
      // The pointed deck grows upward, so its front card stays on the same line as the others.
      val yDp = openY * o + fanY * foldAmount - BASE_CARD_HEIGHT_DP * 0.5f * (FOLDED_FRONT_SCALE + (1f - FOLDED_FRONT_SCALE) * o) * DECK_GROWTH * foldedCenterProx

      val baseCardScale = FOLDED_FRONT_SCALE + (1f - FOLDED_FRONT_SCALE) * o
      val layerScaleFactor = when (clampedDepth) {
        1 -> 1f - 0.06f * foldAmount
        2 -> 1f - 0.11f * foldAmount
        else -> 1f
      }
      val scale = (baseCardScale * layerScaleFactor + focusProx * (FOCUS_SCALE - baseCardScale)) *
        (1f + DECK_GROWTH * foldedCenterProx)
      val backShade = when (clampedDepth) {
        1 -> 0.12f * foldAmount
        2 -> 0.22f * foldAmount
        else -> 0f
      }

      val distFam = abs(fIdx - centerFamFloat)
      val z = when {
        focusProx > 0.01f -> 100f + focusProx * 20f
        else -> 80f - distFam * 12f - depth.toFloat()
      }

      val isHiddenDeepInDeck = o < 0.02f && depth > 2
      val onScreen = abs(xDp) < 265f && !isHiddenDeepInDeck

      StackedCardPose(
        xDp = xDp,
        yDp = yDp,
        rotationDeg = fanRotationDeg,
        scale = scale,
        zIndex = z,
        focusProx = maxOf(focusProx, foldedCenterProx * (if (clampedDepth == 0) 0.85f else 0f)),
        foldAmount = foldAmount,
        familyIdx = fIdx,
        sideSign = sideSign,
        stackDepth = clampedDepth,
        backCardShade = backShade,
        visible = onScreen,
      )
    }
  }

  // Zero-fade solid-body morph between Compact Decks (p=0) and Full-Height 2x4 Family Pages (p=1):
  // - Cards lift (yT=p), then deal horizontally (xT=ss((p-0.25)/0.70)), then grow (sT=ss((p-0.40)/0.60)) at alpha=1f throughout!
  // - Selected family: offscreen cards deal in solidly from their true offscreen strip positions ((presetIdx - selectedIdx) * OPEN_STEP_DP) with zero fade-from-nowhere.
  // - Unselected family collapse (e.g., Blues -> Metals): all 8 Blue cards fold solidly back into their compact deck at alpha=1f (back cards tuck behind depth 0..2), while Metals glides in rigidly from 1.35 * pagePitchDp!
  fun computeGalleryPoseForCard(
    presetIdx: Int,
    compactPose: StackedCardPose,
    span: FamilySpan,
    geometry: ExpandedGridGeometry,
    expandedPagePos: Float,
    expandProgress: Float,
    selectedIdx: Int,
    selectedFamilyIdx: Int,
    familyFrontIdx: Int = span.startIdx,
    timing: DealTiming = OpeningMath.deal(OpenMotion.COVER),
  ): GalleryCardPose {
    val p = expandProgress.coerceIn(0f, 1f)
    val fIdx = compactPose.familyIdx
    val compactToNativeScale = BASE_CARD_WIDTH_DP / geometry.cardWidthDp
    val compactScale = compactPose.scale * compactToNativeScale
    val compactYFromBottom = COMPACT_ANCHOR_Y_FROM_BOTTOM_DP - compactPose.yDp
    val compactRecess = 1f - compactPose.focusProx

    if (p <= 0.0005f) {
      return GalleryCardPose(
        xDp = compactPose.xDp,
        yFromBottomDp = compactYFromBottom,
        rotationDeg = compactPose.rotationDeg,
        scale = compactScale,
        zIndex = compactPose.zIndex,
        focusProx = compactPose.focusProx,
        foldAmount = compactPose.foldAmount,
        recessAlphaFactor = compactRecess,
        familyIdx = fIdx,
        sideSign = compactPose.sideSign,
        stackDepth = compactPose.stackDepth,
        backCardShade = compactPose.backCardShade,
        alpha = 1f,
        visible = compactPose.visible,
      )
    }

    val localIdx = (presetIdx - span.startIdx).coerceIn(0, 7)
    val row = localIdx / 2
    val dFamily = fIdx - expandedPagePos
    val absD = abs(dFamily)
    val slotX = geometry.slotCenterXDp(localIdx)
    val targetX = slotX + dFamily * geometry.pagePitchDp
    val targetY = geometry.slotCenterYFromBottomDp(localIdx)
    val isSelectedCard = presetIdx == selectedIdx

    if (p >= 0.9995f) {
      // At settled expanded view, native-resolution grid cells render every card (including the selected card's engraving).
      val onScreen = absD <= 1.2f && abs(targetX) < geometry.pagePitchDp * 0.95f
      return GalleryCardPose(
        xDp = targetX,
        yFromBottomDp = targetY,
        rotationDeg = 0f,
        scale = 1f,
        zIndex = 60f + row * 2f - absD * 12f,
        focusProx = if (isSelectedCard) 1f else 0.35f,
        foldAmount = 0f,
        recessAlphaFactor = 0f,
        familyIdx = fIdx,
        sideSign = 1f,
        stackDepth = 0,
        backCardShade = 0f,
        alpha = 1f,
        visible = onScreen,
      )
    }

    val activeMorphFamily = expandedPagePos.roundToInt()
    val isActiveFamily = fIdx == activeMorphFamily
    val exitT = smoothstep((p / 0.62f).coerceIn(0f, 1f))
    val xT = OpeningMath.ramp(timing.xFrom, timing.xTo, p)
    val sT = OpeningMath.ramp(timing.growFrom, timing.growTo, p)

    if (!isActiveFamily) {
      // Phase 1 (p <= 0.65): rigid compact strip slides cleanly offscreen by 1.35 * pagePitchDp (533dp clears even far-edge decks with zero pop and zero empty gap!).
      if (p <= 0.65f) {
        val sideDir = if (dFamily >= 0f) 1f else -1f
        val xDp = compactPose.xDp + sideDir * 1.35f * geometry.pagePitchDp * exitT
        val stillOnScreen = compactPose.visible && abs(xDp) < geometry.pagePitchDp * 0.90f
        return GalleryCardPose(
          xDp = xDp,
          yFromBottomDp = compactYFromBottom,
          rotationDeg = compactPose.rotationDeg,
          scale = compactScale,
          zIndex = compactPose.zIndex,
          focusProx = compactPose.focusProx,
          foldAmount = compactPose.foldAmount,
          recessAlphaFactor = compactRecess,
          familyIdx = fIdx,
          sideSign = compactPose.sideSign,
          stackDepth = compactPose.stackDepth,
          backCardShade = compactPose.backCardShade,
          alpha = 1f,
          visible = stillOnScreen,
        )
      }

      // Phase 2 (p > 0.55): already offscreen, resolve cleanly into adjacent 2x4 pages ready for horizontal swipe.
      val onScreen = absD <= 1.2f && abs(targetX) < geometry.pagePitchDp * 0.95f
      return GalleryCardPose(
        xDp = targetX,
        yFromBottomDp = targetY,
        rotationDeg = 0f,
        scale = 1f,
        zIndex = 40f + row * 2f,
        focusProx = 0.25f,
        foldAmount = 0f,
        recessAlphaFactor = 0f,
        familyIdx = fIdx,
        sideSign = 1f,
        stackDepth = 0,
        backCardShade = 0f,
        alpha = 1f,
        visible = onScreen,
      )
    }

    // Active family: all 8 cards, the selected one included, lift from the strip and deal into their slots.
    val isMorphingSelectedFamily = fIdx == selectedFamilyIdx

    val startX = if (isMorphingSelectedFamily) {
      if (compactPose.visible) compactPose.xDp else (presetIdx - selectedIdx) * OPEN_STEP_DP
    } else {
      // Unselected family (e.g. Blues collapsing back into its compact folded deck on the right): all 8 cards converge cleanly into its deck!
      compactPose.xDp.coerceIn(-330f, 330f)
    }

    val xDp = lerpF(startX, targetX, xT)
    val yFromBottom = lerpF(compactYFromBottom, targetY, p)
    val rotDeg = lerpF(compactPose.rotationDeg, 0f, xT)
    val scale = lerpF(compactScale, 1f, sT)
    val morphZ = if (!isMorphingSelectedFamily && p < 0.5f) {
      val rawDepth = foldedStackDepth(span, familyFrontIdx, presetIdx)
      60f - rawDepth
    } else {
      60f + row * 4f
    }

    val onScreen = abs(xDp) < geometry.pagePitchDp * 1.15f

    return GalleryCardPose(
      xDp = xDp,
      yFromBottomDp = yFromBottom,
      rotationDeg = rotDeg,
      scale = scale,
      zIndex = lerpF(compactPose.zIndex, morphZ, xT),
      focusProx = lerpF(compactPose.focusProx, if (isSelectedCard) 1f else 0.35f, p),
      foldAmount = lerpF(compactPose.foldAmount, 0f, xT),
      recessAlphaFactor = lerpF(compactRecess, 0f, xT),
      familyIdx = fIdx,
      sideSign = compactPose.sideSign,
      stackDepth = compactPose.stackDepth,
      backCardShade = lerpF(compactPose.backCardShade, 0f, xT),
      alpha = 1f,
      visible = onScreen,
    )
  }

  // Hold-to-Fold on the open grid. There are as many families as slots, so the page folds into one deck and the other
  // families slide in beside it, each to its own slot in reading order. q runs from the open page (0) to all decks (1).
  // Back cards stick out above a deck, which makes the space between rows look tighter than between columns. So decks do not
  // sit in the page's slots: rows spread a little and columns move in until both gaps look the same.
  private fun overviewRowPitchDp(geometry: ExpandedGridGeometry): Float = geometry.cardHeightDp + geometry.gapDp + OVERVIEW_ROW_STRETCH_DP

  private fun overviewDeckXDp(family: Int, geometry: ExpandedGridGeometry): Float {
    val gap = overviewRowPitchDp(geometry) - geometry.cardHeightDp * OVERVIEW_DECK_SCALE - OVERVIEW_DECK_PEEK_DP
    return (geometry.cardWidthDp * OVERVIEW_DECK_SCALE + gap) * (family % 2 - 0.5f)
  }

  private fun overviewDeckYDp(family: Int, geometry: ExpandedGridGeometry): Float =
    geometry.upperHeightDp * 0.5f - OVERVIEW_DECK_DROP_DP + overviewRowPitchDp(geometry) * (1.5f - family / 2)

  fun computeOverviewPose(open: GalleryCardPose, span: FamilySpan, geometry: ExpandedGridGeometry, openFamily: Int, q: Float, presetIdx: Int, familyFrontIdx: Int, liftOf: (layer: Int) -> Float): GalleryCardPose {
    if (q <= 0.0005f) return open
    val family = open.familyIdx
    val depth = foldedStackDepth(span, familyFrontIdx, presetIdx)
    val layer = depth.coerceAtMost(2)
    // Resting decks keep one fixed shape. The one you point at grows a little, and its back cards
    // swing across behind the front one to open wider on the other side, like the small decks.
    val lift = liftOf(0)
    val spread = if (layer == 0) lift else liftOf(layer)
    val isOpenFamily = family == openFamily
    val side = if (family % 2 == 0) -1f else 1f
    val deckScale = (OVERVIEW_DECK_SCALE + OVERVIEW_DECK_GROWTH * lift) * (1f - 0.05f * layer)
    val deckX = overviewDeckXDp(family, geometry) + side * when (layer) { 1 -> 5f - 13f * spread; 2 -> -4.5f + 11.5f * spread; else -> 0f }
    val deckY = overviewDeckYDp(family, geometry) + when (layer) { 1 -> 7f + 1.5f * spread; 2 -> 10f + 1.5f * spread; else -> 0f } +
      // It grows upward, so its front card stays on the same line as its neighbour's.
      geometry.cardHeightDp * 0.5f * OVERVIEW_DECK_GROWTH * lift
    val deckRotation = side * when (layer) { 1 -> 4.5f - 11f * spread; 2 -> -4f + 10f * spread; else -> 0f }
    val fromX = if (isOpenFamily) open.xDp else deckX + (if (family > openFamily) 1f else -1f) * geometry.pagePitchDp * 1.1f

    return open.copy(
      xDp = lerpF(fromX, deckX, q),
      yFromBottomDp = if (isOpenFamily) lerpF(open.yFromBottomDp, deckY, q) else deckY,
      rotationDeg = if (isOpenFamily) deckRotation * q else deckRotation,
      scale = if (isOpenFamily) lerpF(1f, deckScale, q) else deckScale,
      stackDepth = layer,
      backCardShade = 0.09f * layer * q,
      visible = depth <= 2 || (isOpenFamily && q < 0.985f),
    )
  }

  // Columns run 0..1 and rows 0..3 across the centres of the slots.
  fun overviewPointAt(xDp: Float, yFromBottomDp: Float, geometry: ExpandedGridGeometry): Offset {
    val left = overviewDeckXDp(0, geometry)
    val top = overviewDeckYDp(0, geometry)
    return Offset(
      x = ((xDp - left) / (overviewDeckXDp(1, geometry) - left)).coerceIn(0f, 1f),
      y = ((top - yFromBottomDp) / (top - overviewDeckYDp(2, geometry))).coerceIn(0f, 3f),
    )
  }

  // The deck already pointed at keeps a little extra room, so a finger resting on a border does not flicker between two.
  fun familyAtPoint(point: Offset, familyCount: Int, current: Int = -1): Int {
    if (current >= 0 && abs(point.x - current % 2) < 0.58f && abs(point.y - current / 2) < 0.58f) return current
    return (point.y.roundToInt() * 2 + point.x.roundToInt()).coerceIn(0, familyCount - 1)
  }

  fun computeRailPositionsDp(presets: List<CardPreset>): FloatArray {
    // Evenly spaced, so every tick the needle rests on has the same room on both sides. Family marks stand out by height.
    return FloatArray(presets.size) { it * RAIL_PRESET_STEP_DP }
  }

  fun railDpForContinuousIndex(railPosDp: FloatArray, u: Float): Float {
    if (railPosDp.size <= 1) return 0f
    val clamped = u.coerceIn(0f, railPosDp.lastIndex.toFloat())
    val lo = floor(clamped).toInt().coerceIn(0, railPosDp.lastIndex)
    val hi = (lo + 1).coerceAtMost(railPosDp.lastIndex)
    val t = clamped - lo
    return railPosDp[lo] + (railPosDp[hi] - railPosDp[lo]) * t
  }

  fun continuousIndexForRailDp(railPosDp: FloatArray, dp: Float): Float {
    if (railPosDp.size <= 1) return 0f
    if (dp <= railPosDp.first()) return 0f
    if (dp >= railPosDp.last()) return railPosDp.lastIndex.toFloat()
    for (i in 0 until railPosDp.lastIndex) {
      val a = railPosDp[i]
      val b = railPosDp[i + 1]
      if (dp <= b) {
        val span = (b - a).coerceAtLeast(1e-4f)
        return i + ((dp - a) / span).coerceIn(0f, 1f)
      }
    }
    return railPosDp.lastIndex.toFloat()
  }

  fun computeFamilyLabelX(spans: List<FamilySpan>, smoothedFamilyIdx: Float, pitchDp: Float = LABEL_PITCH_DP): FloatArray {
    if (spans.isEmpty()) return FloatArray(0)
    return FloatArray(spans.size) { f ->
      (f - smoothedFamilyIdx) * pitchDp
    }
  }
}

/** What is printed on the chosen card in the grid while the card is still being written, blanks and all. Drawn anew whenever [of] changes. */
internal class DraftPrint(val of: Any, val face: @Composable () -> Unit)

@Composable
internal fun PresetStudioStage(
  demoCard: CardRecord,
  draftFace: DraftPrint? = null,
  isMasked: Boolean,
  isActive: Boolean,
  selectedPresetId: String?,
  selectedSpec: CardSurfaceSpec,
  isEdited: Boolean,
  expandProgressProvider: () -> Float,
  stageWidthDp: Float,
  expandedStageHeightDp: Float,
  expandedPagePos: Animatable<Float, AnimationVector1D>,
  stageBoundsHolder: PresetStageBoundsHolder,
  openMotionProvider: () -> OpenMotion,
  lightMixProvider: () -> Float,
  dockSurfaceProvider: () -> Color,
  stageGlowProvider: () -> Color,
  onStageProvider: () -> Color,
  onStageMutedProvider: () -> Color,
  tiltProvider: () -> Offset,
  haptics: CardNestHaptics,
  onGestureActiveChange: (Boolean) -> Unit,
  onExpandDragDeltaPx: (Float) -> Unit,
  onExpandDragEndPx: (Float) -> Unit,
  onExpandDragCancel: (Boolean) -> Unit,
  onCollapseExpand: () -> Unit,
  onSelectPreset: (CardPreset) -> Unit,
  onRestoreLook: () -> Unit,
  onResetPreset: () -> Unit,
) {
  val presets = CardPresets.deckOrder
  val spans = remember(presets) { StackedDeckMath.computeFamilySpans(presets) }
  val railPosDp = remember(presets) { StackedDeckMath.computeRailPositionsDp(presets) }
  val familyStartSet = remember(spans) { spans.map { it.startIdx }.toSet() }

  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
  val viewConfig = LocalViewConfiguration.current
  val textMeasurer = rememberTextMeasurer()

  val selectedIdx = remember(selectedPresetId, presets) {
    presets.indexOfFirst { it.id == selectedPresetId }.coerceAtLeast(0)
  }
  val selectedFamilyIdx = remember(selectedIdx, spans) {
    StackedDeckMath.familyIndexForPreset(spans, selectedIdx)
  }

  val lastUsedInFamily = remember(spans) { IntArray(spans.size) { spans[it].startIdx } }
  LaunchedEffect(selectedIdx, selectedFamilyIdx) {
    if (selectedFamilyIdx in lastUsedInFamily.indices) {
      lastUsedInFamily[selectedFamilyIdx] = selectedIdx
    }
  }

  val isExpanded by remember { derivedStateOf { expandProgressProvider() >= 0.5f } }
  val isMorphing by remember { derivedStateOf { expandProgressProvider().let { it > 0.001f && it < 0.9995f } } }
  val isMorphingOrExpanded by remember { derivedStateOf { expandProgressProvider() > 0.001f } }
  val isExpandUnderFull by remember { derivedStateOf { expandProgressProvider() < 0.999f } }
  val isPageSettled by remember {
    derivedStateOf { expandProgressProvider() >= 0.9995f && abs(expandedPagePos.value - expandedPagePos.value.roundToInt()) < 0.001f }
  }

  val scrollIndex = remember { Animatable(selectedIdx.toFloat()) }
  val holdFoldProgress = remember { Animatable(0f) }
  // Smooth 1:1 hard-clamped Hold-to-Fold position across 0..lastFamily (zero sticky latching, zero empty dead space).
  val holdFoldPos = remember { Animatable(selectedFamilyIdx.toFloat()) }
  // Persistent per-family front card identity: never flips based on which side of center a family rests on.
  val familyFronts = remember(spans) { StackedDeckMath.defaultFamilyFronts(spans, selectedIdx) }
  val familyFrontsRev = remember { mutableIntStateOf(0) }
  val isHoldFolded = remember { mutableStateOf(false) }
  val isHoldFoldActive by remember { derivedStateOf { isHoldFolded.value || holdFoldProgress.value > 0.01f } }
  val holdFoldCenterFamily by remember(spans) { derivedStateOf { holdFoldPos.value.roundToInt().coerceIn(0, spans.lastIndex) } }
  val holdFoldSettleJob = remember { mutableStateOf<Job?>(null) }

  fun syncOpenFamilyFronts(u: Float) {
    if (holdFoldProgress.value > 0.001f || isHoldFolded.value) return
    var changed = false
    for (f in spans.indices) {
      val s = spans[f]
      if (StackedDeckMath.opennessForFamily(s, u) >= 0.9f) {
        val nextFront = u.roundToInt().coerceIn(s.startIdx, s.endIdx)
        if (familyFronts[f] != nextFront) {
          familyFronts[f] = nextFront
          changed = true
        }
      }
    }
    if (changed) familyFrontsRev.intValue++
  }

  LaunchedEffect(selectedIdx, selectedFamilyIdx) {
    snapshotFlow { isExpanded }.collect { expanded ->
      if (selectedFamilyIdx in familyFronts.indices && (expanded || holdFoldProgress.value <= 0.001f)) {
        if (familyFronts[selectedFamilyIdx] != selectedIdx) {
          familyFronts[selectedFamilyIdx] = selectedIdx
          familyFrontsRev.intValue++
        }
      }
    }
  }

  val activeGestureOwner = stageBoundsHolder.gestureOwner

  // Hold-to-Fold on the open grid: 0 = one family's page, 1 = every family as a deck.
  val overviewProgress = remember { Animatable(0f) }
  val overviewPos = remember { Animatable(selectedFamilyIdx.toFloat()) }
  val overviewTarget = remember { mutableStateOf<Int?>(null) }
  val overviewJob = remember { mutableStateOf<Job?>(null) }
  // Kept as two plain switches, so the stacking order is not worked out again on every frame of the fold.
  val isFoldingPage by remember { derivedStateOf { overviewProgress.value > 0.0005f } }
  val isPageFolded by remember { derivedStateOf { overviewProgress.value > 0.98f } }
  val deckLights = remember(spans) { DeckLights(spans.size) }
  LaunchedEffect(deckLights, isFoldingPage) { if (isFoldingPage) deckLights.run() }
  val isDragging = remember { mutableStateOf(false) }
  val isFastDragging = remember { mutableStateOf(false) }
  val flightTargetIdx = remember { mutableStateOf<Int?>(null) }
  // Compose stops a float spring 1% early by default. On these ranges that is a visible jump on the last frame.
  val settleSpec = remember { spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = 0.002f) }
  val pageSpring = remember { spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f, visibilityThreshold = 0.0005f) }
  val foldSpring = remember { spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = 0.001f) }
  // Opening a deck and centering it share one spring, so they start together and land together.
  val unfoldSpring = remember { spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 300f, visibilityThreshold = 0.001f) }
  val releaseOffset = remember { ReleaseOffset() }

  // Followed outside composition: starting to open the grid must not rebuild the stage on its first frame.
  val latestSelectedIdx by rememberUpdatedState(selectedIdx)
  val latestSelectedFamilyIdx by rememberUpdatedState(selectedFamilyIdx)
  LaunchedEffect(Unit) {
    snapshotFlow { isMorphingOrExpanded }.collectLatest { isOpening ->
      if (isOpening) {
        isHoldFolded.value = false
        if (holdFoldProgress.value > 0.001f && holdFoldSettleJob.value?.isActive != true) {
          scope.launch { holdFoldProgress.animateTo(0f, unfoldSpring) }
        }
        val currentFam = StackedDeckMath.familyIndexForPreset(spans, scrollIndex.value.roundToInt().coerceIn(0, presets.lastIndex))
        expandedPagePos.snapTo(currentFam.toFloat())
      } else {
        expandedPagePos.snapTo(latestSelectedFamilyIdx.toFloat())
        if (abs(scrollIndex.value - latestSelectedIdx) > 0.01f) {
          scrollIndex.snapTo(latestSelectedIdx.toFloat())
        }
      }
    }
  }

  val builtCards = remember(presets) { mutableStateSetOf<Int>() }
  val isPageCentered by remember {
    derivedStateOf { abs(expandedPagePos.value - expandedPagePos.value.roundToInt()) < 0.01f }
  }
  val cardsInView by remember(presets, spans) {
    derivedStateOf {
      val set = LinkedHashSet<Int>(28)
      val centerFam = expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex)
      if (isFoldingPage) {
        familyFrontsRev.intValue
        for (f in spans.indices) {
          val s = spans[f]
          // They fly in from far outside the screen, so they can join a few cards per frame instead of all on the first.
          val distance = abs(f - centerFam)
          if (distance > 1 && overviewProgress.value < 0.018f * distance && builtCards.size == presets.size) continue
          for (i in s.startIdx..s.endIdx) if (StackedDeckMath.foldedStackDepth(s, familyFronts[f], i) <= 2) set.add(i)
        }
      }
      if (isMorphingOrExpanded) {
        // While folding, the other families show only the top of their decks, which are in already. While the grid opens or
        // closes, the neighbouring pages are off screen.
        val reach = if (isFoldingPage || (isMorphing && isPageCentered)) 0 else 1
        for (f in (centerFam - reach).coerceAtLeast(0)..(centerFam + reach).coerceAtMost(spans.lastIndex)) {
          for (i in spans[f].startIdx..spans[f].endIdx) set.add(i)
        }
      }
      if (isExpandUnderFull) {
        // familyFronts is a plain array, so reading this is what makes the list follow it.
        familyFrontsRev.intValue
        if (isHoldFoldActive) {
          val foldFam = holdFoldCenterFamily
          for (f in (foldFam - 3).coerceAtLeast(0)..(foldFam + 3).coerceAtMost(spans.lastIndex)) {
            val s = spans[f]
            val front = familyFronts[f].coerceIn(s.startIdx, s.endIdx)
            for (i in s.startIdx..s.endIdx) {
              if (StackedDeckMath.foldedStackDepth(s, front, i) <= 2) set.add(i)
            }
          }
        }
        val centerIdx = scrollIndex.value.roundToInt().coerceIn(0, presets.lastIndex)
        for (i in (centerIdx - 4).coerceAtLeast(0)..(centerIdx + 4).coerceAtMost(presets.lastIndex)) {
          set.add(i)
        }
        val compactFam = StackedDeckMath.familyIndexForPreset(spans, centerIdx)
        for (f in (compactFam - 2).coerceAtLeast(0)..(compactFam + 2).coerceAtMost(spans.lastIndex)) {
          val s = spans[f]
          val front = familyFronts[f].coerceIn(s.startIdx, s.endIdx)
          for (i in s.startIdx..s.endIdx) {
            if (StackedDeckMath.foldedStackDepth(s, front, i) <= 2) set.add(i)
          }
        }
      }
      // A list, not an array: equal contents must compare equal, or every scroll frame recomposes the strip.
      set.toList()
    }
  }

  // One switch per card, so a card is only disturbed when it enters or leaves.
  val cardVisibility = remember(presets) { Snapshot.withoutReadObservation { cardsInView.let { inView -> Array(presets.size) { mutableStateOf(it in inView) } } } }

  // Building a card is the slow part, and a fast swipe used to build a row of them mid-flight. Built cards are kept and
  // simply not placed when out of view, and the rest are built one at a time while nothing moves.
  LaunchedEffect(presets) {
    val visibleFlags = BooleanArray(presets.size)
    snapshotFlow { cardsInView }.collect { inView ->
      builtCards.addAll(inView)
      visibleFlags.fill(false)
      for (idx in inView) visibleFlags[idx] = true
      for (i in cardVisibility.indices) {
        val next = visibleFlags[i]
        if (cardVisibility[i].value != next) cardVisibility[i].value = next
      }
    }
  }
  LaunchedEffect(presets) {
    delay(700L)
    for (i in presets.indices.sortedBy { abs(it - selectedIdx) }) {
      if (i in builtCards) continue
      snapshotFlow { activeGestureOwner.value == null && !scrollIndex.isRunning && !expandedPagePos.isRunning && expandProgressProvider().let { it <= 0f || it >= 1f } }.first { it }
      builtCards.add(i)
      delay(24L)
    }
  }

  val isInTravel by remember {
    derivedStateOf {
      if (isExpanded || isHoldFolded.value) {
        false
      } else {
        val target = flightTargetIdx.value
        val flyingFar = target != null && abs(scrollIndex.value - target) > 0.65f
        isFastDragging.value || flyingFar
      }
    }
  }
  val travelSuppression = remember { Animatable(0f) }
  LaunchedEffect(isInTravel) {
    travelSuppression.animateTo(
      targetValue = if (isInTravel) 1f else 0f,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = if (isInTravel) 480f else 260f,
      ),
    )
  }

  val labelGlide = remember(spans) { LabelGlide(StackedDeckMath.compactLabelPositionForScroll(spans, scrollIndex.value)) }
  fun shownLabelPosition(): Float {
    val p = expandProgressProvider().coerceIn(0f, 1f)
    return labelGlide.position + (expandedPagePos.value - labelGlide.position) * p
  }
  val labelPath = remember(spans) { LabelPath(spans) }
  fun labelTarget(): Float = labelPath.labelAt(scrollIndex.value, isDragging.value, flightTargetIdx.value)
  LaunchedEffect(labelGlide) {
    labelGlide.run(target = ::labelTarget, shown = ::shownLabelPosition, isHeld = { isDragging.value }) { seconds ->
      labelPath.follow(scrollIndex.value, isDragging.value, seconds)
    }
  }

  // Touching the row catches it. The names carry on from where they were.
  fun catchFlight(onRail: Boolean) {
    labelPath.grab(scrollIndex.value, labelTarget(), onRail)
    flightTargetIdx.value = null
    isDragging.value = true
  }

  val pressedDeckFamily = remember { mutableStateOf<Int?>(null) }
  val pressedCardIdx = remember { mutableStateOf<Int?>(null) }
  val deckPressProgress = remember { Animatable(0f) }
  val deckPressSpec = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 850f) }

  val currentSelectedIdx by rememberUpdatedState(selectedIdx)
  val currentIsEdited by rememberUpdatedState(isEdited)
  val currentOnSelect by rememberUpdatedState(onSelectPreset)
  val currentOnRestore by rememberUpdatedState(onRestoreLook)
  val currentIsActive by rememberUpdatedState(isActive)
  val currentOnReset by rememberUpdatedState(onResetPreset)
  val currentOnExpandDelta by rememberUpdatedState(onExpandDragDeltaPx)
  val currentOnExpandEnd by rememberUpdatedState(onExpandDragEndPx)
  val currentOnExpandCancel by rememberUpdatedState(onExpandDragCancel)
  val currentOnCollapse by rememberUpdatedState(onCollapseExpand)
  val currentOnGestureActive by rememberUpdatedState(onGestureActiveChange)

  fun launchScrollFlight(targetIdx: Int, initialVelocityPresetsPerSec: Float = 0f, startLabel: Float = labelTarget(), pull: EdgePull? = null, onArrive: () -> Unit = {}) {
    val jumpDist = abs(scrollIndex.value - targetIdx)
    labelPath.fly(scrollIndex.value, startLabel, targetIdx)
    flightTargetIdx.value = targetIdx
    scope.launch {
      try {
        val spec = when {
          jumpDist > 5f -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 175f)
          jumpDist > 1.5f -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f)
          else -> settleSpec
        }
        val velocity = initialVelocityPresetsPerSec.coerceIn(-45f, 45f)
        var hasArrived = false
        scrollIndex.animateTo(
          targetValue = targetIdx.toFloat(),
          animationSpec = spec,
          initialVelocity = pull?.release(velocity, scrollIndex.value, targetIdx.toFloat(), spec.stiffness) ?: velocity,
        ) {
          // The spring's tail is too slow to see, so the card counts as landed just before the animation ends.
          if (!hasArrived && abs(value - targetIdx) < 0.18f) {
            hasArrived = true
            onArrive()
          }
        }
        if (!hasArrived) onArrive()
      } finally {
        if (flightTargetIdx.value == targetIdx) {
          flightTargetIdx.value = null
        }
      }
    }
  }

  // A flick can still be landing after its tab was left. By then it must not replace what was picked elsewhere.
  val visit = remember(isActive) { Any() }
  val currentVisit by rememberUpdatedState(visit)
  fun landing(targetIdx: Int, tick: () -> Unit, choose: (Int) -> Unit): () -> Unit {
    val startedIn = currentVisit
    return {
      if (currentVisit === startedIn) {
        tick()
        choose(targetIdx)
      } else {
        scope.launch { scrollIndex.snapTo(currentSelectedIdx.toFloat()) }
      }
    }
  }

  // Each visit starts with the decks in their usual order, even though the tab itself is kept.
  LaunchedEffect(isActive) {
    if (isActive) return@LaunchedEffect
    delay(LEFT_TAB_RESET_MS)
    isHoldFolded.value = false
    holdFoldProgress.snapTo(0f)
    for (f in spans.indices) lastUsedInFamily[f] = spans[f].startIdx
    lastUsedInFamily[latestSelectedFamilyIdx] = latestSelectedIdx
    StackedDeckMath.defaultFamilyFronts(spans, latestSelectedIdx).copyInto(familyFronts)
    familyFrontsRev.intValue++
  }

  SideEffect { stageBoundsHolder.isGliding = { scrollIndex.isRunning || overviewProgress.isRunning || holdFoldProgress.isRunning } }

  // A card the row is still rushing toward is not chosen yet. Touching the row catches it where it is.
  fun isFlightInTheAir(): Boolean = flightTargetIdx.value.let { it != null && it != currentSelectedIdx && abs(scrollIndex.value - it) > 0.18f }

  fun startOverview(page: Int) {
    overviewJob.value?.cancel()
    if (overviewProgress.value < 0.01f) deckLights.reset()
    deckLights.pointAt(page)
    overviewTarget.value = page
    haptics.threshold()
    overviewJob.value = scope.launch {
      expandedPagePos.snapTo(page.toFloat())
      if (overviewProgress.value < 0.01f) overviewPos.snapTo(page.toFloat())
      overviewProgress.animateTo(1f, foldSpring)
    }
  }

  fun pointOverviewAt(family: Int) {
    if (overviewTarget.value == family) return
    overviewTarget.value = family
    haptics.segmentTick()
  }

  // Every deck rests in its own slot whichever page is open, so the page can change unseen once all are folded.
  fun finishOverview(family: Int) {
    val opening = overviewJob.value
    overviewJob.value = scope.launch {
      opening?.cancelAndJoin()
      deckLights.pointAt(family)
      launch { overviewPos.animateTo(family.toFloat(), unfoldSpring) }
      if (family != expandedPagePos.value.roundToInt()) {
        overviewProgress.animateTo(1f, foldSpring)
        expandedPagePos.snapTo(family.toFloat())
      }
      overviewTarget.value = null
      overviewProgress.animateTo(0f, unfoldSpring)
    }
  }

  LaunchedEffect(Unit) {
    snapshotFlow { (expandProgressProvider() < 0.9995f || stageBoundsHolder.isHeld()) && overviewProgress.value > 0f }.collect { isClosing ->
      if (isClosing) {
        overviewJob.value?.cancel()
        overviewTarget.value = null
        overviewProgress.snapTo(0f)
      }
    }
  }

  LaunchedEffect(selectedIdx) {
    val target = selectedIdx.toFloat()
    val settlingFold = holdFoldSettleJob.value?.isActive == true
    if (!isDragging.value && !settlingFold && flightTargetIdx.value != selectedIdx && abs(scrollIndex.targetValue - target) > 0.01f) {
      if (expandProgressProvider() > 0.05f) {
        scrollIndex.snapTo(target)
      } else {
        launchScrollFlight(selectedIdx)
      }
    }
  }

  val densityScale = density.density
  val deckStepPx = with(density) { StackedDeckMath.OPEN_STEP_DP.dp.toPx() }
  val holdFoldDeckStepPx = with(density) { StackedDeckMath.HOLD_FOLD_DECK_STEP_DP.dp.toPx() }
  val holdFoldRailStepPx = with(density) { StackedDeckMath.HOLD_FOLD_RAIL_STEP_DP.dp.toPx() }
  val railDragStepPx = with(density) { StackedDeckMath.RAIL_DRAG_STEP_DP.dp.toPx() }
  val railExpandedFamilyStepPx = with(density) { StackedDeckMath.RAIL_EXPANDED_FAMILY_STEP_DP.dp.toPx() }
  val foldedDeckStepPx = with(density) { StackedDeckMath.FOLDED_DECK_STEP_DP.dp.toPx() }

  // A quick flick is let go before its card gets to the middle, so nothing has ticked for that card yet.
  fun landingTick(pull: EdgePull, lastTicked: Int, target: Int, isOnRail: Boolean = false): () -> Unit = when {
    target == lastTicked -> ({})
    pull.isNewEnd(target) -> haptics::rowEnd
    !isOnRail && presets[target].collection != presets[lastTicked].collection -> haptics::familyTick
    else -> haptics::segmentTick
  }

  // The next card or page is there almost at once, so it is felt on letting go. One further off, or an end, is felt when it
  // arrives, as it can still be caught on the way.
  fun glideToPage(page: Int, velocity: Float, isEnd: Boolean, tick: (() -> Unit)?) {
    val isFar = isEnd || abs(expandedPagePos.value - page) > 1f
    val startedIn = currentVisit
    if (!isFar) tick?.invoke()
    var pending = tick.takeIf { isFar }
    scope.launch {
      expandedPagePos.animateTo(page.toFloat(), pageSpring, velocity) {
        if (pending != null && abs(value - page) < 0.18f) {
          if (currentIsActive && currentVisit === startedIn) pending?.invoke()
          pending = null
        }
      }
    }
  }

  fun edgePull(lastIdx: Int, fingerPx: Float, contentPx: Float, reachDp: Float) =
    EdgePull(lastIdx.toFloat(), fingerPx, contentPx, reachDp * density.density, tickPx = 6f * density.density, onEdge = haptics::rowEnd)
  // As wide as the piece of the last card in view, or it dissolves in a band. Begins softly and is only gone right at the edge, or the strip seems to end before the screen does.
  val deckFadePx = with(density) { DECK_FADE.toPx() }
  val railFadePx = with(density) { 40.dp.toPx() }

  val lightTickColors = remember(presets, familyStartSet) { presetTickColors(presets, familyStartSet, useDarkInk = true) }
  val darkTickColors = remember(presets, familyStartSet) { presetTickColors(presets, familyStartSet, useDarkInk = false) }

  val labelStyle = remember {
    TextStyle(
      fontFamily = CardFonts.appUi,
      fontWeight = FontWeight.Medium,
      fontSize = 13.5.sp,
      letterSpacing = 0.01.em,
    )
  }
  val labelLayouts = remember(spans, labelStyle, density) {
    spans.map { textMeasurer.measure(it.collection.label, style = labelStyle) }
  }

  val deckNameLayouts = remember(spans, density) {
    val style = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.01.em)
    spans.map { textMeasurer.measure(it.collection.label, style = style) }
  }

  val compactPoseCache = remember(presets, spans) {
    object {
      var cachedU = Float.NaN
      var cachedSuppression = Float.NaN
      var cachedFoldP = Float.NaN
      var cachedFoldAnchor = Float.NaN
      var cachedFrontsRev = -1
      val openSides = FloatArray(spans.size) { 1f }
      var cachedPoses: Array<StackedCardPose> = StackedDeckMath.computeCardPoses(presets, spans, selectedIdx.toFloat(), 0f, 0f, 0f, familyFronts)
      fun get(u: Float, suppression: Float, foldP: Float, foldAnchor: Float, frontIndices: IntArray, frontsRev: Int): Array<StackedCardPose> {
        if (u != cachedU || suppression != cachedSuppression || foldP != cachedFoldP || foldAnchor != cachedFoldAnchor || frontsRev != cachedFrontsRev) {
          cachedU = u
          cachedSuppression = suppression
          cachedFoldP = foldP
          cachedFoldAnchor = foldAnchor
          cachedFrontsRev = frontsRev
          StackedDeckMath.chooseOpenSides(openSides, foldAnchor)
          cachedPoses = StackedDeckMath.computeCardPoses(presets, spans, u, suppression, foldP, foldAnchor, frontIndices, openSides)
        }
        return cachedPoses
      }
    }
  }
  fun currentCompactPoses(): Array<StackedCardPose> {
    val poses = compactPoseCache.get(scrollIndex.value, travelSuppression.value, holdFoldProgress.value, holdFoldPos.value, familyFronts, familyFrontsRev.intValue)
    return releaseOffset.apply(poses)
  }

  val compactCenterIdx by remember(presets) {
    derivedStateOf { scrollIndex.value.roundToInt().coerceIn(0, presets.lastIndex) }
  }
  LaunchedEffect(compactCenterIdx) {
    syncOpenFamilyFronts(scrollIndex.value)
  }
  val expandedCenterFamily by remember(spans) {
    derivedStateOf { expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex) }
  }

  val stageSemantics = Modifier.semantics {
    val editedSuffix = if (isEdited) ", customized" else ""
    val modeLabel = if (isExpanded) "Preset gallery" else "Preset decks"
    contentDescription = "$modeLabel, ${presets[selectedIdx].name}$editedSuffix, ${presets[selectedIdx].collection.label}"
    customActions = buildList {
      if (selectedIdx > 0) {
        add(
          CustomAccessibilityAction("Previous preset") {
            haptics.segmentTick()
            onSelectPreset(presets[selectedIdx - 1])
            true
          },
        )
      }
      if (selectedIdx < presets.lastIndex) {
        add(
          CustomAccessibilityAction("Next preset") {
            haptics.segmentTick()
            onSelectPreset(presets[selectedIdx + 1])
            true
          },
        )
      }
      if (selectedFamilyIdx > 0) {
        add(
          CustomAccessibilityAction("Previous family, ${spans[selectedFamilyIdx - 1].collection.label}") {
            haptics.familyTick()
            if (isExpanded) {
              val prev = (expandedPagePos.value.roundToInt() - 1).coerceAtLeast(0)
              scope.launch { expandedPagePos.animateTo(prev.toFloat(), pageSpring) }
            } else {
              onSelectPreset(presets[familyFronts[selectedFamilyIdx - 1]])
            }
            true
          },
        )
      }
      if (selectedFamilyIdx < spans.lastIndex) {
        add(
          CustomAccessibilityAction("Next family, ${spans[selectedFamilyIdx + 1].collection.label}") {
            haptics.familyTick()
            if (isExpanded) {
              val next = (expandedPagePos.value.roundToInt() + 1).coerceAtMost(spans.lastIndex)
              scope.launch { expandedPagePos.animateTo(next.toFloat(), pageSpring) }
            } else {
              onSelectPreset(presets[familyFronts[selectedFamilyIdx + 1]])
            }
            true
          },
        )
      }
      if (isEdited) {
        add(
          CustomAccessibilityAction("Reset preset") {
            haptics.confirm()
            onResetPreset()
            true
          },
        )
      }
    }
  }

  Box(Modifier.fillMaxSize()) {
    val expandedUpperHeightDp = (expandedStageHeightDp - StackedDeckMath.STAGE_RAIL_AND_CHROME_DP).coerceAtLeast(340f)
    val gridGeometry = remember(stageWidthDp, expandedUpperHeightDp) {
      ExpandedGridGeometry.compute(stageWidthDp, expandedUpperHeightDp)
    }
    val heroRefWidthDp = (stageWidthDp - 40f).coerceAtLeast(280f)
    val nativeFaceScale = gridGeometry.cardWidthDp / heroRefWidthDp
    val cardCornerRadius = (22f * nativeFaceScale).dp
    val pagePitchPx = with(density) { gridGeometry.pagePitchDp.dp.toPx() }

    // Release Hold-to-Fold: the deck starts opening from wherever the finger let go, while the row glides to center it.
    fun finishHoldFold(startFoldFam: Int, completedCleanly: Boolean, velocityFamiliesPerSec: Float, pull: EdgePull) {
      val targetFam = if (completedCleanly) {
        holdFoldPos.value.roundToInt().coerceIn(0, spans.lastIndex)
      } else {
        startFoldFam
      }
      val dest = familyFronts[targetFam].coerceIn(spans[targetFam].startIdx, spans[targetFam].endIdx)
      val releaseVelocity = pull.release(velocityFamiliesPerSec.coerceIn(-6f, 6f), holdFoldPos.value, targetFam.toFloat(), unfoldSpring.stiffness)
      holdFoldSettleJob.value?.cancel()
      flightTargetIdx.value = dest
      holdFoldSettleJob.value = scope.launch {
        try {
          val before = currentCompactPoses()
          val startU = scrollIndex.value
          val startLabel = labelGlide.position
          scrollIndex.snapTo(dest.toFloat())
          labelPath.clear()
          labelGlide.snapTo(targetFam.toFloat())
          isHoldFolded.value = false
          val after = compactPoseCache.get(dest.toFloat(), travelSuppression.value, holdFoldProgress.value, holdFoldPos.value, familyFronts, familyFrontsRev.intValue)
          val unfolded = 1f - holdFoldProgress.value.coerceIn(0f, 1f)
          releaseOffset.capture(
            before = before,
            after = after,
            railJumpDp = (StackedDeckMath.railDpForContinuousIndex(railPosDp, dest.toFloat()) - StackedDeckMath.railDpForContinuousIndex(railPosDp, startU)) * unfolded,
            labelJumpFamilies = (startLabel - targetFam) * unfolded,
          )

          // Already felt when the finger crossed onto this deck.
          if (dest != currentSelectedIdx) currentOnSelect(presets[dest])

          coroutineScope {
            launch { holdFoldProgress.animateTo(0f, unfoldSpring) }
            launch { holdFoldPos.animateTo(targetFam.toFloat(), unfoldSpring, initialVelocity = releaseVelocity) }
            launch { releaseOffset.settle(unfoldSpring) }
          }
        } finally {
          if (flightTargetIdx.value == dest) flightTargetIdx.value = null
        }
        syncOpenFamilyFronts(scrollIndex.value)
      }
    }

    fun evaluateGalleryPosesForHitTest(): Array<GalleryCardPose> {
      val p = expandProgressProvider()
      val compactPoses = currentCompactPoses()
      val selFam = StackedDeckMath.familyIndexForPreset(spans, currentSelectedIdx)
      return Array(presets.size) { i ->
        val cp = compactPoses[i]
        StackedDeckMath.computeGalleryPoseForCard(
          presetIdx = i,
          compactPose = cp,
          span = spans[cp.familyIdx],
          geometry = gridGeometry,
          expandedPagePos = expandedPagePos.value,
          expandProgress = p,
          selectedIdx = currentSelectedIdx,
          selectedFamilyIdx = selFam,
          familyFrontIdx = familyFronts[cp.familyIdx],
        )
      }
    }

    fun isGridAtRest(): Boolean = expandProgressProvider() >= 0.9995f && abs(expandedPagePos.value - expandedPagePos.value.roundToInt()) < 0.02f

    val stageGestureModifier = Modifier
      .fillMaxWidth()
      .then(stageSemantics)
      .pointerInput(presets, spans, gridGeometry, deckStepPx, pagePitchPx, holdFoldDeckStepPx, densityScale, dirSign) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          if (activeGestureOwner.value != null) return@awaitEachGesture
          val ownerToken = Any()
          activeGestureOwner.value = ownerToken
          currentOnGestureActive(true)

          val expandedAtStart = isExpanded
          val isCaughtMoving = StackedDeckMath.isGridMoving(expandProgressProvider())
          val velocityTracker = VelocityTracker()
          velocityTracker.addPointerInputChange(down)
          var horizontalMoved = false
          var verticalMorphMode = false
          var holdFoldMode = false
          var overviewMode = false
          val canMorph = overviewProgress.value < 0.02f
          var completedCleanly = false
          var cancelledByOtherAxis = false
          var lastMoveUptimeMillis = down.uptimeMillis
          var releaseUptimeMillis = down.uptimeMillis
          var prevSampleMillis = down.uptimeMillis
          val caughtFlight = !expandedAtStart && isFlightInTheAir()
          var holdFoldJob: Job? = null
          val startSelectedIdx = currentSelectedIdx.coerceIn(0, presets.lastIndex)
          var lastDispatchedIdx = currentSelectedIdx
          var lastCenterIdx = scrollIndex.value.roundToInt().coerceIn(0, presets.lastIndex)
          val rowPull = edgePull(presets.lastIndex, deckStepPx, deckStepPx, reachDp = 56f)
          val pagePull = edgePull(spans.lastIndex, pagePitchPx, pagePitchPx, reachDp = 64f)
          val foldPull = edgePull(spans.lastIndex, holdFoldDeckStepPx, foldedDeckStepPx, reachDp = 40f)
          var rawCompactU = rowPull.raw(scrollIndex.value)
          val startPageIdx = expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex)
          var rawPagePos = pagePull.raw(expandedPagePos.value)
          var lastPageIdx = startPageIdx
          val startFoldFam = StackedDeckMath.familyIndexForPreset(spans, lastCenterIdx)
          var rawFoldFamPos = startFoldFam.toFloat()
          var lastFoldTickFam = startFoldFam
          val startX = down.position.x
          val startY = down.position.y
          var prevScreenY = stageBoundsHolder.stageTopInRootY + down.position.y
          val screenVelocityTracker = VelocityTracker()
          screenVelocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, prevScreenY))
          val trackWidth = size.width.toFloat().coerceAtLeast(1f)
          val trackHeight = size.height.toFloat().coerceAtLeast(1f)

          fun choose(idx: Int) {
            if (idx == lastDispatchedIdx) return
            lastDispatchedIdx = idx
            currentOnSelect(presets[idx])
          }
          var isPointingAtDecks = false
          val swipe = SwipeSelection(scope, fastPresetsPerSec = 5.0f, isFast = isFastDragging, isActive = { activeGestureOwner.value === ownerToken }, choose = ::choose)

          val downTapXDp = ((startX - trackWidth * 0.5f) / densityScale) * dirSign
          val downTapYFromBottomDp = (trackHeight - startY) / densityScale
          val downHit = if (canMorph) hitTestGalleryCard(evaluateGalleryPosesForHitTest(), spans, familyFronts, gridGeometry, downTapXDp, downTapYFromBottomDp) else null

          if (!expandedAtStart) {
            val landedOnFoldedFamily = downHit?.takeIf { it.isFoldedDeck }?.familyIdx
            if (landedOnFoldedFamily != null) {
              pressedDeckFamily.value = landedOnFoldedFamily
              scope.launch { deckPressProgress.animateTo(1f, deckPressSpec) }
            } else if (downHit != null && !caughtFlight) {
              pressedCardIdx.value = downHit.presetIdx
            }
            catchFlight(onRail = false)
            isFastDragging.value = false
            scope.launch { scrollIndex.stop() }

            holdFoldJob = scope.launch {
              delay(StackedDeckMath.HOLD_FOLD_DELAY_MS)
              if (activeGestureOwner.value === ownerToken && !horizontalMoved && !verticalMorphMode) {
                holdFoldMode = true
                pressedCardIdx.value = null
                syncOpenFamilyFronts(scrollIndex.value)
                isHoldFolded.value = true
                rawFoldFamPos = foldPull.raw(if (holdFoldProgress.value > 0.05f) holdFoldPos.value else startFoldFam.toFloat())
                lastFoldTickFam = startFoldFam
                holdFoldPos.snapTo(foldPull.shown(rawFoldFamPos))
                if (pressedDeckFamily.value != null) {
                  pressedDeckFamily.value = null
                  scope.launch { deckPressProgress.animateTo(0f, deckPressSpec) }
                }
                haptics.threshold()
                scope.launch { holdFoldProgress.animateTo(1f, foldSpring) }
              }
            }
          } else {
            if (downHit != null) {
              pressedCardIdx.value = downHit.presetIdx
            }
            isDragging.value = true
            scope.launch { expandedPagePos.stop() }

            holdFoldJob = scope.launch {
              delay(StackedDeckMath.HOLD_FOLD_DELAY_MS)
              if (activeGestureOwner.value === ownerToken && !horizontalMoved && !verticalMorphMode && isGridAtRest()) {
                overviewMode = true
                pressedCardIdx.value = null
                startOverview(startPageIdx)
              }
            }
          }

          try {
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                if (!change.isConsumed) {
                  velocityTracker.addPointerInputChange(change)
                  val upScreenY = stageBoundsHolder.stageTopInRootY + change.position.y
                  screenVelocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, upScreenY))
                  releaseUptimeMillis = change.uptimeMillis
                  completedCleanly = true
                }
                break
              }
              if (change.isConsumed) break

              val dx = change.position.x - change.previousPosition.x
              val curScreenY = stageBoundsHolder.stageTopInRootY + change.position.y
              val dyScreen = curScreenY - prevScreenY
              prevScreenY = curScreenY

              if (overviewMode) {
                // The finger rests on some slot already, so a deck is only picked once it moves.
                val travelled = (change.position - down.position).getDistance()
                if (travelled > viewConfig.touchSlop * 1.5f || isPointingAtDecks) {
                  val xDp = ((change.position.x - trackWidth * 0.5f) / densityScale) * dirSign
                  val yFromBottomDp = (trackHeight - change.position.y) / densityScale
                  val point = StackedDeckMath.overviewPointAt(xDp, yFromBottomDp, gridGeometry)
                  deckLights.moveTo(point)
                  isPointingAtDecks = true
                  val family = deckLights.pointed
                  if (family != overviewTarget.value) {
                    pointOverviewAt(family)
                    scope.launch { overviewPos.animateTo(family.toFloat(), foldSpring) }
                  }
                }
                change.consume()
                continue
              }

              if (holdFoldMode) {
                velocityTracker.addPointerInputChange(change)
                if (abs(dx) > 0.5f) lastMoveUptimeMillis = change.uptimeMillis
                rawFoldFamPos -= (dx * dirSign) / holdFoldDeckStepPx
                val shownFoldPos = foldPull.drag(rawFoldFamPos)
                scope.launch { holdFoldPos.snapTo(shownFoldPos) }
                val crossedFam = rawFoldFamPos.roundToInt().coerceIn(0, spans.lastIndex)
                if (crossedFam != lastFoldTickFam) {
                  lastFoldTickFam = crossedFam
                  haptics.segmentTick()
                }
                change.consume()
                continue
              }

              if (!horizontalMoved && !verticalMorphMode) {
                val totalDx = abs(change.position.x - startX)
                val dyFromStart = change.position.y - startY
                val totalDy = abs(dyFromStart)
                val capturedVerticalMorph =
                  ((expandedAtStart || isCaughtMoving) && StackedDeckMath.shouldCaptureVerticalCollapse(totalDx, dyFromStart, viewConfig.touchSlop)) ||
                    ((!expandedAtStart || isCaughtMoving) && StackedDeckMath.shouldCaptureVerticalExpand(totalDx, dyFromStart, viewConfig.touchSlop))

                if (capturedVerticalMorph && canMorph) {
                  holdFoldJob?.cancel()
                  pressedCardIdx.value = null
                  verticalMorphMode = true
                  if (caughtFlight) choose(lastCenterIdx)
                  if (expandedAtStart) {
                    val page = expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex).toFloat()
                    scope.launch { expandedPagePos.animateTo(page, pageSpring, initialVelocity = 0f) }
                  }
                  if (pressedDeckFamily.value != null) {
                    scope.launch {
                      deckPressProgress.animateTo(0f, deckPressSpec)
                      pressedDeckFamily.value = null
                    }
                  }
                } else if (totalDy >= viewConfig.touchSlop && totalDy >= totalDx) {
                  holdFoldJob?.cancel()
                  cancelledByOtherAxis = true
                  break
                } else if (totalDx >= viewConfig.touchSlop && totalDx > totalDy) {
                  holdFoldJob?.cancel()
                  pressedCardIdx.value = null
                  horizontalMoved = true
                  if (pressedDeckFamily.value != null) {
                    scope.launch {
                      deckPressProgress.animateTo(0f, deckPressSpec)
                      pressedDeckFamily.value = null
                    }
                  }
                }
              }

              if (verticalMorphMode) {
                screenVelocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
                currentOnExpandDelta(dyScreen)
                change.consume()
              } else if (horizontalMoved) {
                velocityTracker.addPointerInputChange(change)
                if (abs(dx) > 0.5f) {
                  lastMoveUptimeMillis = change.uptimeMillis
                }

                if (expandedAtStart) {
                  rawPagePos -= (dx * dirSign) / pagePitchPx
                  val maxPage = spans.lastIndex.toFloat()
                  val elasticPage = pagePull.drag(rawPagePos)
                  scope.launch { expandedPagePos.snapTo(elasticPage) }
                  val nextPage = elasticPage.coerceIn(0f, maxPage).roundToInt()
                  if (nextPage != lastPageIdx) {
                    lastPageIdx = nextPage
                    haptics.familyTick()
                  }
                } else {
                  val dtSec = ((change.uptimeMillis - prevSampleMillis).coerceAtLeast(4L)) / 1000f
                  prevSampleMillis = change.uptimeMillis
                  rawCompactU -= (dx * dirSign) / deckStepPx
                  val clamped = rowPull.drag(rawCompactU)
                  scope.launch { scrollIndex.snapTo(clamped) }

                  val nextIdx = clamped.coerceIn(0f, presets.lastIndex.toFloat()).roundToInt()
                  if (nextIdx != lastCenterIdx) {
                    val crossedFamily = presets[nextIdx].collection != presets[lastCenterIdx].collection
                    lastCenterIdx = nextIdx
                    if (crossedFamily) {
                      haptics.familyTick()
                    } else {
                      haptics.segmentTick()
                    }
                  }
                  swipe.onMove(nextIdx, presetsPerSec = abs(dx) / deckStepPx / dtSec)
                }
                change.consume()
              }
            }
          } finally {
            swipe.cancel()
            holdFoldJob?.cancel()
            if (activeGestureOwner.value === ownerToken) {
              val releaseLabel = labelTarget()
              isDragging.value = false
              isFastDragging.value = false
              pressedCardIdx.value = null
              currentOnGestureActive(false)
              if (pressedDeckFamily.value != null) {
                scope.launch {
                  deckPressProgress.animateTo(0f, deckPressSpec)
                  pressedDeckFamily.value = null
                }
              }

              if (overviewMode) {
                activeGestureOwner.value = null
                finishOverview(overviewTarget.value?.takeIf { completedCleanly } ?: startPageIdx)
              } else if (holdFoldMode) {
                val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
                val vx = if (completedCleanly && !heldStill) velocityTracker.calculateVelocity().x else 0f
                activeGestureOwner.value = null
                finishHoldFold(startFoldFam, completedCleanly, -(vx * dirSign) / holdFoldDeckStepPx, foldPull)
              } else if (verticalMorphMode) {
                activeGestureOwner.value = null
                if (completedCleanly) currentOnExpandEnd(screenVelocityTracker.calculateVelocity().y) else currentOnExpandCancel(expandedAtStart)
              } else if (expandedAtStart) {
                val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
                val vxPx = if (horizontalMoved && completedCleanly && !cancelledByOtherAxis && !heldStill) {
                  velocityTracker.calculateVelocity().x
                } else {
                  0f
                }
                val velPagesPerSec = -(vxPx * dirSign) / pagePitchPx

                if (completedCleanly && !cancelledByOtherAxis && !horizontalMoved && downHit != null) {
                  // A touch catches a page still gliding. Finish the glide, or the grid stays parked between two pages.
                  val tappedPage = StackedDeckMath.familyIndexForPreset(spans, downHit.presetIdx).toFloat()
                  if (expandedPagePos.value != tappedPage) scope.launch { expandedPagePos.animateTo(tappedPage, pageSpring) }
                  if (downHit.presetIdx != currentSelectedIdx) {
                    // Stay open on tap: the print moves to this card and the room follows its color.
                    haptics.segmentTick()
                    currentOnSelect(presets[downHit.presetIdx])
                    activeGestureOwner.value = null
                  } else {
                    // Tapping the already-selected printed card expands it cleanly back into the full hero.
                    activeGestureOwner.value = null
                    currentOnCollapse()
                  }
                } else {
                  val targetPage = if (horizontalMoved && !completedCleanly) {
                    startPageIdx
                  } else if (!completedCleanly || cancelledByOtherAxis || !horizontalMoved) {
                    expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex)
                  } else {
                    val step = when {
                      velPagesPerSec > 0.75f -> 1
                      velPagesPerSec < -0.75f -> -1
                      else -> 0
                    }
                    val rounded = expandedPagePos.value.roundToInt()
                    when {
                      step > 0 -> maxOf(startPageIdx + 1, rounded).coerceIn(0, spans.lastIndex)
                      step < 0 -> minOf(startPageIdx - 1, rounded).coerceIn(0, spans.lastIndex)
                      else -> rounded.coerceIn(0, spans.lastIndex)
                    }
                  }
                  activeGestureOwner.value = null
                  val velocity = if (horizontalMoved) pagePull.release(velPagesPerSec.coerceIn(-8f, 8f), expandedPagePos.value, targetPage.toFloat(), pageSpring.stiffness) else 0f
                  val tick = when {
                    !horizontalMoved || !completedCleanly || targetPage == lastPageIdx -> null
                    pagePull.isNewEnd(targetPage) -> haptics::rowEnd
                    else -> haptics::familyTick
                  }
                  glideToPage(targetPage, velocity, pagePull.isNewEnd(targetPage), tick)
                }
              } else {
                val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
                val releaseVxPx = if (horizontalMoved && completedCleanly && !cancelledByOtherAxis && !heldStill) velocityTracker.calculateVelocity().x else 0f
                val releaseVelocityPresetsPerSec = -(releaseVxPx * dirSign) / deckStepPx

                val isTakenAway = !completedCleanly && !cancelledByOtherAxis
                if (isTakenAway && currentIsActive && lastDispatchedIdx != startSelectedIdx) {
                  lastDispatchedIdx = startSelectedIdx
                  currentOnRestore()
                }

                val targetIdx = if (isTakenAway) {
                  // If the tab was left, the card stays as it is.
                  if (currentIsActive) startSelectedIdx else lastDispatchedIdx.coerceIn(0, presets.lastIndex)
                } else if (caughtFlight && !horizontalMoved) {
                  lastCenterIdx
                } else if (cancelledByOtherAxis) {
                  startSelectedIdx
                } else if (!horizontalMoved) {
                  downHit?.presetIdx ?: currentSelectedIdx.coerceIn(0, presets.lastIndex)
                } else {
                  val projected = if (abs(releaseVelocityPresetsPerSec) > 3.2f) {
                    scrollIndex.value + (releaseVelocityPresetsPerSec * 0.08f).coerceIn(-3.5f, 3.5f)
                  } else {
                    scrollIndex.value
                  }
                  projected.roundToInt().coerceIn(0, presets.lastIndex)
                }

                val landsLater = horizontalMoved && abs(scrollIndex.value - targetIdx) > 1f
                if (completedCleanly && !cancelledByOtherAxis && !horizontalMoved && !caughtFlight && downHit != null && targetIdx == currentSelectedIdx && currentIsEdited) {
                  haptics.confirm()
                  currentOnReset()
                } else if (!landsLater && targetIdx != lastDispatchedIdx) {
                  val crossedFamily = presets[targetIdx].collection != presets[lastDispatchedIdx].collection
                  if (!horizontalMoved) {
                    if (crossedFamily) haptics.familyTick() else haptics.segmentTick()
                  }
                  choose(targetIdx)
                }

                activeGestureOwner.value = null
                val tick = if (horizontalMoved && completedCleanly) landingTick(rowPull, lastCenterIdx, targetIdx) else ({})
                val ticksLater = landsLater || rowPull.isNewEnd(targetIdx)
                if (!ticksLater) tick()
                launchScrollFlight(targetIdx, if (horizontalMoved) releaseVelocityPresetsPerSec else 0f, releaseLabel, rowPull, if (ticksLater) landing(targetIdx, tick, ::choose) else ({}))
              }
            }
          }
        }
      }

    val minRailDp = railPosDp.firstOrNull() ?: 0f
    val maxRailDp = railPosDp.lastOrNull() ?: 0f
    val railTopInRootY = remember { mutableFloatStateOf(0f) }
    val railGestureModifier = Modifier
      .fillMaxWidth()
      .height(58.dp)
      .onGloballyPositioned { railTopInRootY.floatValue = it.positionInRoot().y }
      .then(if (isActive) Modifier.systemGestureExclusion() else Modifier)
      .pointerInput(presets, spans, railPosDp, railDragStepPx, railExpandedFamilyStepPx, holdFoldRailStepPx, densityScale, dirSign) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          if (activeGestureOwner.value != null) return@awaitEachGesture
          val ownerToken = Any()
          activeGestureOwner.value = ownerToken
          currentOnGestureActive(true)

          val expandedAtStart = isExpanded
          val isCaughtMoving = StackedDeckMath.isGridMoving(expandProgressProvider())
          val velocityTracker = VelocityTracker()
          velocityTracker.addPointerInputChange(down)
          var moved = false
          var verticalMorphMode = false
          var holdFoldMode = false
          var overviewMode = false
          val canMorph = overviewProgress.value < 0.02f
          val startPageIdx = expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex)
          var rawOverviewPos = startPageIdx.toFloat()
          var completedCleanly = false
          var cancelledByVertical = false
          var lastMoveUptimeMillis = down.uptimeMillis
          var releaseUptimeMillis = down.uptimeMillis
          var prevSampleMillis = down.uptimeMillis
          val caughtFlight = !expandedAtStart && isFlightInTheAir()
          var holdFoldJob: Job? = null
          val startSelectedIdx = currentSelectedIdx.coerceIn(0, presets.lastIndex)
          var lastDispatchedIdx = currentSelectedIdx
          var lastTickIdx = scrollIndex.value.roundToInt().coerceIn(0, presets.lastIndex)
          val rowPull = edgePull(presets.lastIndex, railDragStepPx, deckStepPx, reachDp = 56f)
          val pagePull = edgePull(spans.lastIndex, railExpandedFamilyStepPx, pagePitchPx, reachDp = 64f)
          val foldPull = edgePull(spans.lastIndex, holdFoldRailStepPx, foldedDeckStepPx, reachDp = 40f)
          var rawCompactU = rowPull.raw(scrollIndex.value)
          var rawExpandedFamily = pagePull.raw(expandedPagePos.value)
          var lastExpandedFamilyIdx = expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex)
          val startFoldFam = StackedDeckMath.familyIndexForPreset(spans, lastTickIdx)
          var rawFoldFamPos = startFoldFam.toFloat()
          var lastFoldTickFam = startFoldFam
          val startX = down.position.x
          val startY = down.position.y
          val startScreenY = railTopInRootY.floatValue + down.position.y
          var prevScreenY = startScreenY
          val screenVelocityTracker = VelocityTracker()
          screenVelocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, startScreenY))
          val trackWidth = size.width.toFloat().coerceAtLeast(1f)

          fun choose(idx: Int) {
            if (idx == lastDispatchedIdx) return
            lastDispatchedIdx = idx
            currentOnSelect(presets[idx])
          }
          val swipe = SwipeSelection(
            scope = scope,
            fastPresetsPerSec = if (expandedAtStart) 4.0f else 7.5f,
            isFast = isFastDragging,
            isActive = { activeGestureOwner.value === ownerToken },
            choose = { if (!expandedAtStart) choose(it) },
          )

          catchFlight(onRail = true)
          isFastDragging.value = false
          if (expandedAtStart) {
            scope.launch { expandedPagePos.stop() }
            holdFoldJob = scope.launch {
              delay(StackedDeckMath.HOLD_FOLD_DELAY_MS)
              if (activeGestureOwner.value === ownerToken && !moved && !verticalMorphMode && !cancelledByVertical && isGridAtRest()) {
                overviewMode = true
                startOverview(startPageIdx)
              }
            }
          } else {
            scope.launch { scrollIndex.stop() }
            holdFoldJob = scope.launch {
              delay(StackedDeckMath.HOLD_FOLD_DELAY_MS)
              if (activeGestureOwner.value === ownerToken && !moved && !verticalMorphMode && !cancelledByVertical) {
                holdFoldMode = true
                syncOpenFamilyFronts(scrollIndex.value)
                isHoldFolded.value = true
                rawFoldFamPos = foldPull.raw(if (holdFoldProgress.value > 0.05f) holdFoldPos.value else startFoldFam.toFloat())
                lastFoldTickFam = startFoldFam
                holdFoldPos.snapTo(foldPull.shown(rawFoldFamPos))
                haptics.threshold()
                scope.launch { holdFoldProgress.animateTo(1f, foldSpring) }
              }
            }
          }

          try {
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              val curScreenY = railTopInRootY.floatValue + change.position.y
              if (!change.pressed) {
                if (!change.isConsumed) {
                  velocityTracker.addPointerInputChange(change)
                  screenVelocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
                  releaseUptimeMillis = change.uptimeMillis
                  completedCleanly = true
                }
                break
              }
              if (change.isConsumed) break

              val dx = change.position.x - change.previousPosition.x
              val dyScreen = curScreenY - prevScreenY
              prevScreenY = curScreenY

              if (overviewMode) {
                if (dx != 0f) {
                  rawOverviewPos = (rawOverviewPos - (dx * dirSign) / holdFoldRailStepPx).coerceIn(0f, spans.lastIndex.toFloat())
                  scope.launch { overviewPos.snapTo(rawOverviewPos) }
                  deckLights.slideTo(rawOverviewPos)
                  pointOverviewAt(deckLights.pointed)
                }
                change.consume()
                continue
              }

              if (holdFoldMode) {
                velocityTracker.addPointerInputChange(change)
                if (abs(dx) > 0.5f) lastMoveUptimeMillis = change.uptimeMillis
                rawFoldFamPos -= (dx * dirSign) / holdFoldRailStepPx
                val shownFoldPos = foldPull.drag(rawFoldFamPos)
                scope.launch { holdFoldPos.snapTo(shownFoldPos) }
                val crossedFam = rawFoldFamPos.roundToInt().coerceIn(0, spans.lastIndex)
                if (crossedFam != lastFoldTickFam) {
                  lastFoldTickFam = crossedFam
                  haptics.segmentTick()
                }
                change.consume()
                continue
              }

              if (!moved && !verticalMorphMode) {
                val totalDx = abs(change.position.x - startX)
                val dyFromStart = curScreenY - startScreenY
                val totalDy = abs(dyFromStart)
                val validVerticalDir = isCaughtMoving || if (expandedAtStart) dyFromStart > 0f else dyFromStart < 0f
                if (canMorph && validVerticalDir && totalDy >= viewConfig.touchSlop && totalDy > totalDx * 1.15f) {
                  holdFoldJob?.cancel()
                  verticalMorphMode = true
                  if (caughtFlight) choose(lastTickIdx)
                  if (expandedAtStart) {
                    val page = expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex).toFloat()
                    scope.launch { expandedPagePos.animateTo(page, pageSpring, initialVelocity = 0f) }
                  }
                } else if (totalDy >= viewConfig.touchSlop && totalDy > totalDx) {
                  holdFoldJob?.cancel()
                  cancelledByVertical = true
                  break
                } else if (totalDx >= viewConfig.touchSlop * 0.6f && totalDx >= totalDy) {
                  holdFoldJob?.cancel()
                  moved = true
                }
              }

              if (verticalMorphMode) {
                screenVelocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
                currentOnExpandDelta(dyScreen)
                change.consume()
              } else if (moved) {
                velocityTracker.addPointerInputChange(change)
                if (abs(dx) > 0.5f) {
                  lastMoveUptimeMillis = change.uptimeMillis
                }

                val dtSec = ((change.uptimeMillis - prevSampleMillis).coerceAtLeast(4L)) / 1000f
                prevSampleMillis = change.uptimeMillis

                if (expandedAtStart) {
                  rawExpandedFamily -= (dx * dirSign) / railExpandedFamilyStepPx
                  val maxFam = spans.lastIndex.toFloat()
                  val elasticFam = pagePull.drag(rawExpandedFamily)
                  scope.launch { expandedPagePos.snapTo(elasticFam) }
                  val nextFam = elasticFam.coerceIn(0f, maxFam).roundToInt()
                  if (nextFam != lastExpandedFamilyIdx) {
                    lastExpandedFamilyIdx = nextFam
                    haptics.segmentTick()
                  }
                  swipe.onMove(nextFam, abs(dx) / railExpandedFamilyStepPx / dtSec)
                } else {
                  rawCompactU -= (dx * dirSign) / railDragStepPx
                  val elasticU = rowPull.drag(rawCompactU)
                  scope.launch { scrollIndex.snapTo(elasticU) }

                  val idx = elasticU.coerceIn(0f, presets.lastIndex.toFloat()).roundToInt()
                  if (idx != lastTickIdx) {
                    val crossedFamily = presets[idx].collection != presets[lastTickIdx].collection
                    lastTickIdx = idx
                    if (crossedFamily) {
                      haptics.segmentTick()
                    } else {
                      haptics.railTick()
                    }
                  }
                  swipe.onMove(idx, abs(dx) / railDragStepPx / dtSec)
                }
                change.consume()
              }
            }
          } finally {
            swipe.cancel()
            holdFoldJob?.cancel()
            if (activeGestureOwner.value === ownerToken) {
              val releaseLabel = labelTarget()
              isDragging.value = false
              isFastDragging.value = false
              pressedCardIdx.value = null
              currentOnGestureActive(false)

              if (overviewMode) {
                activeGestureOwner.value = null
                finishOverview(overviewTarget.value?.takeIf { completedCleanly } ?: startPageIdx)
              } else if (holdFoldMode) {
                val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
                val vx = if (completedCleanly && !heldStill) velocityTracker.calculateVelocity().x else 0f
                activeGestureOwner.value = null
                finishHoldFold(startFoldFam, completedCleanly, -(vx * dirSign) / holdFoldRailStepPx, foldPull)
              } else if (verticalMorphMode) {
                activeGestureOwner.value = null
                if (completedCleanly) currentOnExpandEnd(screenVelocityTracker.calculateVelocity().y) else currentOnExpandCancel(expandedAtStart)
              } else if (expandedAtStart) {
                val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
                val vxDpPerSec = if (moved && completedCleanly && !cancelledByVertical && !heldStill) {
                  velocityTracker.calculateVelocity().x / densityScale
                } else {
                  0f
                }
                val velFamiliesPerSec = -(vxDpPerSec * dirSign) / StackedDeckMath.RAIL_EXPANDED_FAMILY_STEP_DP

                val targetFamily = if (moved && !completedCleanly) {
                  startPageIdx
                } else if (!completedCleanly || cancelledByVertical) {
                  expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex)
                } else if (!moved) {
                  val tapOffsetDp = ((startX - trackWidth * 0.5f) / densityScale) * dirSign
                  val tappedLowerLabelRow = startY > size.height * 0.50f
                  if (tappedLowerLabelRow) {
                    val labelXs = StackedDeckMath.computeFamilyLabelX(spans, expandedPagePos.value)
                    hitTestVisibleFamilyLabel(labelXs, tapOffsetDp) ?: expandedPagePos.value.roundToInt().coerceIn(0, spans.lastIndex)
                  } else {
                    val currentU = StackedDeckMath.continuousPresetIndexForFamilyPage(spans, expandedPagePos.value, currentSelectedIdx)
                    val currentRail = StackedDeckMath.railDpForContinuousIndex(railPosDp, currentU)
                    val tappedIdx = StackedDeckMath.continuousIndexForRailDp(railPosDp, (currentRail + tapOffsetDp).coerceIn(minRailDp, maxRailDp))
                      .roundToInt()
                      .coerceIn(0, presets.lastIndex)
                    StackedDeckMath.familyIndexForPreset(spans, tappedIdx)
                  }
                } else {
                  val deltaFam = StackedDeckMath.projectExpandedRailFlickDeltaFamilies(vxDpPerSec, dirSign, heldStill)
                  (expandedPagePos.value + deltaFam).roundToInt().coerceIn(0, spans.lastIndex)
                }

                activeGestureOwner.value = null
                val velocity = if (moved) pagePull.release(velFamiliesPerSec.coerceIn(-10f, 10f), expandedPagePos.value, targetFamily.toFloat(), pageSpring.stiffness) else 0f
                val tick = when {
                  !completedCleanly || cancelledByVertical || targetFamily == lastExpandedFamilyIdx -> null
                  moved && pagePull.isNewEnd(targetFamily) -> haptics::rowEnd
                  else -> haptics::segmentTick
                }
                // A tap is answered at once, however far the page is.
                if (!moved) tick?.invoke()
                glideToPage(targetFamily, velocity, pagePull.isNewEnd(targetFamily), tick.takeIf { moved })
              } else {
                val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
                val vxDpPerSec = if (moved && completedCleanly && !cancelledByVertical && !heldStill) {
                  velocityTracker.calculateVelocity().x / densityScale
                } else {
                  0f
                }
                val releaseVelocityPresetsPerSec = -(vxDpPerSec * dirSign) / StackedDeckMath.RAIL_DRAG_STEP_DP

                val isTakenAway = !completedCleanly && !cancelledByVertical
                if (isTakenAway && currentIsActive && lastDispatchedIdx != startSelectedIdx) {
                  lastDispatchedIdx = startSelectedIdx
                  currentOnRestore()
                }

                val targetIdx = if (isTakenAway) {
                  // If the tab was left, the card stays as it is.
                  if (currentIsActive) startSelectedIdx else lastDispatchedIdx.coerceIn(0, presets.lastIndex)
                } else if (caughtFlight && !moved) {
                  lastTickIdx
                } else if (cancelledByVertical) {
                  startSelectedIdx
                } else if (!moved) {
                  val tapOffsetDp = ((startX - trackWidth * 0.5f) / densityScale) * dirSign
                  val tappedLowerLabelRow = startY > size.height * 0.50f
                  if (tappedLowerLabelRow) {
                    val labelXs = StackedDeckMath.computeFamilyLabelX(spans, labelGlide.position)
                    val hitFamily = hitTestVisibleFamilyLabel(labelXs, tapOffsetDp)
                    val currentFamily = StackedDeckMath.familyIndexForPreset(spans, lastDispatchedIdx)
                    if (hitFamily != null && hitFamily != currentFamily) {
                      lastUsedInFamily[hitFamily].coerceIn(spans[hitFamily].startIdx, spans[hitFamily].endIdx)
                    } else {
                      lastDispatchedIdx
                    }
                  } else {
                    val currentRail = StackedDeckMath.railDpForContinuousIndex(railPosDp, scrollIndex.value)
                    StackedDeckMath.continuousIndexForRailDp(railPosDp, (currentRail + tapOffsetDp).coerceIn(minRailDp, maxRailDp))
                      .roundToInt()
                      .coerceIn(0, presets.lastIndex)
                  }
                } else {
                  val deltaPresets = StackedDeckMath.projectRailFlickDeltaPresets(vxDpPerSec, dirSign, heldStill)
                  (scrollIndex.value + deltaPresets).roundToInt().coerceIn(0, presets.lastIndex)
                }

                val landsLater = moved && abs(scrollIndex.value - targetIdx) > 1f
                if (!landsLater && targetIdx != lastDispatchedIdx) {
                  if (!moved) {
                    haptics.segmentTick()
                  }
                  choose(targetIdx)
                }

                activeGestureOwner.value = null
                val tick = if (moved && completedCleanly) landingTick(rowPull, lastTickIdx, targetIdx, isOnRail = true) else ({})
                val ticksLater = landsLater || rowPull.isNewEnd(targetIdx)
                if (!ticksLater) tick()
                launchScrollFlight(targetIdx, if (moved) releaseVelocityPresetsPerSec else 0f, releaseLabel, rowPull, if (ticksLater) landing(targetIdx, tick, ::choose) else ({}))
              }
            }
          }
        }
      }

    val printMask = rememberPrintMask(demoCard, draftFace, isMasked, isActive, gridGeometry, heroRefWidthDp.dp, expandProgressProvider)
    val currentPrintMask by rememberUpdatedState(printMask)
    val areNamesShown by remember { derivedStateOf { expandProgressProvider() > 0.98f && overviewProgress.value < 0.02f } }

    val pressScales = remember(presets) { Array(presets.size) { Animatable(1f) } }
    LaunchedEffect(pressScales) {
      var last = -1
      snapshotFlow { pressedCardIdx.value }.collect { pressed ->
        val released = last
        last = pressed ?: -1
        if (released >= 0 && released != pressed) launch { pressScales[released].animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 420f, visibilityThreshold = 0.0005f)) }
        if (pressed != null) launch { pressScales[pressed].animateTo(0.962f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 900f, visibilityThreshold = 0.0005f)) }
      }
    }

    // Where every card is on this frame, worked out once and shared. Each card following the twenty or so values behind this on
    // its own cost more than drawing it.
    val galleryPoses = remember(spans, gridGeometry, densityScale, dirSign) {
      derivedStateOf {
        val p = expandProgressProvider()
        val motion = openMotionProvider()
        val compactPoses = currentCompactPoses()
        val pagePos = expandedPagePos.value
        val q = overviewProgress.value
        val openFamily = expandedCenterFamily
        val selected = currentSelectedIdx
        val selectedFamily = StackedDeckMath.familyIndexForPreset(spans, selected)
        val timing = OpeningMath.deal(motion)
        Array(presets.size) { i ->
          val compact = compactPoses[i]
          val fIdx = compact.familyIdx
          val dealt = StackedDeckMath.computeGalleryPoseForCard(
            presetIdx = i,
            compactPose = compact,
            span = spans[fIdx],
            geometry = gridGeometry,
            expandedPagePos = pagePos,
            expandProgress = p,
            selectedIdx = selected,
            selectedFamilyIdx = selectedFamily,
            familyFrontIdx = familyFronts[fIdx],
            timing = timing,
          )
          val open = if (i == selected && fIdx == openFamily) {
            stageBoundsHolder.thumbnailPose(motion, dealt, compact, gridGeometry, i - spans[fIdx].startIdx, densityScale, dirSign, p, pagesAway = fIdx - pagePos)
          } else {
            dealt
          }
          if (q <= 0f) open else StackedDeckMath.computeOverviewPose(open, spans[fIdx], gridGeometry, pagePos.roundToInt(), q, i, familyFronts[fIdx]) { layer -> deckLights.level(fIdx, layer) }
        }
      }
    }

    // Cards read everything that moves through this while placing and drawing. A tap then recomposes and redraws only the
    // cards it changes, and folding or scrolling recomposes none.
    val cellScene = remember(spans, gridGeometry, densityScale, dirSign) {
      GalleryCellScene(
        geometry = gridGeometry,
        cornerRadius = cardCornerRadius,
        densityScale = densityScale,
        dirSign = dirSign,
        expandProgress = expandProgressProvider,
        lightMix = lightMixProvider,
        dockSurface = dockSurfaceProvider,
        tilt = tiltProvider,
        isInView = { i -> cardVisibility[i].value },
        pressScale = { i -> pressScales[i].value },
        printMask = { currentPrintMask },
        isPageSettled = { isPageSettled },
        areNamesShown = { areNamesShown },
        isOnOpenPage = { family -> family == expandedCenterFamily },
        deckPress = { pose ->
          val pressed = !isExpanded && !isHoldFolded.value && pressedDeckFamily.value == pose.familyIdx && pose.foldAmount > 0.5f
          if (pressed) deckPressProgress.value * pose.foldAmount else 0f
        },
        poses = galleryPoses,
        overview = { overviewProgress.value },
        openingPrint = { i ->
          val p = expandProgressProvider()
          val motion = openMotionProvider()
          if (motion == OpenMotion.COVER || i != currentSelectedIdx || p <= 0.0005f || (p >= 0.9995f && !stageBoundsHolder.isHeld())) null else OpeningMath.thumbnailPrint(motion, p, stageBoundsHolder.isHeld())
        },
        deckName = { i ->
          familyFrontsRev.intValue
          val f = StackedDeckMath.familyIndexForPreset(spans, i)
          if (familyFronts[f] == i) deckNameLayouts[f] else null
        },
        // One authoritative, side-independent Z ordering across compact, Hold-to-Fold, and morph.
        zIndex = { i ->
          val fIdx = StackedDeckMath.familyIndexForPreset(spans, i)
          val span = spans[fIdx]
          val row = (i - span.startIdx).coerceIn(0, 7) / 2
          val onOpenPage = fIdx == expandedCenterFamily

          val isDealingSelected = isMorphing && i == currentSelectedIdx
          if (isFoldingPage) {
            // The page that is folding or dealing stays above the decks it passes, and the lit deck above its neighbours.
            (if (onOpenPage && !isPageFolded) 80f else if (fIdx == deckLights.pointed) 70f else 60f) - StackedDeckMath.foldedStackDepth(span, familyFronts[fIdx], i)
          } else if (isDealingSelected && onOpenPage) {
            // A card that fades into the dock lies under the solid ones.
            if (openMotionProvider() == OpenMotion.COVER) 130f else 1f
          } else if (isMorphingOrExpanded && fIdx != StackedDeckMath.familyIndexForPreset(spans, currentSelectedIdx) && (isExpanded || onOpenPage)) {
            // This page closes into a deck, so it is in the deck's order from the start, while no two cards touch.
            familyFrontsRev.intValue
            (if (onOpenPage) 60f else 40f) - StackedDeckMath.foldedStackDepth(span, familyFronts[fIdx], i)
          } else if (isExpanded) {
            if (onOpenPage) 60f + row * 2f else 40f + row * 2f
          } else {
            // The fronts live in a plain array, so read its revision to be told when they change.
            familyFrontsRev.intValue
            val stableDepth = StackedDeckMath.foldedStackDepth(span, familyFronts[fIdx], i)
            val centerFam = if (isHoldFoldActive) {
              holdFoldCenterFamily
            } else {
              StackedDeckMath.familyIndexForPreset(spans, compactCenterIdx)
            }
            when {
              isMorphingOrExpanded && onOpenPage -> 60f + row * 4f
              !isHoldFoldActive && i == compactCenterIdx -> 120f
              else -> 80f - abs(fIdx - centerFam) * 12f - stableDepth.toFloat()
            }
          }
        },
      )
    }
    DisposableEffect(printMask, cellScene) {
      onDispose { cellScene.forgetPrints() }
    }

    // End edge fade early while opening so HWUI stops reallocating the full-width offscreen buffer at every height step.
    fun deckFadeStrength(): Float = (1f - expandProgressProvider() / 0.16f).coerceIn(0f, 1f)
    val deckEdgeFadeModifier = Modifier
      .fillMaxSize()
      .graphicsLayer {
        // A layer the size of the whole open grid is too expensive to keep once nothing fades.
        compositingStrategy = if (deckFadeStrength() > 0.01f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
      }
      .drawWithContent {
        drawContent()
        val fadeStrength = deckFadeStrength()
        if (fadeStrength > 0.01f && size.width > deckFadePx * 2f) {
          val stops = DECK_FADE_STOPS.map { Color.Black.copy(alpha = 1f - fadeStrength * (1f - it)) }
          val strip = Size(deckFadePx, size.height)
          drawRect(Brush.horizontalGradient(stops, startX = 0f, endX = deckFadePx), Offset.Zero, strip, blendMode = BlendMode.DstIn)
          drawRect(Brush.horizontalGradient(stops.asReversed(), startX = size.width - deckFadePx, endX = size.width), Offset(size.width - deckFadePx, 0f), strip, blendMode = BlendMode.DstIn)
        }
      }

    val railEdgeFadeModifier = Modifier
      .fillMaxSize()
      .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
      .drawWithContent {
        drawContent()
        if (size.width > railFadePx * 2f) {
          drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = railFadePx),
            topLeft = Offset.Zero,
            size = Size(railFadePx, size.height),
            blendMode = BlendMode.DstIn,
          )
          drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - railFadePx, endX = size.width),
            topLeft = Offset(size.width - railFadePx, 0f),
            size = Size(railFadePx, size.height),
            blendMode = BlendMode.DstIn,
          )
        }
      }

    Column(Modifier.fillMaxSize().padding(top = 4.dp, bottom = 4.dp), Arrangement.Top, Alignment.CenterHorizontally) {
      // ONE persistent shared-card scene: compact horizontal decks deal cleanly into 2x4 horizontal family pages.
      Box(
        Modifier
          .weight(1f)
          .onGloballyPositioned { coords ->
            if (stageBoundsHolder.isHeld()) return@onGloballyPositioned
            val bounds = coords.boundsInRoot()
            stageBoundsHolder.centerX = bounds.center.x
            stageBoundsHolder.bottomY = bounds.bottom
            stageBoundsHolder.stageTopInRootY = bounds.top
            stageBoundsHolder.widthPx = bounds.width
            stageBoundsHolder.hasBounds = true
          }
          .then(stageGestureModifier),
        contentAlignment = Alignment.BottomCenter,
      ) {
        Box(deckEdgeFadeModifier, contentAlignment = Alignment.BottomCenter) {
          PresetGalleryCardField(
            presets = presets,
            spans = spans,
            builtCards = builtCards,
            cardsInViewProvider = { cardsInView },
            cellScene = cellScene,
            selectedIdx = selectedIdx,
            selectedSpec = selectedSpec,
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      // Persistent anchored continuous ruler:
      // - Normal compact & expanded: 64 colored ticks, active family label strictly centered under the needle via direct scroll/page math.
      // - Hold-to-Fold: minor ticks fade away cleanly; major family ticks and labels share ONE exact 78dp pitch locked to the latched family!
      Box(railGestureModifier) {
        Canvas(railEdgeFadeModifier) {
          val p = expandProgressProvider().coerceIn(0f, 1f)
          val overviewP = overviewProgress.value.coerceIn(0f, 1f)
          val foldP = if (overviewP > 0f) overviewP else holdFoldProgress.value.coerceIn(0f, 1f) * (1f - p)
          val currentCompactU = scrollIndex.value
          val currentExpandedU = StackedDeckMath.continuousPresetIndexForFamilyPage(spans, expandedPagePos.value, selectedIdx)
          val activeRailU = currentCompactU + (currentExpandedU - currentCompactU) * p

          val normalLabelFamily = shownLabelPosition()
          val foldDisplayPos = if (overviewP > 0f) overviewPos.value else holdFoldPos.value
          val labelCenterFamily = normalLabelFamily + (foldDisplayPos - normalLabelFamily) * foldP + releaseOffset.labelOffsetFamilies
          val lightMix = inkMix(lightMixProvider())
          val themedAccent = themedSelectionAccent(stageGlowProvider(), lightMix)
          val onStageColor = onStageProvider()
          val onStageMutedColor = onStageMutedProvider()
          val centerX = size.width * 0.5f
          val currentRailDp = StackedDeckMath.railDpForContinuousIndex(railPosDp, activeRailU)
          val tickCenterY = 13.dp.toPx()
          val labelCenterY = 43.dp.toPx()
          val minorBaseHalfH = 2.8.dp.toPx()
          val majorBaseHalfH = 5.5.dp.toPx()
          val waveExtraHalfH = 1.8.dp.toPx()
          val minorStroke = 1.6.dp.toPx()
          val majorStroke = 2.2.dp.toPx()

          // Keep ALL intermediate preset ticks visible during Hold-to-Fold, compressed neatly between the 78dp family majors!
          for (i in presets.indices) {
            val isMajor = i in familyStartSet
            val normalOffsetDp = railPosDp[i] - currentRailDp
            val offsetDp = if (foldP > 0.001f) {
              val fIdx = StackedDeckMath.familyIndexForPreset(spans, i)
              val spanF = spans[fIdx]
              val localInFam = i - spanF.startIdx
              val foldedMajorDp = (fIdx - foldDisplayPos) * StackedDeckMath.HOLD_FOLD_VISUAL_PITCH_DP
              val minorOffsetDp = localInFam * (StackedDeckMath.HOLD_FOLD_VISUAL_PITCH_DP / spanF.count.toFloat())
              val foldedTickDp = foldedMajorDp + minorOffsetDp
              normalOffsetDp + (foldedTickDp - normalOffsetDp) * foldP
            } else {
              normalOffsetDp
            }

            val x = centerX + (offsetDp + releaseOffset.railOffsetDp) * densityScale * dirSign
            if (x < -40f || x > size.width + 40f) continue

            val dist = if (foldP > 0.001f) {
              val fIdx = StackedDeckMath.familyIndexForPreset(spans, i)
              abs(fIdx - foldDisplayPos) * 1.4f
            } else {
              abs(i - activeRailU)
            }
            val rawWave = (1f - dist / 2.2f).coerceIn(0f, 1f)
            val wave = rawWave * rawWave * (3f - 2f * rawWave)
            val isSelectedTickInExpanded = i == selectedIdx && p > 0.1f

            val halfH = ((if (isMajor) majorBaseHalfH else minorBaseHalfH * (1f - foldP * 0.22f)) +
              wave * waveExtraHalfH * (if (isMajor) 1f else 1f - foldP * 0.5f) +
              (if (isSelectedTickInExpanded) 2.2.dp.toPx() * p else 0f) +
              (if (isMajor && foldP > 0.01f) 1.2.dp.toPx() * foldP else 0f))
            val baseAlpha = if (isMajor) {
              0.72f + wave * 0.28f
            } else {
              (0.52f + wave * 0.44f) * (1f - foldP * 0.28f)
            }
            val alpha = if (isSelectedTickInExpanded) baseAlpha + (1f - baseAlpha) * p else baseAlpha
            val restColor = lerp(darkTickColors[i], lightTickColors[i], lightMix)
            val color = if (isSelectedTickInExpanded) lerp(restColor, themedAccent, p) else restColor

            drawLine(
              color = color.copy(alpha = alpha.coerceIn(0f, 1f)),
              start = Offset(x, tickCenterY - halfH),
              end = Offset(x, tickCenterY + halfH),
              strokeWidth = if (isMajor || isSelectedTickInExpanded) majorStroke else (minorStroke * (1f - foldP * 0.22f)),
              cap = StrokeCap.Round,
            )
          }

          val labelPitchDp = StackedDeckMath.LABEL_PITCH_DP +
            (StackedDeckMath.HOLD_FOLD_VISUAL_PITCH_DP - StackedDeckMath.LABEL_PITCH_DP) * foldP
          val fadeStartDp = StackedDeckMath.LABEL_FADE_START_DP +
            (StackedDeckMath.HOLD_FOLD_LABEL_FADE_START_DP - StackedDeckMath.LABEL_FADE_START_DP) * foldP
          val fadeEndDp = StackedDeckMath.LABEL_FADE_END_DP +
            (StackedDeckMath.HOLD_FOLD_LABEL_FADE_END_DP - StackedDeckMath.LABEL_FADE_END_DP) * foldP
          val fadeSpan = (fadeEndDp - fadeStartDp).coerceAtLeast(1f)
          val labelXs = StackedDeckMath.computeFamilyLabelX(spans, labelCenterFamily, labelPitchDp)
          val labelFocusGain = labelGlide.focus + (1f - labelGlide.focus) * foldP

          for (f in spans.indices) {
            val xDp = labelXs[f]
            val x = centerX + xDp * densityScale * dirSign
            if (x < -80f || x > size.width + 80f) continue

            val absDp = abs(xDp)
            val edgeAlpha = 1f - ((absDp - fadeStartDp) / fadeSpan).coerceIn(0f, 1f)
            if (edgeAlpha <= 0.01f) continue

            val proxRadius = 88f - 18f * foldP
            val rawProx = (1f - absDp / proxRadius).coerceIn(0f, 1f)
            val easedProx = rawProx * rawProx * (3f - 2f * rawProx)
            val activeHighlight = easedProx * labelFocusGain
            val labelScale = (0.80f - 0.04f * foldP) + activeHighlight * (0.20f + 0.04f * foldP)
            val restMutedAlpha = 0.78f + 0.10f * foldP
            val baseColor = lerp(onStageMutedColor.copy(alpha = restMutedAlpha), onStageColor, activeHighlight)
            val layout = labelLayouts[f]
            withTransform({ scale(labelScale, labelScale, pivot = Offset(x, labelCenterY)) }) {
              drawText(
                textLayoutResult = layout,
                color = baseColor.copy(alpha = baseColor.alpha * edgeAlpha),
                topLeft = Offset(x - layout.size.width * 0.5f, labelCenterY - layout.size.height * 0.5f),
              )
            }
          }
        }

        // Stationary center needle: full height & accent on chosen family; turns to plain ink when browsing another family.
        Canvas(Modifier.fillMaxWidth().height(26.dp)) {
          val p = expandProgressProvider().coerceIn(0f, 1f)
          val pointedFamily = expandedPagePos.value + (overviewPos.value - expandedPagePos.value) * overviewProgress.value.coerceIn(0f, 1f)
          val browsingOtherFamily = p * abs(pointedFamily - selectedFamilyIdx).coerceIn(0f, 1f)
          val centerX = size.width * 0.5f
          val tickCenterY = 13.dp.toPx()
          val needleHalfH = 8.dp.toPx()
          val themedAccent = themedSelectionAccent(stageGlowProvider(), inkMix(lightMixProvider()))
          val needleColor = lerp(themedAccent, onStageProvider(), browsingOtherFamily)
          drawLine(
            color = needleColor,
            start = Offset(centerX, tickCenterY - needleHalfH),
            end = Offset(centerX, tickCenterY + needleHalfH),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
    }
  }
}

// Decides when a swipe along the row or the rail picks a card. A slow drag picks each card as it passes. A fast one picks
// nothing until the finger has stopped rushing, so the hero, room, and labels are not dragged through every card on the way.
internal class SwipeSelection(
  private val scope: CoroutineScope,
  private val fastPresetsPerSec: Float,
  private val isFast: MutableState<Boolean>,
  private val isActive: () -> Boolean,
  private val choose: (Int) -> Unit,
) {
  private var speed = 0f
  private var centerIdx = -1
  private var job: Job? = null

  fun onMove(idx: Int, presetsPerSec: Float) {
    speed = speed * 0.55f + presetsPerSec * 0.45f
    val hasNewCenter = idx != centerIdx
    centerIdx = idx
    if (speed > fastPresetsPerSec) {
      isFast.value = true
      chooseAfter(REST_MS)
    } else if (!isFast.value && hasNewCenter) {
      chooseAfter(PREVIEW_MS)
    }
  }

  fun cancel() {
    job?.cancel()
  }

  // Turning around at speed is slow for a moment, so only a real pause counts as rest.
  private fun chooseAfter(delayMs: Long) {
    job?.cancel()
    job = scope.launch {
      delay(delayMs)
      if (!isActive()) return@launch
      isFast.value = false
      choose(centerIdx)
    }
  }

  private companion object {
    const val REST_MS = 140L
    const val PREVIEW_MS = 28L
  }
}

@Stable
private class GalleryCellScene(
  val geometry: ExpandedGridGeometry,
  val cornerRadius: Dp,
  val densityScale: Float,
  val dirSign: Float,
  val expandProgress: () -> Float,
  val lightMix: () -> Float,
  val dockSurface: () -> Color,
  val tilt: () -> Offset,
  val isInView: (Int) -> Boolean,
  val pressScale: (Int) -> Float,
  val printMask: () -> EngravingMask?,
  val isPageSettled: () -> Boolean,
  val areNamesShown: () -> Boolean,
  val isOnOpenPage: (Int) -> Boolean,
  val deckPress: (GalleryCardPose) -> Float,
  val poses: State<Array<GalleryCardPose>>,
  val overview: () -> Float,
  // Set while the hero and this card trade places, when the print follows that instead of the grid settling.
  val openingPrint: (Int) -> Float?,
  val deckName: (Int) -> TextLayoutResult?,
  val zIndex: (Int) -> Float,
) {
  val shape = RoundedCornerShape(cornerRadius)

  // Cards whose saved picture has a card's print in it, so all of them can drop it when it changes, on screen or not.
  val printedFaces = LinkedHashSet<CachedCardFace>()

  fun forgetPrints() {
    printedFaces.forEach { it.forget() }
    printedFaces.clear()
  }
}

@Composable
private fun PresetGalleryCardField(
  presets: List<CardPreset>,
  spans: List<FamilySpan>,
  builtCards: MutableSet<Int>,
  cardsInViewProvider: () -> List<Int>,
  cellScene: GalleryCellScene,
  selectedIdx: Int,
  selectedSpec: CardSurfaceSpec?,
) {
  // Isolated non-inline scope so background card pre-building does not recompose all of PresetStudioStage.
  val inView = if (builtCards.size < presets.size) cardsInViewProvider() else emptyList()
  for (i in presets.indices) {
    if (i !in builtCards && i !in inView) continue
    key(presets[i].id) {
      PresetGalleryCell(
        scene = cellScene,
        index = i,
        preset = presets[i],
        span = spans[StackedDeckMath.familyIndexForPreset(spans, i)],
        isSelected = i == selectedIdx,
        editedSpec = if (i == selectedIdx) selectedSpec else null,
      )
    }
  }
}

private data class CardDrawLook(
  val focusProx: Float,
  val familyIdx: Int,
  val scale: Float,
  val recessAlphaFactor: Float,
  val fade: Float,
  val backCardShade: Float,
  val shadow: Float,
  val visible: Boolean,
  val isInReach: Boolean,
)

private class CachedCardFace(val layer: GraphicsLayer) {
  var valid = false
  var spec: CardSurfaceSpec? = null
  var widthPx = 0
  var heightPx = 0
  var qTiltX = 0
  var qTiltY = 0
  var qPxScale = 0
  var qRecessAlpha = 0
  var recessColorArgb = 0
  var qBackShade = 0
  var nameMask: EngravingMask? = null
  var qNameAmount = 0
  var printMask: EngravingMask? = null
  var qPrintAmount = 0

  fun matchesOrUpdate(
    spec: CardSurfaceSpec,
    widthPx: Int,
    heightPx: Int,
    qTiltX: Int,
    qTiltY: Int,
    qPxScale: Int,
    qRecessAlpha: Int,
    recessColorArgb: Int,
    qBackShade: Int,
    nameMask: EngravingMask?,
    qNameAmount: Int,
    printMask: EngravingMask?,
    qPrintAmount: Int,
  ): Boolean {
    if (
      valid &&
      this.spec == spec &&
      this.widthPx == widthPx &&
      this.heightPx == heightPx &&
      this.qTiltX == qTiltX &&
      this.qTiltY == qTiltY &&
      this.qPxScale == qPxScale &&
      this.qRecessAlpha == qRecessAlpha &&
      this.recessColorArgb == recessColorArgb &&
      this.qBackShade == qBackShade &&
      this.nameMask === nameMask &&
      this.qNameAmount == qNameAmount &&
      this.printMask === printMask &&
      this.qPrintAmount == qPrintAmount
    ) {
      return true
    }
    this.valid = true
    this.spec = spec
    this.widthPx = widthPx
    this.heightPx = heightPx
    this.qTiltX = qTiltX
    this.qTiltY = qTiltY
    this.qPxScale = qPxScale
    this.qRecessAlpha = qRecessAlpha
    this.recessColorArgb = recessColorArgb
    this.qBackShade = qBackShade
    this.nameMask = nameMask
    this.qNameAmount = qNameAmount
    this.printMask = printMask
    this.qPrintAmount = qPrintAmount
    return false
  }

  fun forget() {
    valid = false
    printMask = null
    if (!layer.isReleased) layer.record(Density(1f), LayoutDirection.Ltr, IntSize(1, 1)) {}
  }
}

@Composable
private fun PresetGalleryCell(scene: GalleryCellScene, index: Int, preset: CardPreset, span: FamilySpan, isSelected: Boolean, editedSpec: CardSurfaceSpec?) {
  val presetSpec = remember(preset.id) { CardPresets.fromPreset(preset) }
  val spec = editedSpec ?: presetSpec
  val palette = remember(spec) { CardPalette.of(spec) }
  val localIdx = (index - span.startIdx).coerceIn(0, 7)

  // 0 = plain card with its name, 1 = printed card. One value drives both, so a change of mind reverses cleanly.
  val selection = remember { Animatable(if (isSelected) 1f else 0f) }
  fun pose(): GalleryCardPose = scene.poses.value[index]

  // Only surface-relevant properties invalidate draw recording; pure x/y sideways movement only updates graphicsLayer.
  val drawLook = remember(scene, index) {
    val reachDp = (scene.geometry.pagePitchDp + scene.geometry.cardWidthDp) * 0.5f
    derivedStateOf {
      val p = scene.poses.value[index]
      CardDrawLook(
        focusProx = p.focusProx,
        familyIdx = p.familyIdx,
        scale = p.scale,
        recessAlphaFactor = p.recessAlphaFactor,
        fade = p.fade,
        backCardShade = p.backCardShade,
        shadow = p.shadow,
        visible = p.visible,
        isInReach = abs(p.xDp) <= reachDp,
      )
    }
  }

  LaunchedEffect(isSelected) {
    selection.animateTo(if (isSelected) 1f else 0f, tween(260, easing = LinearEasing))
  }

  val density = LocalDensity.current
  val layoutDirection = LocalLayoutDirection.current
  val nameMask = rememberNameMask(preset.name, spec.useDarkInk, scene)
  val familyIdx = remember(scene, index) { Snapshot.withoutReadObservation { pose().familyIdx } }

  // Full-fidelity offscreen texture cache: runs the exact AGSL surface + engraving shaders only when surface inputs move,
  // then blits a single cached Vulkan texture during swipes, folds, and settles.
  val surfaceLayer = rememberGraphicsLayer().apply {
    compositingStrategy = LayerCompositingStrategy.Offscreen
  }
  val cachedFace = remember(surfaceLayer) { CachedCardFace(surfaceLayer) }
  DisposableEffect(scene, cachedFace) {
    onDispose { scene.printedFaces.remove(cachedFace) }
  }

  Box(
    Modifier
      .bottomAnchoredSize(scene.geometry.cardWidthDp.dp, scene.geometry.cardHeightDp.dp, isPlaced = { scene.isInView(index) }) { scene.zIndex(index) }
      .graphicsLayer {
        val p = pose()
        val press = scene.deckPress(p)
        val pressX = when (p.stackDepth) {
          1 -> 3.2f * p.sideSign * press
          2 -> -2.8f * p.sideSign * press
          else -> 0f
        }
        val pressY = when (p.stackDepth) {
          0 -> 1.2f * press
          1 -> -2.0f * press
          else -> -2.8f * press
        }
        val pressRot = when (p.stackDepth) {
          1 -> 2.4f * p.sideSign * press
          2 -> -2.2f * p.sideSign * press
          else -> 0f
        }
        val deckPressScale = if (p.stackDepth == 0) 1f - 0.015f * press else 1f
        val baseCenterFromBottomDp = scene.geometry.cardHeightDp * 0.5f
        val yShiftFromBottomDp = -(p.yFromBottomDp - baseCenterFromBottomDp)
        val rawTx = (p.xDp + pressX) * scene.densityScale * scene.dirSign
        val rawTy = (yShiftFromBottomDp + pressY) * scene.densityScale
        val settled = scene.isPageSettled()

        translationX = if (settled) rawTx.roundToInt().toFloat() else rawTx
        translationY = if (settled) rawTy.roundToInt().toFloat() else rawTy
        rotationZ = (p.rotationDeg + pressRot) * scene.dirSign
        val combinedScale = p.scale * deckPressScale * scene.pressScale(index)
        scaleX = combinedScale
        scaleY = combinedScale
        alpha = if (p.visible) p.alpha else 0f
      },
  ) {
    PresetCardShadow(scene.shape, scene.lightMix) { drawLook.value.shadow }

    // Everything written on a card, its name included, is cut into the material by the same shader as the hero's print.
    Spacer(
      Modifier
        .fillMaxSize()
        .drawBehind {
          val look = drawLook.value
          if (!look.visible || size.width <= 0f || size.height <= 0f) return@drawBehind
          val wPx = size.width.roundToInt()
          val hPx = size.height.roundToInt()
          val p = scene.expandProgress().coerceIn(0f, 1f)
          val q = scene.overview()
          val tilt = StackedDeckMath.cardTilt(scene.tilt(), localIdx, look.focusProx, p, scene.isOnOpenPage(look.familyIdx))
          val pxScale = look.scale * scene.pressScale(index)
          val restingRecess = if (look.recessAlphaFactor > 0f) look.recessAlphaFactor * (0.22f - 0.06f * scene.lightMix()) else 0f
          val recessAlpha = if (look.fade > 0f) maxOf(restingRecess, look.fade * (1f - OpeningMath.traceShare(spec, scene.dockSurface()))) else restingRecess
          val recessColor = if (recessAlpha > 0f) scene.dockSurface() else Color.Black
          val backShade = if (look.backCardShade > 0f) look.backCardShade * (1f - 0.45f * scene.lightMix()) else 0f

          val engravingGain = scene.openingPrint(index) ?: when {
            !look.isInReach -> 0f
            q > 0.001f && q < 0.5f && !scene.isOnOpenPage(look.familyIdx) -> 0f
            q < 0.5f -> gridReveal(p) * pageDetail(q)
            else -> 0f
          }
          val detail = detailAlpha(q)
          val sel = selection.value
          val nameShare = StackedDeckMath.nameAlpha(sel)
          val printShare = StackedDeckMath.printAlpha(sel)
          val nameAmount = if (nameShare <= 0.001f || engravingGain <= 0.001f || detail <= 0f) 0f else nameShare * engravingGain * detail
          val printAmount = if (printShare <= 0.001f || engravingGain <= 0.001f || detail <= 0f) 0f else printShare * engravingGain * detail
          val activeNameMask = if (nameAmount > 0.001f) nameMask else null
          val activePrintMask = if (printAmount > 0.001f) scene.printMask() else null

          val qTiltX = (tilt.x * FACE_TILT_STEPS).roundToInt()
          val qTiltY = (tilt.y * FACE_TILT_STEPS).roundToInt()
          val qPxScale = (pxScale * FACE_SCALE_STEPS).roundToInt()
          val qRecessAlpha = (recessAlpha * FACE_SHADE_STEPS).roundToInt()
          val recessColorArgb = if (qRecessAlpha > 0) recessColor.toArgb() else 0
          val qBackShade = (backShade * FACE_SHADE_STEPS).roundToInt()
          val qNameAmount = (nameAmount * FACE_SHADE_STEPS).roundToInt()
          val qPrintAmount = (printAmount * FACE_SHADE_STEPS).roundToInt()

          if (
            !cachedFace.matchesOrUpdate(
              spec = spec,
              widthPx = wPx,
              heightPx = hPx,
              qTiltX = qTiltX,
              qTiltY = qTiltY,
              qPxScale = qPxScale,
              qRecessAlpha = qRecessAlpha,
              recessColorArgb = recessColorArgb,
              qBackShade = qBackShade,
              nameMask = activeNameMask,
              qNameAmount = qNameAmount,
              printMask = activePrintMask,
              qPrintAmount = qPrintAmount,
            )
          ) {
            if (activePrintMask != null) scene.printedFaces.add(cachedFace) else scene.printedFaces.remove(cachedFace)
            val cornerRadiusPx = scene.cornerRadius.toPx()
            val snappedTilt = Offset(qTiltX / FACE_TILT_STEPS, qTiltY / FACE_TILT_STEPS)
            val snappedPxScale = (qPxScale / FACE_SCALE_STEPS).coerceAtLeast(0.15f)
            val snappedRecess = qRecessAlpha / FACE_SHADE_STEPS
            val snappedBackShade = qBackShade / FACE_SHADE_STEPS
            surfaceLayer.record(density = density, layoutDirection = layoutDirection, size = IntSize(wPx, hPx)) {
              drawStaticCardSlab(
                spec = spec,
                palette = palette,
                cornerRadiusPx = cornerRadiusPx,
                tilt = snappedTilt,
                pxScale = snappedPxScale,
                recessAlpha = snappedRecess,
                recessColor = recessColor,
                backShade = snappedBackShade,
              )
              if (activeNameMask != null && qNameAmount > 0) {
                drawEngravedMark(
                  mark = activeNameMask,
                  spec = spec,
                  palette = palette,
                  cornerRadiusPx = cornerRadiusPx,
                  tilt = snappedTilt,
                  pxScale = snappedPxScale,
                  amount = qNameAmount / FACE_SHADE_STEPS,
                  recessAlpha = snappedRecess,
                  recessColor = recessColor,
                  backShade = snappedBackShade,
                )
              }
              if (activePrintMask != null && qPrintAmount > 0) {
                drawEngravedMark(
                  mark = activePrintMask,
                  spec = spec,
                  palette = palette,
                  cornerRadiusPx = cornerRadiusPx,
                  tilt = snappedTilt,
                  pxScale = snappedPxScale,
                  amount = qPrintAmount / FACE_SHADE_STEPS,
                  recessAlpha = snappedRecess,
                  recessColor = recessColor,
                  backShade = snappedBackShade,
                )
              }
            }
          }
          drawLayer(surfaceLayer)
        }
        // Only while the name can be read, or a screen reader would stop at every card of the closed strip.
        .semantics { if (scene.areNamesShown() && scene.isOnOpenPage(familyIdx)) text = AnnotatedString(preset.name) },
    )

    // The family name, on the front card of its deck only. Plain ink: engraving eight of them on every frame of a drag took
    // twice the time a frame has.
    Spacer(
      Modifier.fillMaxSize().drawBehind {
        val reveal = deckNameReveal(scene.overview())
        val name = (if (reveal > 0f) scene.deckName(index) else null) ?: return@drawBehind
        val at = Offset(13.dp.toPx(), 10.dp.toPx())
        // The lit lower lip and shaded upper lip of a cut letter.
        drawText(name, color = Color.White, alpha = reveal * if (spec.useDarkInk) 0.40f else 0.07f, topLeft = at + Offset(0f, 0.45.dp.toPx()))
        drawText(name, color = Color.Black, alpha = reveal * if (spec.useDarkInk) 0.07f else 0.24f, topLeft = at - Offset(0f, 0.4.dp.toPx()))
        drawText(name, color = if (spec.useDarkInk) DECK_NAME_DARK else DECK_NAME_LIGHT, alpha = reveal, topLeft = at)
      },
    )
  }
}

private const val PRINT_MASK_DELAY_MS = 350L
private const val LEFT_TAB_RESET_MS = 700L

// Nothing is printed this close to a card's edge. On a wide screen the print is scaled down further, and its margin with it.
private val PRINT_MASK_INSET = 5.dp
private val FACE_MARGIN = 24.dp

// The name sits on the same line as the issuer on a printed card.
private val NAME_INSET = 11.5.dp
private val NAME_TOP = 3.6.dp
private val NAME_HEIGHT = 18.dp

// Room around the letters for the shading of the cut.
private val NAME_MASK_MARGIN = 2.dp

private val PRESET_NAME_STYLE = TextStyle(
  fontFamily = CardFonts.cardFace,
  fontWeight = FontWeight.Medium,
  fontSize = 8.2.sp,
  letterSpacing = 0.01.em,
)

// What the selected card has printed on it. Every preset prints the same card, so it is drawn once, at rest, and then only
// engraved. Building it from text on each selection took half a frame. Kept in memory only, never written anywhere.
@Composable
private fun rememberPrintMask(card: CardRecord, draft: DraftPrint?, isMasked: Boolean, isActive: Boolean, geometry: ExpandedGridGeometry, faceReferenceWidth: Dp, expandProgress: () -> Float): EngravingMask? {
  val density = LocalDensity.current
  val layoutDirection = LocalLayoutDirection.current
  val layer = rememberGraphicsLayer()
  // Forgotten the moment anything printed changes, so digits that were just hidden can never show from an old copy.
  val inputs = listOf(card, draft?.of, isMasked, geometry, density, layoutDirection)
  var mask by remember(inputs) { mutableStateOf<EngravingMask?>(null) }
  var isDrawing by remember(inputs) { mutableStateOf(false) }
  val drawn = remember(inputs) { Channel<Unit>(Channel.CONFLATED) }

  LaunchedEffect(inputs, isActive) {
    if (!isActive || mask != null) return@LaunchedEffect
    // Drawn once things are calm, or right away if the grid is opening and needs it.
    withTimeoutOrNull(PRINT_MASK_DELAY_MS) { snapshotFlow { expandProgress() > 0.001f }.first { it } }
    isDrawing = true
    try {
      drawn.receive()
      // What is written there finds its places in the first frames.
      if (draft != null) repeat(3) { withFrameNanos {} }
      val inset = with(density) { minOf(PRINT_MASK_INSET, FACE_MARGIN * (geometry.cardWidthDp.dp / faceReferenceWidth) * 0.5f).roundToPx() }
      mask = EngravingMask(layer.toImageBitmap().asAndroidBitmap(), Offset.Zero, inset.toFloat())
    } finally {
      isDrawing = false
      if (!layer.isReleased) layer.record(density, layoutDirection, IntSize(1, 1)) {}
    }
  }
  DisposableEffect(mask) {
    val used = mask
    onDispose { if (used != null) forgetEngravingMask() }
  }

  if (isDrawing) {
    Box(
      Modifier
        .requiredSize(geometry.cardWidthDp.dp, geometry.cardHeightDp.dp)
        .clearAndSetSemantics {}
        .drawWithContent {
          layer.record { this@drawWithContent.drawContent() }
          drawn.trySend(Unit)
        },
    ) {
      key(isMasked, card, draft?.of) { CardFrontFaceThumbnail(card = card, isMasked = isMasked, referenceWidth = faceReferenceWidth, draft?.face) }
    }
  }
  return mask
}

// A preset's name, drawn once off the main thread. Null for the moment that takes.
@Composable
private fun rememberNameMask(name: String, useDarkInk: Boolean, scene: GalleryCellScene): EngravingMask? {
  val density = LocalDensity.current
  val fontResolver = LocalFontFamilyResolver.current
  val layoutDirection = LocalLayoutDirection.current
  val style = LocalTextStyle.current.merge(PRESET_NAME_STYLE).copy(color = if (useDarkInk) ENGRAVED_NAME else ENGRAVED_NAME_ON_DARK)

  val mask by produceState<EngravingMask?>(null, name, useDarkInk, scene.geometry, density, fontResolver, layoutDirection) {
    value = withContext(Dispatchers.Default) {
      with(density) {
        val cardWidth = scene.geometry.cardWidthDp.dp.toPx().roundToInt()
        val inset = NAME_INSET.roundToPx()
        val margin = NAME_MASK_MARGIN.roundToPx()
        val height = NAME_HEIGHT.roundToPx()
        val layout = TextMeasurer(fontResolver, density, layoutDirection, cacheSize = 0)
          .measure(name, style, overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = cardWidth - inset * 2, maxHeight = height))

        val image = ImageBitmap(layout.size.width + margin * 2, height)
        val canvas = Canvas(image)
        canvas.translate(margin.toFloat(), ((height - layout.size.height) / 2f).roundToInt().toFloat())
        TextPainter.paint(canvas, layout)

        val textLeft = if (layoutDirection == LayoutDirection.Rtl) cardWidth - inset - layout.size.width else inset
        val bitmap = image.asAndroidBitmap().apply { prepareToDraw() }
        EngravingMask(bitmap, Offset((textLeft - margin).toFloat(), NAME_TOP.roundToPx().toFloat()))
      }
    }
  }
  return mask
}

// Where the family names belong while the row moves. Under a finger they follow the family at the needle. Once the row is
// heading for a card, they go straight to that card's family with it, without stopping at the families in between.
internal class LabelPath(private val spans: List<FamilySpan>) {
  private var fromU = 0f
  private var fromLabel = 0f
  private var isAnchored = false
  private var destination: Int? = null

  // A quick drag along the ticks crosses a whole family in a blink. The names then glide evenly instead of stopping at each
  // one, by averaging over the cards around the needle. Short nudges and slow drags average over nothing.
  private val familySize = if (spans.isEmpty()) 0f else spans.sumOf { it.count } / spans.size.toFloat()
  private var isOnRail = false
  private var spread = 0f
  private var speed = 0f
  private var travelled = 0f
  private var direction = 0f
  private var lastU = 0f

  fun follow(u: Float, isDragging: Boolean, seconds: Float) {
    if (seconds <= 0f) return
    val moved = u - lastU
    lastU = u
    if (moved != 0f && sign(moved) != direction) {
      direction = sign(moved)
      travelled = 0f
    }
    travelled += abs(moved)
    speed += (abs(moved) / seconds - speed) * (1f - exp(-seconds / 0.08f))
    val wanted = if (isOnRail && isDragging) minOf(familySize * ((speed - 8f) / 12f).coerceIn(0f, 1f), travelled) else 0f
    spread += (wanted - spread) * (1f - exp(-seconds / (if (wanted > spread) 0.05f else 0.16f)))
    if (spread < 0.01f && wanted == 0f) spread = 0f
  }

  fun fly(u: Float, label: Float, targetIdx: Int) {
    fromU = u
    fromLabel = label
    isAnchored = true
    destination = targetIdx
  }

  fun grab(u: Float, label: Float, onRail: Boolean = false) {
    isOnRail = onRail
    spread = 0f
    speed = 0f
    travelled = 0f
    lastU = u
    fromU = u
    fromLabel = label
    isAnchored = true
    destination = null
  }

  fun clear() {
    isAnchored = false
    destination = null
  }

  fun labelAt(u: Float, isDragging: Boolean, flightTarget: Int?): Float {
    val to = destination
    return when {
      !isAnchored -> restingLabel(u)
      to != null && to == flightTarget -> between(u, to.toFloat())
      to == null && isDragging && spread > 0f -> {
        var sum = 0f
        for (k in 0..SPREAD_STEPS) sum += draggedLabel(u + spread * (k / SPREAD_STEPS.toFloat() - 0.5f))
        sum / (SPREAD_STEPS + 1)
      }
      to == null && isDragging -> draggedLabel(u)
      else -> restingLabel(u)
    }
  }

  // A row caught between two families keeps its names there, and joins the usual path at the next family either way.
  private fun draggedLabel(u: Float): Float {
    if (abs(fromLabel - restingLabel(fromU)) < 0.001f) return restingLabel(u)
    val ahead = maxOf(fromU + 1f, spans[ceil(fromLabel).toInt().coerceIn(0, spans.lastIndex)].startIdx.toFloat())
    val behind = minOf(fromU - 1f, spans[floor(fromLabel).toInt().coerceIn(0, spans.lastIndex)].endIdx.toFloat())
    return when {
      u >= ahead || u <= behind -> restingLabel(u)
      u >= fromU -> between(u, ahead)
      else -> between(u, behind)
    }
  }

  private fun between(u: Float, toU: Float): Float {
    if (abs(toU - fromU) < 0.001f) return restingLabel(toU)
    return fromLabel + (restingLabel(toU) - fromLabel) * ((u - fromU) / (toU - fromU)).coerceIn(0f, 1f)
  }

  private fun restingLabel(u: Float): Float = StackedDeckMath.compactLabelPositionForScroll(spans, u)

  private companion object {
    const val SPREAD_STEPS = 16
  }
}

// Moves the family names. They hold still inside a family and glide when the needle enters another one, on one spring at
// every speed, so nothing switches halfway through a swipe or when it turns back.
internal class LabelGlide(start: Float) {
  private val positionState = mutableFloatStateOf(start)
  private val focusState = mutableFloatStateOf(1f)
  private var trail = start
  private var speed = 0f
  private var trailSpeed = 0f

  val position: Float get() = positionState.floatValue

  // How strongly the name under the needle lights up. The trail lags further behind the longer a rush lasts. Up to one family
  // it changes nothing, past that the names stay dim.
  val focus: Float get() = focusState.floatValue

  fun snapTo(family: Float) {
    positionState.floatValue = family
    trail = family
    focusState.floatValue = 1f
    speed = 0f
    trailSpeed = 0f
  }

  fun advance(target: Float, shown: () -> Float, seconds: Float) {
    follow(position, speed, target, GLIDE_RATE, seconds) { p, v -> positionState.floatValue = p; speed = v }
    val shownNow = shown()
    follow(trail, trailSpeed, shownNow, TRAIL_RATE, seconds) { p, v -> trail = p; trailSpeed = v }
    val t = ((abs(shownNow - trail) - 1f) / 0.8f).coerceIn(0f, 1f)
    focusState.floatValue = 1f - t * t * (3f - 2f * t)
  }

  suspend fun run(target: () -> Float, shown: () -> Float, isHeld: () -> Boolean, onFrame: (Float) -> Unit) {
    val durationScale = currentCoroutineContext()[MotionDurationScale]
    while (true) {
      snapshotFlow { isHeld() || position != target() || trail != shown() }.first { it }
      var last = 0L
      while (isHeld() || position != target() || trail != shown()) {
        withFrameNanos { now ->
          val seconds = if (last == 0L) 1f / 120f else ((now - last) / 1e9f).coerceIn(0f, 0.034f)
          last = now
          onFrame(seconds)
          advance(target(), shown, motionSeconds((seconds * 1e9f).toLong(), durationScale?.scaleFactor ?: 1f))
        }
      }
    }
  }

  // Exact critically damped spring, so it feels the same at any frame rate.
  private inline fun follow(from: Float, velocity: Float, to: Float, rate: Float, seconds: Float, set: (Float, Float) -> Unit) {
    val offset = from - to
    val carry = velocity + rate * offset
    val decay = exp(-rate * seconds)
    val nextOffset = (offset + carry * seconds) * decay
    val nextVelocity = (velocity - rate * carry * seconds) * decay
    if (abs(nextOffset) < 0.0005f && abs(nextVelocity) < 0.02f) set(to, 0f) else set(to + nextOffset, nextVelocity)
  }

  private companion object {
    const val GLIDE_RATE = 22f
    const val TRAIL_RATE = 8f
  }
}

// Letting go before the fold has finished switches the strip to a new resting layout. This carries the difference between
// the two, for cards, ticks and labels alike, and eases it out while the deck opens.
private class ReleaseOffset {
  private var from: Array<StackedCardPose> = emptyArray()
  private var to: Array<StackedCardPose> = emptyArray()
  private var railDp = 0f
  private var labelFamilies = 0f
  private val remaining = Animatable(0f)

  private var cachedBase: Array<StackedCardPose>? = null
  private var cachedAmount = 0f
  private var cachedResult: Array<StackedCardPose> = emptyArray()

  val railOffsetDp: Float get() = railDp * remaining.value
  val labelOffsetFamilies: Float get() = labelFamilies * remaining.value

  suspend fun capture(before: Array<StackedCardPose>, after: Array<StackedCardPose>, railJumpDp: Float, labelJumpFamilies: Float) {
    val moved = before.size == after.size && before.indices.any { abs(before[it].xDp - after[it].xDp) > 0.25f && (before[it].visible || after[it].visible) }
    if (!moved) {
      remaining.snapTo(0f)
      return
    }
    from = before
    to = after
    railDp = railJumpDp
    labelFamilies = labelJumpFamilies
    cachedBase = null
    remaining.snapTo(1f)
  }

  suspend fun settle(spec: SpringSpec<Float>) {
    if (remaining.value > 0f) remaining.animateTo(0f, spec)
  }

  fun apply(poses: Array<StackedCardPose>): Array<StackedCardPose> {
    val k = remaining.value
    if (k <= 0.0005f || from.size != poses.size) return poses
    if (poses === cachedBase && k == cachedAmount) return cachedResult

    cachedResult = Array(poses.size) { i ->
      val pose = poses[i]
      val a = from[i]
      val b = to[i]
      if (!pose.visible && !a.visible) {
        pose
      } else {
        val x = pose.xDp + (a.xDp - b.xDp) * k
        pose.copy(
          xDp = x,
          yDp = pose.yDp + (a.yDp - b.yDp) * k,
          rotationDeg = pose.rotationDeg + (a.rotationDeg - b.rotationDeg) * k,
          scale = pose.scale + (a.scale - b.scale) * k,
          focusProx = (pose.focusProx + (a.focusProx - b.focusProx) * k).coerceIn(0f, 1f),
          foldAmount = (pose.foldAmount + (a.foldAmount - b.foldAmount) * k).coerceIn(0f, 1f),
          backCardShade = (pose.backCardShade + (a.backCardShade - b.backCardShade) * k).coerceIn(0f, 1f),
          visible = pose.visible || abs(x) < 265f,
        )
      }
    }
    cachedBase = poses
    cachedAmount = k
    return cachedResult
  }
}

// The compact stage is shorter than a grid card. A plain size() would squash the card to fit, so measure it at its real
// size and let it overflow upward from the bottom edge.
private fun Modifier.bottomAnchoredSize(width: Dp, height: Dp, isPlaced: () -> Boolean, zIndexProvider: () -> Float): Modifier = layout { measurable, constraints ->
  val w = width.toPx().roundToInt()
  val h = height.toPx().roundToInt()
  val placeable = measurable.measure(Constraints.fixed(w, h))
  val reported = h.coerceAtMost(constraints.maxHeight)
  layout(w, reported) { if (isPlaced()) placeable.place(0, reported - h, zIndexProvider()) }
}

// Names and print appear only as the grid settles.
internal fun gridReveal(p: Float): Float = ((p - 0.75f) / 0.25f).coerceIn(0f, 1f)

// While the page folds, card names give way to one family name per deck.
private fun pageDetail(q: Float): Float = (1f - q / 0.45f).coerceIn(0f, 1f)
private fun deckNameReveal(q: Float): Float = ((q - 0.55f) / 0.45f).coerceIn(0f, 1f)

// The engraving fades as a whole, so what is written only has to be gone by the time family names take over.
private fun detailAlpha(q: Float): Float = if (q < 0.5f) 1f else 0f

// White tells the engraving shader to cut full-strength text. Alpha sets how strong, matching the card's secondary print.
private val ENGRAVED_NAME = Color.White.copy(alpha = 0.84f)

// Yellow is the face shader's signal for fine text, not the color shown.
private val ENGRAVED_NAME_ON_DARK = Color(0xFFFFFF00).copy(alpha = 0.94f)

private val DECK_NAME_LIGHT = Color.White.copy(alpha = 0.88f)
private val DECK_NAME_DARK = Color(0xFF1E2230).copy(alpha = 0.86f)

// Shared by strip cards, grid cards and the card in flight, so a handover never changes the shadow. The blurred shadows
// are drawn once and only their layer alpha follows the room, because re-blurring them each frame halves the frame rate.
@Composable
internal fun BoxScope.PresetCardShadow(shape: Shape, lightMixProvider: () -> Float, sizeFactor: Float = 1f, amountProvider: () -> Float = { 1f }) {
  RoomShadow(shape, DARK_ROOM_SHADOW, sizeFactor) { (1f - lightMixProvider().coerceIn(0f, 1f)) * amountProvider() }
  RoomShadow(shape, LIGHT_ROOM_SHADOW, sizeFactor) { lightMixProvider().coerceIn(0f, 1f) * amountProvider() }
}

@Composable
private fun BoxScope.RoomShadow(shape: Shape, color: Color, sizeFactor: Float, amountProvider: () -> Float) {
  Spacer(
    Modifier
      .matchParentSize()
      .graphicsLayer {
        // An offscreen layer would clip the blur at the card's edge.
        compositingStrategy = CompositingStrategy.ModulateAlpha
        alpha = amountProvider()
      }
      .dropShadow(shape, Shadow(radius = 7.5.dp * sizeFactor, color = color, offset = DpOffset(0.dp, 4.dp * sizeFactor))),
  )
}

// A card's saved picture is redrawn when its light, scale or shade moves by one of these. Each has to be too small to see: a
// whole page of cards dims together, so coarser steps show as the brightness jumping.
private const val FACE_TILT_STEPS = 400f
private const val FACE_SCALE_STEPS = 128f
private const val FACE_SHADE_STEPS = 512f
private val DARK_ROOM_SHADOW = Color(0xFF04060A).copy(alpha = 0.40f)
private val LIGHT_ROOM_SHADOW = Color(0xFF3A3229).copy(alpha = 0.13f)

// Marks on the dock swap between light and dark quickly around the midpoint. Fading them at the dock's own pace leaves
// them the same grey as the dock, and so invisible, for much of the change.
internal fun inkMix(lightMix: Float): Float {
  val t = ((lightMix - 0.38f) / 0.24f).coerceIn(0f, 1f)
  return t * t * (3f - 2f * t)
}

private fun themedSelectionAccent(glow: Color, lightMix: Float): Color = when {
  lightMix <= 0.001f -> deriveThemedSelectionAccent(glow, useDarkInk = false)
  lightMix >= 0.999f -> deriveThemedSelectionAccent(glow, useDarkInk = true)
  else -> lerp(deriveThemedSelectionAccent(glow, useDarkInk = false), deriveThemedSelectionAccent(glow, useDarkInk = true), lightMix)
}

private fun presetTickColors(presets: List<CardPreset>, familyStarts: Set<Int>, useDarkInk: Boolean): List<Color> = presets.mapIndexed { idx, preset ->
  if (idx in familyStarts) {
    familyMajorTickColor(preset.collection, useDarkInk)
  } else {
    calibratePresetTickColor(CardPresets.swatchTint(preset), useDarkInk)
  }
}

internal data class StackedHitTarget(
  val presetIdx: Int,
  val familyIdx: Int,
  val isFoldedDeck: Boolean,
)

// Exact horizontal bounding-box hit-testing in zIndex order for both compact decks and expanded 2x4 pages.
internal fun hitTestGalleryCard(
  poses: Array<GalleryCardPose>,
  spans: List<FamilySpan>,
  familyFronts: IntArray,
  geometry: ExpandedGridGeometry,
  tapXDp: Float,
  tapYFromBottomDp: Float,
): StackedHitTarget? {
  val halfW = geometry.cardWidthDp * 0.5f
  val halfH = geometry.cardHeightDp * 0.5f
  var bestIdx = -1
  var bestZ = Float.NEGATIVE_INFINITY

  for (i in poses.indices) {
    val pose = poses[i]
    val isSelectedExpandedSlot = pose.scale > 0.9f && pose.focusProx > 0.9f
    if (!pose.visible && !isSelectedExpandedSlot) continue
    val extraPad = if (pose.foldAmount > 0.5f) 6f else 3f
    val boundX = halfW * pose.scale + extraPad
    val boundY = halfH * pose.scale + extraPad
    if (abs(tapXDp - pose.xDp) <= boundX && abs(tapYFromBottomDp - pose.yFromBottomDp) <= boundY && pose.zIndex > bestZ) {
      bestZ = pose.zIndex
      bestIdx = i
    }
  }

  if (bestIdx < 0) return null

  val pose = poses[bestIdx]
  if (pose.foldAmount > 0.5f) {
    val span = spans[pose.familyIdx]
    val frontIdx = familyFronts.getOrElse(pose.familyIdx) { span.startIdx }.coerceIn(span.startIdx, span.endIdx)
    return StackedHitTarget(frontIdx, pose.familyIdx, isFoldedDeck = true)
  }

  return StackedHitTarget(bestIdx, pose.familyIdx, isFoldedDeck = false)
}

internal fun hitTestVisibleFamilyLabel(labelXs: FloatArray, tapOffsetDp: Float): Int? {
  var bestFamily = -1
  var bestDist = Float.POSITIVE_INFINITY
  for (f in labelXs.indices) {
    val labelX = labelXs[f]
    if (abs(labelX) >= StackedDeckMath.LABEL_FADE_END_DP) continue
    val dist = abs(labelX - tapOffsetDp)
    if (dist <= StackedDeckMath.LABEL_HIT_MAX_DIST_DP && dist < bestDist) {
      bestDist = dist
      bestFamily = f
    }
  }
  return bestFamily.takeIf { it >= 0 }
}

private fun familyMajorTickColor(collection: PresetCollection, useDarkInk: Boolean): Color = when (collection) {
  PresetCollection.LIGHT -> if (useDarkInk) Color(0xFFA89C89) else Color(0xFFEDE6DA)
  PresetCollection.METALS -> if (useDarkInk) Color(0xFF8A7558) else Color(0xFFE0CCA9)
  PresetCollection.NEUTRALS -> if (useDarkInk) Color(0xFF666B75) else Color(0xFF9EA4B0)
  PresetCollection.BLUES -> Color(0xFF4788EE)
  PresetCollection.GREENS -> Color(0xFF28B589)
  PresetCollection.WARM -> Color(0xFFE05E3E)
  PresetCollection.PURPLES -> Color(0xFFB357E0)
  PresetCollection.MIXES -> Color(0xFFE8915C)
}

private fun calibratePresetTickColor(tint: Color, useDarkInk: Boolean): Color {
  val ok = CardColorRecipe.packedArgbToOklch(tint.toArgb().toLong() and 0xFFFFFFFFL)
  val targetL = if (useDarkInk) ok.l.coerceIn(0.42f, 0.70f) else ok.l.coerceIn(0.58f, 0.86f)
  val desiredC = if (ok.c < 0.012f) ok.c else (ok.c * 1.18f).coerceAtMost(0.19f)
  val gamutCap = CardColorRecipe.maxChromaInSrgb(targetL, ok.h) * 0.90f
  return Color(CardColorRecipe.oklchToPackedArgb(targetL, minOf(desiredC, gamutCap), ok.h))
}
