package app.cardnest.ui.screens.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.cardnest.ui.components.card.CardColorRecipe
import app.cardnest.ui.components.card.CardPreset
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.PresetCollection
import app.cardnest.ui.components.card.finishSpecimenSurface
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.theme.CardFonts
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

internal object StackedDeckMath {
  // ISO 7810 ID-1 (1.585:1) physical card ratios scaled for visual parity with Finish medallions on 411dp phones.
  const val BASE_CARD_WIDTH_DP = 84f
  const val BASE_CARD_HEIGHT_DP = 53f
  const val OPEN_STEP_DP = 106f // 12dp breathing gap between 104dp focused card and 84dp neighbor
  const val FIRST_DECK_STEP_DP = 108f // 17dp front gap / ~12dp fanned clearance from focused card
  const val FOLDED_DECK_STEP_DP = 92f // Keeps 2nd adjacent folded deck peeking ~44.5dp on 411dp screens
  const val UNFOLD_WINDOW = 1.0f // Neighboring families stay 100% folded at rest on boundary cards
  const val DEAL_FULL_RADIUS = 2.1f // Internal gaps within 2.1 cards of focus are fully open
  const val DEAL_TAPER_SPAN = 1.0f // Outer off-screen gaps taper closed so 9-card families deal calmly without whipping outer decks
  const val FOCUS_SCALE = 104f / BASE_CARD_WIDTH_DP // 84x53 -> 104x65.6 dp centered
  const val FOLDED_FRONT_SCALE = 78f / BASE_CARD_WIDTH_DP // 84x53 -> 78x49.2 dp folded deck front

  // Uniform finger travel per preset on the rail (no extra force at group boundaries), with a subtle visual tick gap.
  const val RAIL_DRAG_STEP_DP = 16.5f
  const val RAIL_PRESET_STEP_DP = 16f
  const val RAIL_FAMILY_EXTRA_DP = 5f
  const val RAIL_FLICK_DEADZONE_DP_PER_SEC = 340f
  const val RAIL_FLICK_GAIN = 0.095f
  const val RAIL_FLICK_MAX_PRESETS = 10f
  const val LABEL_PITCH_DP = 106f
  const val LABEL_FADE_START_DP = 128f
  const val LABEL_FADE_END_DP = 176f
  const val LABEL_HIT_MAX_DIST_DP = 48f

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

  fun familyOpenness(span: FamilySpan, u: Float): Float {
    val dist = when {
      u < span.startIdx -> span.startIdx - u
      u > span.endIdx -> u - span.endIdx
      else -> 0f
    }
    val raw = (1f - dist / UNFOLD_WINDOW).coerceIn(0f, 1f)
    return raw * raw * (3f - 2f * raw)
  }

  fun familyIndexForPreset(spans: List<FamilySpan>, presetIdx: Int): Int {
    if (spans.isEmpty()) return 0
    return spans.indexOfFirst { presetIdx in it.startIdx..it.endIdx }.coerceAtLeast(0)
  }

  fun projectRailFlickDeltaPresets(vxDpPerSec: Float, dirSign: Float, heldStill: Boolean): Float {
    if (heldStill) return 0f
    val absVx = abs(vxDpPerSec)
    if (absVx <= RAIL_FLICK_DEADZONE_DP_PER_SEC) return 0f
    val excessVx = sign(vxDpPerSec) * (absVx - RAIL_FLICK_DEADZONE_DP_PER_SEC)
    return (-(excessVx * dirSign) / RAIL_DRAG_STEP_DP * RAIL_FLICK_GAIN)
      .coerceIn(-RAIL_FLICK_MAX_PRESETS, RAIL_FLICK_MAX_PRESETS)
  }

  fun computeCardPoses(presets: List<CardPreset>, spans: List<FamilySpan>, u: Float, travelSuppression: Float = 0f): Array<StackedCardPose> {
    val n = presets.size
    if (n == 0) return emptyArray()
    val focusGain = (1f - travelSuppression).coerceIn(0f, 1f)

    val familyIdxOf = IntArray(n)
    val openOfFamily = FloatArray(spans.size)
    val rightOfFocusFamily = BooleanArray(spans.size)
    spans.forEachIndexed { fIdx, span ->
      openOfFamily[fIdx] = familyOpenness(span, u)
      rightOfFocusFamily[fIdx] = span.startIdx.toFloat() >= u
      for (i in span.startIdx..span.endIdx) {
        familyIdxOf[i] = fIdx
      }
    }

    // Left-to-right gap accumulator with capped off-screen dealing window so crossing into a 7-9 card family
    // calmly deals the visible slots without whipping outer decks sideways at 7-8x finger speed.
    val rawX = FloatArray(n)
    rawX[0] = 0f
    for (i in 1 until n) {
      val fPrev = familyIdxOf[i - 1]
      val fCurr = familyIdxOf[i]
      val stepDp = if (fPrev != fCurr) {
        val anyOpen = maxOf(openOfFamily[fPrev], openOfFamily[fCurr])
        FOLDED_DECK_STEP_DP + (FIRST_DECK_STEP_DP - FOLDED_DECK_STEP_DP) * anyOpen
      } else {
        val familyO = openOfFamily[fCurr]
        val gapCenter = i - 0.5f
        val distFromU = abs(gapCenter - u)
        val localRaw = (1f - ((distFromU - DEAL_FULL_RADIUS) / DEAL_TAPER_SPAN)).coerceIn(0f, 1f)
        val localWindow = localRaw * localRaw * (3f - 2f * localRaw)
        OPEN_STEP_DP * familyO * localWindow
      }
      rawX[i] = rawX[i - 1] + stepDp
    }

    val clampedU = u.coerceIn(0f, (n - 1).toFloat())
    val lo = floor(clampedU).toInt().coerceIn(0, n - 1)
    val hi = (lo + 1).coerceAtMost(n - 1)
    val frac = clampedU - lo
    val anchorX = rawX[lo] + (rawX[hi] - rawX[lo]) * frac

    return Array(n) { i ->
      val fIdx = familyIdxOf[i]
      val span = spans[fIdx]
      val o = openOfFamily[fIdx]
      val foldAmount = 1f - o
      val rightOfFocus = rightOfFocusFamily[fIdx]
      val sideSign = if (rightOfFocus) 1f else -1f
      val depth = if (rightOfFocus) (i - span.startIdx) else (span.endIdx - i)
      val clampedDepth = depth.coerceAtMost(2)

      val distFromU = abs(i - u)
      val rawFocus = (1f - distFromU / 0.80f).coerceIn(0f, 1f)
      // Suppress focus pop/lift during high-speed travel or multi-card flights so skipped cards never strobe through center.
      val focusProx = rawFocus * rawFocus * (3f - 2f * rawFocus) * focusGain

      // Asymmetric 3-card fan breaks collinearity so compact dark stacks immediately read as physical card decks.
      val fanOffsetX = when (clampedDepth) {
        1 -> 4.5f * sideSign * foldAmount
        2 -> -3.8f * sideSign * foldAmount
        else -> 0f
      }
      val fanRotationDeg = when (clampedDepth) {
        1 -> 6.5f * sideSign * foldAmount
        2 -> -5.8f * sideSign * foldAmount
        else -> 0f
      }
      val fanY = when (clampedDepth) {
        0 -> 4.5f
        1 -> -1.5f
        else -> -4.0f
      }

      val xDp = rawX[i] - anchorX + fanOffsetX
      val openY = 3.0f - 6.5f * focusProx
      val yDp = openY * o + fanY * foldAmount

      val baseCardScale = FOLDED_FRONT_SCALE + (1f - FOLDED_FRONT_SCALE) * o
      val layerScaleFactor = when (clampedDepth) {
        1 -> 1f - 0.06f * foldAmount
        2 -> 1f - 0.11f * foldAmount
        else -> 1f
      }
      val scale = baseCardScale * layerScaleFactor + focusProx * (FOCUS_SCALE - baseCardScale)
      val backShade = when (clampedDepth) {
        1 -> 0.12f * foldAmount
        2 -> 0.22f * foldAmount
        else -> 0f
      }

      val z = when {
        focusProx > 0.01f -> 100f + focusProx * 20f
        o > 0.5f -> 50f - distFromU * 0.5f
        else -> 40f - depth * 4f
      }

      val isHiddenDeepInDeck = o < 0.02f && depth > 2
      val onScreen = abs(xDp) < 265f && !isHiddenDeepInDeck

      StackedCardPose(
        xDp = xDp,
        yDp = yDp,
        rotationDeg = fanRotationDeg,
        scale = scale,
        zIndex = z,
        focusProx = focusProx,
        foldAmount = foldAmount,
        familyIdx = fIdx,
        sideSign = sideSign,
        stackDepth = clampedDepth,
        backCardShade = backShade,
        visible = onScreen,
      )
    }
  }

  fun computeRailPositionsDp(presets: List<CardPreset>): FloatArray {
    if (presets.isEmpty()) return FloatArray(0)
    val pos = FloatArray(presets.size)
    var cursor = 0f
    for (i in presets.indices) {
      if (i > 0) {
        val extra = if (presets[i].collection != presets[i - 1].collection) RAIL_FAMILY_EXTRA_DP else 0f
        cursor += RAIL_PRESET_STEP_DP + extra
      }
      pos[i] = cursor
    }
    return pos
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

  // Smooth label coordinates driven by a dedicated spring-smoothed family index (zero boundary velocity spike).
  fun computeFamilyLabelX(spans: List<FamilySpan>, smoothedFamilyIdx: Float): FloatArray {
    if (spans.isEmpty()) return FloatArray(0)
    return FloatArray(spans.size) { f ->
      (f - smoothedFamilyIdx) * LABEL_PITCH_DP
    }
  }
}

@Composable
fun PresetStudioStage(selectedPresetId: String?, isEdited: Boolean, useDarkInk: Boolean, dockSurface: Color, stageGlow: Color, onStage: Color, onStageMuted: Color, tiltProvider: () -> Offset, haptics: CardNestHaptics, onSelectPreset: (CardPreset) -> Unit, onResetPreset: () -> Unit) {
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

  val scrollIndex = remember { Animatable(selectedIdx.toFloat()) }
  val activeGestureOwner = remember { mutableStateOf<Any?>(null) }
  val isDragging = remember { mutableStateOf(false) }
  val isFastDragging = remember { mutableStateOf(false) }
  val flightTargetIdx = remember { mutableStateOf<Int?>(null) }
  val settleSpec = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f) }

  // Travel mode suppresses thumbnail focus pop and label highlight during fast swipes or multi-card flights,
  // smoothly blooming selection back in only as the strip decelerates onto its landing card.
  val isInTravel by remember {
    derivedStateOf {
      val target = flightTargetIdx.value
      val flyingFar = target != null && abs(scrollIndex.value - target) > 0.65f
      isFastDragging.value || flyingFar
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

  // Dedicated critically damped label track. During flights/jumps it aims straight for the destination family
  // so skipped groups glide past muted without ever pausing or lighting up as selected.
  val desiredLabelFamily by remember(spans, presets) {
    derivedStateOf {
      val target = flightTargetIdx.value
      val idx = (target ?: scrollIndex.value.roundToInt()).coerceIn(0, presets.lastIndex)
      StackedDeckMath.familyIndexForPreset(spans, idx)
    }
  }
  val labelTrackFamily = remember { Animatable(desiredLabelFamily.toFloat()) }
  val labelSpringSpec = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 360f) }

  LaunchedEffect(desiredLabelFamily) {
    labelTrackFamily.animateTo(desiredLabelFamily.toFloat(), labelSpringSpec)
  }

  // Tactile press-peek state for folded family stacks.
  val pressedDeckFamily = remember { mutableStateOf<Int?>(null) }
  val deckPressProgress = remember { Animatable(0f) }
  val deckPressSpec = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 850f) }

  val currentSelectedIdx by rememberUpdatedState(selectedIdx)
  val currentIsEdited by rememberUpdatedState(isEdited)
  val currentOnSelect by rememberUpdatedState(onSelectPreset)
  val currentOnReset by rememberUpdatedState(onResetPreset)

  fun launchScrollFlight(targetIdx: Int, initialVelocityPresetsPerSec: Float = 0f) {
    val jumpDist = abs(scrollIndex.value - targetIdx)
    flightTargetIdx.value = targetIdx
    scope.launch {
      try {
        val spec = when {
          jumpDist > 5f -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 175f)
          jumpDist > 1.5f -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f)
          else -> settleSpec
        }
        scrollIndex.animateTo(
          targetValue = targetIdx.toFloat(),
          animationSpec = spec,
          initialVelocity = initialVelocityPresetsPerSec.coerceIn(-45f, 45f),
        )
      } finally {
        if (flightTargetIdx.value == targetIdx) {
          flightTargetIdx.value = null
        }
      }
    }
  }

  LaunchedEffect(selectedIdx) {
    val target = selectedIdx.toFloat()
    if (!isDragging.value && flightTargetIdx.value != selectedIdx && abs(scrollIndex.targetValue - target) > 0.01f) {
      launchScrollFlight(selectedIdx)
    }
  }

  val themedAccent = deriveThemedSelectionAccent(stageGlow, useDarkInk)
  val cardCornerRadius = 8.dp
  val cardShape = remember { RoundedCornerShape(cardCornerRadius) }
  val densityScale = density.density
  val deckStepPx = with(density) { StackedDeckMath.OPEN_STEP_DP.dp.toPx() }
  val railDragStepPx = with(density) { StackedDeckMath.RAIL_DRAG_STEP_DP.dp.toPx() }
  val deckFadePx = with(density) { 18.dp.toPx() }
  val railFadePx = with(density) { 40.dp.toPx() }

  val tickColors = remember(presets, useDarkInk, familyStartSet) {
    presets.mapIndexed { idx, preset ->
      if (idx in familyStartSet) {
        familyMajorTickColor(preset.collection, useDarkInk)
      } else {
        calibratePresetTickColor(CardPresets.swatchTint(preset), useDarkInk)
      }
    }
  }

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

  val currentFamilyIdx = remember(selectedIdx, spans) { StackedDeckMath.familyIndexForPreset(spans, selectedIdx) }
  val stageSemantics = Modifier.semantics {
    val editedSuffix = if (isEdited) ", customized" else ""
    contentDescription = "Preset decks, ${presets[selectedIdx].name}$editedSuffix, ${presets[selectedIdx].collection.label}"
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
      if (currentFamilyIdx > 0) {
        add(
          CustomAccessibilityAction("Previous family, ${spans[currentFamilyIdx - 1].collection.label}") {
            haptics.bookend(upper = false)
            onSelectPreset(presets[spans[currentFamilyIdx - 1].startIdx])
            true
          },
        )
      }
      if (currentFamilyIdx < spans.lastIndex) {
        add(
          CustomAccessibilityAction("Next family, ${spans[currentFamilyIdx + 1].collection.label}") {
            haptics.bookend(upper = false)
            onSelectPreset(presets[spans[currentFamilyIdx + 1].startIdx])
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

  val deckGestureModifier = Modifier
    .fillMaxWidth()
    .height(94.dp)
    .then(stageSemantics)
    .pointerInput(presets, spans, deckStepPx, dirSign) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (activeGestureOwner.value != null) return@awaitEachGesture
        val ownerToken = Any()
        activeGestureOwner.value = ownerToken

        val velocityTracker = VelocityTracker()
        velocityTracker.addPointerInputChange(down)
        var moved = false
        var completedCleanly = false
        var cancelledByVertical = false
        var lastMoveUptimeMillis = down.uptimeMillis
        var releaseUptimeMillis = down.uptimeMillis
        var prevSampleMillis = down.uptimeMillis
        var smoothedSpeedPresetsPerSec = 0f
        var heroDebounceJob: Job? = null
        var fastDecayJob: Job? = null
        var lastDispatchedIdx = currentSelectedIdx
        var lastCenterIdx = scrollIndex.value.roundToInt().coerceIn(0, presets.lastIndex)
        var rawPosition = scrollIndex.value
        val startX = down.position.x
        val startY = down.position.y
        val trackWidth = size.width.toFloat().coerceAtLeast(1f)
        val trackHeight = size.height.toFloat().coerceAtLeast(1f)

        fun scheduleDeferredHeroUpdate(idx: Int) {
          heroDebounceJob?.cancel()
          heroDebounceJob = scope.launch {
            delay(75L)
            if (activeGestureOwner.value === ownerToken && idx != lastDispatchedIdx) {
              lastDispatchedIdx = idx
              currentOnSelect(presets[idx])
            }
          }
        }

        // Tactile press-peek when landing directly on a folded family deck.
        val downTapXDp = ((startX - trackWidth * 0.5f) / densityScale) * dirSign
        val downTapYDp = (startY - trackHeight * 0.5f) / densityScale
        val downPoses = StackedDeckMath.computeCardPoses(presets, spans, scrollIndex.value)
        val downHit = hitTestStackedTarget(downPoses, spans, downTapXDp, downTapYDp)
        val landedOnFoldedFamily = downHit?.takeIf { it.isFoldedDeck }?.familyIdx
        if (landedOnFoldedFamily != null) {
          pressedDeckFamily.value = landedOnFoldedFamily
          haptics.sliderTick(progress = 0.16f, velocityFactor = 0.10f)
          scope.launch { deckPressProgress.animateTo(1f, deckPressSpec) }
        }

        flightTargetIdx.value = null
        isDragging.value = true
        isFastDragging.value = false
        scope.launch { scrollIndex.stop() }

        try {
          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
              if (!change.isConsumed) {
                velocityTracker.addPointerInputChange(change)
                releaseUptimeMillis = change.uptimeMillis
                completedCleanly = true
              }
              break
            }
            if (change.isConsumed) break

            val dx = change.position.x - change.previousPosition.x
            if (!moved) {
              val totalDx = abs(change.position.x - startX)
              val totalDy = abs(change.position.y - startY)
              if (totalDy >= viewConfig.touchSlop && totalDy >= totalDx) {
                cancelledByVertical = true
                break
              }
              if (totalDx >= viewConfig.touchSlop && totalDx > totalDy) {
                moved = true
                if (pressedDeckFamily.value != null) {
                  scope.launch {
                    deckPressProgress.animateTo(0f, deckPressSpec)
                    pressedDeckFamily.value = null
                  }
                }
              }
            }

            if (moved) {
              velocityTracker.addPointerInputChange(change)
              val dtSec = ((change.uptimeMillis - prevSampleMillis).coerceAtLeast(4L)) / 1000f
              prevSampleMillis = change.uptimeMillis
              val instSpeed = (abs(dx) / deckStepPx) / dtSec
              smoothedSpeedPresetsPerSec = smoothedSpeedPresetsPerSec * 0.55f + instSpeed * 0.45f

              if (smoothedSpeedPresetsPerSec > 5.0f) {
                isFastDragging.value = true
                fastDecayJob?.cancel()
                fastDecayJob = scope.launch {
                  delay(85L)
                  if (activeGestureOwner.value === ownerToken) {
                    isFastDragging.value = false
                  }
                }
              } else if (smoothedSpeedPresetsPerSec < 2.2f) {
                fastDecayJob?.cancel()
                isFastDragging.value = false
              }

              if (abs(dx) > 0.5f) {
                lastMoveUptimeMillis = change.uptimeMillis
              }
              rawPosition -= (dx * dirSign) / deckStepPx
              val clamped = when {
                rawPosition < 0f -> rawPosition * 0.22f
                rawPosition > presets.lastIndex.toFloat() -> presets.lastIndex.toFloat() + (rawPosition - presets.lastIndex.toFloat()) * 0.22f
                else -> rawPosition
              }
              scope.launch { scrollIndex.snapTo(clamped) }

              val nextIdx = clamped.coerceIn(0f, presets.lastIndex.toFloat()).roundToInt()
              if (nextIdx != lastCenterIdx) {
                heroDebounceJob?.cancel()
                val crossedFamily = presets[nextIdx].collection != presets[lastCenterIdx].collection
                lastCenterIdx = nextIdx
                if (crossedFamily) {
                  haptics.bookend(upper = false)
                } else {
                  haptics.segmentTick()
                }
                if (isFastDragging.value) {
                  scheduleDeferredHeroUpdate(nextIdx)
                } else if (nextIdx != lastDispatchedIdx) {
                  lastDispatchedIdx = nextIdx
                  currentOnSelect(presets[nextIdx])
                }
              }
              change.consume()
            }
          }
        } finally {
          heroDebounceJob?.cancel()
          fastDecayJob?.cancel()
          if (activeGestureOwner.value === ownerToken) {
            isDragging.value = false
            isFastDragging.value = false
            if (pressedDeckFamily.value != null) {
              scope.launch {
                deckPressProgress.animateTo(0f, deckPressSpec)
                pressedDeckFamily.value = null
              }
            }

            val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
            val releaseVxPx = if (moved && completedCleanly && !cancelledByVertical && !heldStill) velocityTracker.calculateVelocity().x else 0f
            val releaseVelocityPresetsPerSec = -(releaseVxPx * dirSign) / deckStepPx

            val tapHit = if (completedCleanly && !cancelledByVertical && !moved) {
              val tapXDp = ((startX - trackWidth * 0.5f) / densityScale) * dirSign
              val tapYDp = (startY - trackHeight * 0.5f) / densityScale
              val poses = StackedDeckMath.computeCardPoses(presets, spans, scrollIndex.value)
              hitTestStackedTarget(poses, spans, tapXDp, tapYDp)
            } else {
              null
            }

            val targetIdx = if (!completedCleanly || cancelledByVertical) {
              currentSelectedIdx.coerceIn(0, presets.lastIndex)
            } else if (!moved) {
              tapHit?.presetIdx ?: currentSelectedIdx.coerceIn(0, presets.lastIndex)
            } else {
              val deltaCards = (releaseVelocityPresetsPerSec * 0.16f).coerceIn(-6f, 6f)
              (scrollIndex.value + deltaCards).roundToInt().coerceIn(0, presets.lastIndex)
            }

            if (completedCleanly && !cancelledByVertical) {
              if (!moved) {
                if (tapHit != null) {
                  if (tapHit.presetIdx == lastDispatchedIdx && currentIsEdited) {
                    haptics.confirm()
                    currentOnReset()
                  } else if (tapHit.presetIdx != lastDispatchedIdx) {
                    val crossedFamily = presets[tapHit.presetIdx].collection != presets[lastDispatchedIdx].collection
                    if (crossedFamily) haptics.bookend(upper = false) else haptics.segmentTick()
                    lastDispatchedIdx = tapHit.presetIdx
                    currentOnSelect(presets[tapHit.presetIdx])
                  }
                }
              } else if (targetIdx != lastDispatchedIdx) {
                lastDispatchedIdx = targetIdx
                currentOnSelect(presets[targetIdx])
              }
            }

            activeGestureOwner.value = null
            launchScrollFlight(targetIdx, if (moved) releaseVelocityPresetsPerSec else 0f)
          }
        }
      }
    }

  val railGestureModifier = Modifier
    .fillMaxWidth()
    .height(60.dp)
    .systemGestureExclusion()
    .pointerInput(presets, spans, railPosDp, railDragStepPx, densityScale, dirSign) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (activeGestureOwner.value != null) return@awaitEachGesture
        val ownerToken = Any()
        activeGestureOwner.value = ownerToken

        val velocityTracker = VelocityTracker()
        velocityTracker.addPointerInputChange(down)
        var moved = false
        var completedCleanly = false
        var cancelledByVertical = false
        var lastMoveUptimeMillis = down.uptimeMillis
        var releaseUptimeMillis = down.uptimeMillis
        var prevSampleMillis = down.uptimeMillis
        var smoothedSpeedPresetsPerSec = 0f
        var debounceJob: Job? = null
        var fastDecayJob: Job? = null
        var lastDispatchedIdx = currentSelectedIdx
        var lastTickIdx = scrollIndex.value.roundToInt().coerceIn(0, presets.lastIndex)
        var rawPosition = scrollIndex.value
        val minRailDp = railPosDp.firstOrNull() ?: 0f
        val maxRailDp = railPosDp.lastOrNull() ?: 0f
        val startX = down.position.x
        val startY = down.position.y
        val trackWidth = size.width.toFloat().coerceAtLeast(1f)

        fun scheduleHeroUpdate(idx: Int) {
          debounceJob?.cancel()
          if (idx == lastDispatchedIdx) return
          debounceJob = scope.launch {
            delay(80L)
            if (activeGestureOwner.value === ownerToken && idx != lastDispatchedIdx) {
              lastDispatchedIdx = idx
              currentOnSelect(presets[idx])
            }
          }
        }

        flightTargetIdx.value = null
        isDragging.value = true
        isFastDragging.value = false
        scope.launch { scrollIndex.stop() }

        try {
          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
              if (!change.isConsumed) {
                velocityTracker.addPointerInputChange(change)
                releaseUptimeMillis = change.uptimeMillis
                completedCleanly = true
              }
              break
            }
            if (change.isConsumed) break

            val dx = change.position.x - change.previousPosition.x
            if (!moved) {
              val totalDx = abs(change.position.x - startX)
              val totalDy = abs(change.position.y - startY)
              if (totalDy >= viewConfig.touchSlop && totalDy >= totalDx) {
                cancelledByVertical = true
                break
              }
              if (totalDx >= viewConfig.touchSlop * 0.7f && totalDx > totalDy) {
                moved = true
              }
            }

            if (moved) {
              velocityTracker.addPointerInputChange(change)
              val dtSec = ((change.uptimeMillis - prevSampleMillis).coerceAtLeast(4L)) / 1000f
              prevSampleMillis = change.uptimeMillis
              val instSpeed = (abs(dx) / railDragStepPx) / dtSec
              smoothedSpeedPresetsPerSec = smoothedSpeedPresetsPerSec * 0.55f + instSpeed * 0.45f

              if (smoothedSpeedPresetsPerSec > 7.5f) {
                isFastDragging.value = true
                fastDecayJob?.cancel()
                fastDecayJob = scope.launch {
                  delay(90L)
                  if (activeGestureOwner.value === ownerToken) {
                    isFastDragging.value = false
                  }
                }
              } else if (smoothedSpeedPresetsPerSec < 3.0f) {
                fastDecayJob?.cancel()
                isFastDragging.value = false
              }

              if (abs(dx) > 0.5f) {
                lastMoveUptimeMillis = change.uptimeMillis
              }
              // Uniform finger travel per preset (zero extra resistance when crossing family boundaries).
              rawPosition -= (dx * dirSign) / railDragStepPx
              val elasticU = when {
                rawPosition < 0f -> rawPosition * 0.22f
                rawPosition > presets.lastIndex.toFloat() -> presets.lastIndex.toFloat() + (rawPosition - presets.lastIndex.toFloat()) * 0.22f
                else -> rawPosition
              }
              scope.launch { scrollIndex.snapTo(elasticU) }

              val idx = elasticU.coerceIn(0f, presets.lastIndex.toFloat()).roundToInt()
              if (idx != lastTickIdx) {
                val crossedFamily = presets[idx].collection != presets[lastTickIdx].collection
                lastTickIdx = idx
                if (crossedFamily) {
                  haptics.bookend(upper = false)
                } else {
                  haptics.sliderTick(progress = 0.14f, velocityFactor = 0.16f)
                }
                scheduleHeroUpdate(idx)
              }
              change.consume()
            }
          }
        } finally {
          debounceJob?.cancel()
          fastDecayJob?.cancel()
          if (activeGestureOwner.value === ownerToken) {
            isDragging.value = false
            isFastDragging.value = false

            val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
            val vxDpPerSec = if (moved && completedCleanly && !cancelledByVertical && !heldStill) {
              velocityTracker.calculateVelocity().x / densityScale
            } else {
              0f
            }
            val releaseVelocityPresetsPerSec = -(vxDpPerSec * dirSign) / StackedDeckMath.RAIL_DRAG_STEP_DP

            val targetIdx = if (!completedCleanly || cancelledByVertical) {
              currentSelectedIdx.coerceIn(0, presets.lastIndex)
            } else if (!moved) {
              val tapOffsetDp = ((startX - trackWidth * 0.5f) / densityScale) * dirSign
              val tappedLowerLabelRow = startY > size.height * 0.50f
              if (tappedLowerLabelRow) {
                val labelXs = StackedDeckMath.computeFamilyLabelX(spans, labelTrackFamily.value)
                val hitFamily = hitTestVisibleFamilyLabel(labelXs, tapOffsetDp)
                val currentFamily = StackedDeckMath.familyIndexForPreset(spans, lastDispatchedIdx)
                if (hitFamily != null && hitFamily != currentFamily) {
                  spans[hitFamily].startIdx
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

            if (completedCleanly && !cancelledByVertical && targetIdx != lastDispatchedIdx) {
              val crossedFamily = presets[targetIdx].collection != presets[lastDispatchedIdx].collection
              if (!moved) {
                if (crossedFamily) haptics.bookend(upper = false) else haptics.segmentTick()
              }
              lastDispatchedIdx = targetIdx
              currentOnSelect(presets[targetIdx])
            }

            activeGestureOwner.value = null
            launchScrollFlight(targetIdx, if (moved) releaseVelocityPresetsPerSec else 0f)
          }
        }
      }
    }

  val deckEdgeFadeModifier = Modifier
    .fillMaxSize()
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
      drawContent()
      if (size.width > deckFadePx * 2f) {
        drawRect(
          brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = deckFadePx),
          topLeft = Offset.Zero,
          size = Size(deckFadePx, size.height),
          blendMode = BlendMode.DstIn,
        )
        drawRect(
          brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - deckFadePx, endX = size.width),
          topLeft = Offset(size.width - deckFadePx, 0f),
          size = Size(deckFadePx, size.height),
          blendMode = BlendMode.DstIn,
        )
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

  val currentTravelSuppression = travelSuppression.value
  val poses = StackedDeckMath.computeCardPoses(presets, spans, scrollIndex.value, currentTravelSuppression)
  val activePressedFamily = pressedDeckFamily.value

  Column(Modifier.fillMaxSize().padding(top = 6.dp, bottom = 6.dp), Arrangement.Top, Alignment.CenterHorizontally) {
    Box(deckGestureModifier, contentAlignment = Alignment.Center) {
      Box(deckEdgeFadeModifier, contentAlignment = Alignment.Center) {
        for (i in presets.indices) {
          val pose = poses[i]
          if (!pose.visible) continue
          val preset = presets[i]

          key(preset.id) {
            val spec = remember(preset.id) { CardPresets.fromPreset(preset) }
            val recessAlpha = (if (useDarkInk) 0.16f else 0.22f) * (1f - pose.focusProx)
            val isThisDeckPressed = activePressedFamily == pose.familyIdx && pose.foldAmount > 0.5f

            Box(
              Modifier
                .zIndex(pose.zIndex)
                .size(width = StackedDeckMath.BASE_CARD_WIDTH_DP.dp, height = StackedDeckMath.BASE_CARD_HEIGHT_DP.dp)
                .graphicsLayer {
                  val press = if (isThisDeckPressed) deckPressProgress.value * pose.foldAmount else 0f
                  val pressX = when (pose.stackDepth) {
                    1 -> 3.2f * pose.sideSign * press
                    2 -> -2.8f * pose.sideSign * press
                    else -> 0f
                  }
                  val pressY = when (pose.stackDepth) {
                    0 -> 1.2f * press
                    1 -> -2.0f * press
                    else -> -2.8f * press
                  }
                  val pressRot = when (pose.stackDepth) {
                    1 -> 2.4f * pose.sideSign * press
                    2 -> -2.2f * pose.sideSign * press
                    else -> 0f
                  }
                  val pressScale = if (pose.stackDepth == 0) 1f - 0.015f * press else 1f

                  val cardShadowDp = when {
                    pose.focusProx > 0.05f -> if (useDarkInk) 2.5f + 5.0f * pose.focusProx else 3.0f + 7.0f * pose.focusProx
                    pose.foldAmount > 0.1f -> when (pose.stackDepth) {
                      0 -> (if (useDarkInk) 5.0f else 6.5f) * (1f - 0.25f * press)
                      1 -> if (useDarkInk) 2.5f else 3.5f
                      else -> 1.0f
                    }
                    else -> 1.5f
                  }

                  translationX = (pose.xDp + pressX) * densityScale * dirSign
                  translationY = (pose.yDp + pressY) * densityScale
                  rotationZ = (pose.rotationDeg + pressRot) * dirSign
                  scaleX = pose.scale * pressScale
                  scaleY = pose.scale * pressScale
                  shadowElevation = cardShadowDp.dp.toPx()
                  ambientShadowColor = Color.Black
                  spotShadowColor = Color.Black
                  clip = true
                  shape = cardShape
                },
            ) {
              Spacer(
                Modifier
                  .fillMaxSize()
                  .finishSpecimenSurface(
                    spec = spec,
                    // Shared overhead studio lamp (coupled to horizontal position) + restrained live phone tilt.
                    tiltProvider = {
                      val phoneTilt = tiltProvider()
                      val lampX = (-pose.xDp / 210f * 0.42f).coerceIn(-0.48f, 0.48f)
                      val lampY = -0.10f * pose.focusProx
                      val tiltWeight = 0.32f + 0.36f * pose.focusProx
                      Offset(
                        x = (lampX + phoneTilt.x * tiltWeight).coerceIn(-0.85f, 0.85f),
                        y = (lampY + phoneTilt.y * tiltWeight).coerceIn(-0.85f, 0.85f),
                      )
                    },
                    cornerRadius = cardCornerRadius,
                    magnify = 0.62f + pose.focusProx * 0.08f,
                    showRim = true,
                  ),
              )

              if (recessAlpha > 0.005f) {
                Spacer(Modifier.fillMaxSize().background(dockSurface.copy(alpha = recessAlpha)))
              }

              val stackDepthShade = pose.backCardShade * (if (useDarkInk) 0.55f else 1.0f)
              if (stackDepthShade > 0.005f) {
                Spacer(Modifier.fillMaxSize().background(Color.Black.copy(alpha = stackDepthShade)))
              }

              // Overhead studio top-edge specular bevel catchlight (material light, never a colored outline border).
              Spacer(
                Modifier
                  .fillMaxSize()
                  .drawBehind {
                    val radiusPx = cardCornerRadius.toPx()
                    val strokePx = 0.75.dp.toPx()
                    val half = strokePx * 0.5f

                    val topAlpha = if (spec.useDarkInk) {
                      0.32f + 0.28f * pose.focusProx
                    } else {
                      when {
                        pose.focusProx > 0.05f -> 0.14f + 0.18f * pose.focusProx
                        pose.stackDepth == 0 -> 0.16f
                        pose.stackDepth == 1 -> 0.12f
                        else -> 0.09f
                      }
                    }
                    val bottomAlpha = if (spec.useDarkInk) 0.09f else 0.04f
                    val bevelBrush = Brush.verticalGradient(
                      colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = topAlpha),
                        0.38f to Color.White.copy(alpha = topAlpha * 0.25f),
                        1.0f to (if (spec.useDarkInk) Color.Black else Color.White).copy(alpha = bottomAlpha),
                      ),
                    )
                    drawRoundRect(
                      brush = bevelBrush,
                      topLeft = Offset(half, half),
                      size = Size(size.width - strokePx, size.height - strokePx),
                      cornerRadius = CornerRadius(radiusPx - half, radiusPx - half),
                      style = Stroke(width = strokePx),
                    )

                    if (pose.focusProx > 0.05f) {
                      val catchlightH = 2.6.dp.toPx()
                      val sheenAlpha = (if (spec.useDarkInk) 0.36f else 0.18f) * pose.focusProx
                      drawRect(
                        brush = Brush.verticalGradient(
                          colors = listOf(Color.White.copy(alpha = sheenAlpha), Color.Transparent),
                          startY = 0f,
                          endY = catchlightH,
                        ),
                        size = Size(size.width, catchlightH),
                      )
                    }
                  },
              )
            }
          }
        }
      }
    }

    // Finish-style gliding rail: major family-colored ticks + stoppable preset-colored minor ticks + spring-smoothed centered family labels.
    Box(railGestureModifier) {
      Canvas(railEdgeFadeModifier) {
        val centerX = size.width * 0.5f
        val currentU = scrollIndex.value
        val currentRailDp = StackedDeckMath.railDpForContinuousIndex(railPosDp, currentU)
        val tickCenterY = 13.dp.toPx()
        val labelCenterY = 43.dp.toPx()
        val minorBaseHalfH = 2.8.dp.toPx()
        val majorBaseHalfH = 5.5.dp.toPx()
        val waveExtraHalfH = 1.8.dp.toPx()
        val minorStroke = 1.6.dp.toPx()
        val majorStroke = 2.2.dp.toPx()

        for (i in presets.indices) {
          val x = centerX + (railPosDp[i] - currentRailDp) * densityScale * dirSign
          if (x < -40f || x > size.width + 40f) continue

          val dist = abs(i - currentU)
          val rawWave = (1f - dist / 2.2f).coerceIn(0f, 1f)
          val wave = rawWave * rawWave * (3f - 2f * rawWave)
          val isMajor = i in familyStartSet
          val halfH = (if (isMajor) majorBaseHalfH else minorBaseHalfH) + wave * waveExtraHalfH
          val alpha = if (isMajor) 0.72f + wave * 0.28f else 0.52f + wave * 0.44f

          drawLine(
            color = tickColors[i].copy(alpha = alpha),
            start = Offset(x, tickCenterY - halfH),
            end = Offset(x, tickCenterY + halfH),
            strokeWidth = if (isMajor) majorStroke else minorStroke,
            cap = StrokeCap.Round,
          )
        }

        val labelXs = StackedDeckMath.computeFamilyLabelX(spans, labelTrackFamily.value)
        val labelFocusGain = 1f - travelSuppression.value * 0.85f
        for (f in spans.indices) {
          val xDp = labelXs[f]
          val x = centerX + xDp * densityScale * dirSign
          if (x < -80f || x > size.width + 80f) continue

          val absDp = abs(xDp)
          val fadeSpan = StackedDeckMath.LABEL_FADE_END_DP - StackedDeckMath.LABEL_FADE_START_DP
          val edgeAlpha = 1f - ((absDp - StackedDeckMath.LABEL_FADE_START_DP) / fadeSpan).coerceIn(0f, 1f)
          if (edgeAlpha <= 0.01f) continue

          val rawProx = (1f - absDp / 88f).coerceIn(0f, 1f)
          val easedProx = rawProx * rawProx * (3f - 2f * rawProx)
          // Only brighten and scale the actual target family label so skipped groups glide past calmly without flashing selected.
          val activeHighlight = if (f == desiredLabelFamily) easedProx * labelFocusGain else 0f
          val labelScale = 0.80f + activeHighlight * 0.20f
          val baseColor = lerp(onStageMuted.copy(alpha = 0.50f), onStage, activeHighlight)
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

      // Stationary themed center needle outside the horizontal fade mask.
      Canvas(Modifier.fillMaxWidth().height(26.dp)) {
        val centerX = size.width * 0.5f
        val tickCenterY = 13.dp.toPx()
        val needleHalfH = 8.dp.toPx()
        drawLine(
          color = themedAccent,
          start = Offset(centerX, tickCenterY - needleHalfH),
          end = Offset(centerX, tickCenterY + needleHalfH),
          strokeWidth = 2.2.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

internal data class StackedHitTarget(
  val presetIdx: Int,
  val familyIdx: Int,
  val isFoldedDeck: Boolean,
)

internal fun hitTestStackedTarget(poses: Array<StackedCardPose>, spans: List<FamilySpan>, tapXDp: Float, tapYDp: Float): StackedHitTarget? {
  val halfW = StackedDeckMath.BASE_CARD_WIDTH_DP * 0.5f
  val halfH = StackedDeckMath.BASE_CARD_HEIGHT_DP * 0.5f
  var bestIdx = -1
  var bestZ = Float.NEGATIVE_INFINITY

  for (i in poses.indices) {
    val pose = poses[i]
    if (!pose.visible) continue
    val extraPad = if (pose.foldAmount > 0.5f) 6f else 3f
    val scaledHalfW = halfW * pose.scale + extraPad
    val scaledHalfH = halfH * pose.scale + extraPad
    if (
      tapXDp in (pose.xDp - scaledHalfW)..(pose.xDp + scaledHalfW) &&
      tapYDp in (pose.yDp - scaledHalfH)..(pose.yDp + scaledHalfH) &&
      pose.zIndex > bestZ
    ) {
      bestZ = pose.zIndex
      bestIdx = i
    }
  }

  if (bestIdx < 0) return null

  val pose = poses[bestIdx]
  if (pose.foldAmount > 0.5f) {
    // Treat the entire folded deck (front slab + angled rear corners) as one generous target that enters the deck's front card.
    val span = spans[pose.familyIdx]
    val frontIdx = if (pose.sideSign >= 0f) span.startIdx else span.endIdx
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
