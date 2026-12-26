package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import app.cardnest.R
import app.cardnest.ui.components.ControlInk
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.motion.rememberTabArrival
import app.cardnest.ui.theme.CardFonts
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.intellij.lang.annotations.Language

private enum class HarmonyPreset(val label: String, val separation: Float) {
  MONO("Mono", 0f),
  FLOW("Flow", 0.45f),
  SPLIT("Split", -0.85f),
}

internal enum class ColorHudMode {
  PAD,
  PIGMENT,
  BOTH,
}

@Language("AGSL")
internal const val MOOD_PAD_AGSL = """
uniform float2 uSize;
uniform float uPigment;

float3 oklabToLinear(float3 lab) {
  float l_ = lab.x + 0.3963377774 * lab.y + 0.2158037573 * lab.z;
  float m_ = lab.x - 0.1055613458 * lab.y - 0.0638541728 * lab.z;
  float s_ = lab.x - 0.0894841775 * lab.y - 1.2914855480 * lab.z;
  float l = l_ * l_ * l_;
  float m = m_ * m_ * m_;
  float s = s_ * s_ * s_;
  return float3(
    +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
    -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
    -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
  );
}

float3 linearToSrgb(float3 c) {
  return pow(max(c, float3(1e-6)), float3(1.0 / 2.2));
}

bool inSrgbGamut(float3 rgb) {
  return rgb.r >= 0.0 && rgb.r <= 1.0 && rgb.g >= 0.0 && rgb.g <= 1.0 && rgb.b >= 0.0 && rgb.b <= 1.0;
}

float maxGamutChroma(float l, float cosH, float sinH) {
  float lo = 0.0;
  float hi = 0.28;
  for (int i = 0; i < 8; i++) {
    float mid = 0.5 * (lo + hi);
    float3 lin = oklabToLinear(float3(l, mid * cosH, mid * sinH));
    if (inSrgbGamut(lin)) {
      lo = mid;
    } else {
      hi = mid;
    }
  }
  return lo;
}

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;

  float hueRad = uv.x * 6.2831853;
  float depth = 1.0 - uv.y;
  float l = clamp(0.18 + depth * 0.72, 0.14, 0.92);
  float bell = sin(clamp(0.16 + depth * 0.74, 0.05, 0.95) * 3.14159265);
  float cosH = cos(hueRad);
  float sinH = sin(hueRad);
  float cTarget = clamp(uPigment, 0.0, 1.0) * 0.145 * bell;
  float safeMax = max(maxGamutChroma(l, cosH, sinH), 1e-4);
  float ratio = cTarget / safeMax;
  float c = safeMax * (ratio / pow(1.0 + pow(ratio, 3.0), 0.33333333));

  float3 lab = float3(l, c * cosH, c * sinH);
  float3 rgb = linearToSrgb(oklabToLinear(lab));
  return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
}
"""

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun MoodPadInstrument(recipe: CardColorRecipe, isActive: Boolean, tonalContainer: () -> Color, onTonalContainer: () -> Color, activeContainer: () -> Color, onStage: () -> Color, buttonColors: Modifier, hud: ColorHudState, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit, modifier: Modifier = Modifier) {
  val density = LocalDensity.current
  val viewConfig = LocalViewConfiguration.current
  val haptics = rememberCardNestHaptics()
  val scope = rememberCoroutineScope()

  val currentOnLive by rememberUpdatedState(onLiveRecipeChange)
  val currentOnCommit by rememberUpdatedState(onCommitRecipe)
  val currentOnCancel by rememberUpdatedState(onCancelGesture)

  val lastExternalRecipeState = remember { mutableStateOf(recipe) }
  val committedRecipeState = remember { mutableStateOf(recipe) }
  if (lastExternalRecipeState.value != recipe) {
    lastExternalRecipeState.value = recipe
    committedRecipeState.value = recipe
  }

  val liveRecipeState = remember { mutableStateOf(recipe) }
  val isDraggingPadState = remember { mutableStateOf(false) }
  val isPeekingPadState = remember { mutableStateOf(false) }
  val peekCoordsState = remember { mutableStateOf<Pair<Float, Float>?>(null) }
  val isDraggingPigmentState = remember { mutableStateOf(false) }
  val isInteractingPigmentState = remember { mutableStateOf(false) }
  val padDragGen = remember { mutableIntStateOf(0) }
  val padPeekGen = remember { mutableIntStateOf(0) }
  val pigmentGestureGen = remember { mutableIntStateOf(0) }
  // A quick drag let go while the marker is still gliding to the finger. It counts once the marker is there.
  val unfinishedDrag = remember { arrayOfNulls<() -> Unit>(1) }

  // Critically-damped glide for taps and harmony switches so reticle + ghost dots move in unison without bounce-back.
  val glideSpring = remember { spring<Float>(dampingRatio = 0.96f, stiffness = 540f) }
  val animHue = remember { Animatable(recipe.coordinates.hue) }
  val animDepth = remember { Animatable(recipe.coordinates.depth) }
  val animSeparation = remember { Animatable(recipe.coordinates.separation) }
  val animPigment = remember { Animatable(recipe.coordinates.pigment) }

  val arrival = rememberTabArrival(isActive)
  LaunchedEffect(recipe) {
    val moveSpec: AnimationSpec<Float> = if (!isActive || arrival.isArriving) snap() else glideSpring
    when {
      !isDraggingPadState.value && !isDraggingPigmentState.value -> {
        liveRecipeState.value = recipe
      }

      !isDraggingPadState.value -> {
        liveRecipeState.value = recipe.withCoordinates(pigment = liveRecipeState.value.coordinates.pigment)
      }

      !isDraggingPigmentState.value -> {
        val held = liveRecipeState.value.coordinates
        liveRecipeState.value = recipe.withCoordinates(hue = held.hue, depth = held.depth)
      }
    }

    if (!isDraggingPadState.value && !isPeekingPadState.value) {
      launch { animHue.animateTo(recipe.coordinates.hue, moveSpec) }
      launch { animDepth.animateTo(recipe.coordinates.depth, moveSpec) }
      launch { animSeparation.animateTo(recipe.coordinates.separation, moveSpec) }
    }

    if (!isDraggingPigmentState.value) {
      launch { animPigment.animateTo(recipe.coordinates.pigment, moveSpec) }
    }
  }
  LaunchedEffect(arrival) { arrival.isArriving = false }

  val hudValues = remember {
    derivedStateOf {
      val padActive = isDraggingPadState.value || isPeekingPadState.value
      val pigmentActive = isDraggingPigmentState.value || isInteractingPigmentState.value
      if (!padActive && !pigmentActive) return@derivedStateOf null
      val live = liveRecipeState.value.coordinates
      val pigment = if (isDraggingPigmentState.value) live.pigment else animPigment.value
      ColorHudValues(
        mode = if (padActive && pigmentActive) ColorHudMode.BOTH else if (pigmentActive) ColorHudMode.PIGMENT else ColorHudMode.PAD,
        hue = (peekCoordsState.value?.first ?: live.hue).roundToInt(),
        depth = ((peekCoordsState.value?.second ?: live.depth) * 100f).roundToInt(),
        pigment = (pigment.coerceIn(0f, 1f) * 100f).roundToInt(),
      )
    }
  }
  DisposableEffect(hud) {
    hud.values = hudValues
    onDispose { if (hud.values === hudValues) hud.values = null }
  }

  val reticleScale by animateFloatAsState(
    targetValue = when {
      isDraggingPadState.value -> 1.32f
      isPeekingPadState.value -> 1.18f
      else -> 1f
    },
    animationSpec = CardNestMotion.visualEffectSpring(),
    label = "padReticleScale",
  )

  val padShader = remember { RuntimeShader(MOOD_PAD_AGSL) }
  val padBrush = remember(padShader) { ShaderBrush(padShader) }
  val padShape = RoundedCornerShape(22.dp)
  val padInsetPx = with(density) { 18.dp.toPx() }

  fun padInsets(width: Float, height: Float): Pair<Float, Float> =
    padInsetPx.coerceAtMost(width * 0.4f) to padInsetPx.coerceAtMost(height * 0.4f)

  fun mapCoordsToPad(hue: Float, depth: Float, width: Float, height: Float): Offset {
    val (insetX, insetY) = padInsets(width, height)
    val usableW = (width - 2f * insetX).coerceAtLeast(1f)
    val usableH = (height - 2f * insetY).coerceAtLeast(1f)
    val x = insetX + (hue / 360f).coerceIn(0f, 1f) * usableW
    val y = insetY + (1f - depth.coerceIn(0f, 1f)) * usableH
    return Offset(x, y)
  }

  fun clampPadPos(pos: Offset, width: Float, height: Float): Offset {
    val (insetX, insetY) = padInsets(width, height)
    val maxX = (width - insetX).coerceAtLeast(insetX)
    val maxY = (height - insetY).coerceAtLeast(insetY)
    return Offset(pos.x.coerceIn(insetX, maxX), pos.y.coerceIn(insetY, maxY))
  }

  fun mapPadTouch(pos: Offset, width: Int, height: Int, base: CardColorRecipe): CardColorRecipe {
    val w = width.coerceAtLeast(1).toFloat()
    val h = height.coerceAtLeast(1).toFloat()
    val (insetX, insetY) = padInsets(w, h)
    val usableW = (w - 2f * insetX).coerceAtLeast(1f)
    val usableH = (h - 2f * insetY).coerceAtLeast(1f)
    val hue = (((pos.x - insetX) / usableW) * 360f).coerceIn(0f, 359.9f)
    val depth = (1f - ((pos.y - insetY) / usableH)).coerceIn(0f, 1f)
    return base.withCoordinates(hue = hue, depth = depth)
  }

  val tickSpacingPx = with(density) { 12.dp.toPx() }
  val edgeRearmPx = with(density) { 10.dp.toPx() }
  val grabRadiusPx = with(density) { 28.dp.toPx() }
  val touchSlopPx = viewConfig.touchSlop

  fun commitPadStep(updated: CardColorRecipe) {
    haptics.segmentTick()
    val pigmentStillHeld = isDraggingPigmentState.value
    committedRecipeState.value = updated
    liveRecipeState.value = if (pigmentStillHeld) {
      updated.withCoordinates(pigment = liveRecipeState.value.coordinates.pigment)
    } else {
      updated
    }

    currentOnCommit(updated, false)
    if (pigmentStillHeld) {
      currentOnLive(liveRecipeState.value)
    }
  }

  val padSemanticsModifier = Modifier.semantics {
    val coords = liveRecipeState.value.coordinates
    contentDescription = "Color pad, hue ${coords.hue.roundToInt()} degrees, depth ${(coords.depth * 100f).roundToInt()} percent"
    customActions = listOf(
      CustomAccessibilityAction("Shift hue forward") {
        val base = committedRecipeState.value
        commitPadStep(base.withCoordinates(hue = base.coordinates.hue + 18f))
        true
      },
      CustomAccessibilityAction("Shift hue backward") {
        val base = committedRecipeState.value
        commitPadStep(base.withCoordinates(hue = base.coordinates.hue - 18f))
        true
      },
      CustomAccessibilityAction("Lighten card") {
        val base = committedRecipeState.value
        commitPadStep(base.withCoordinates(depth = base.coordinates.depth + 0.10f))
        true
      },
      CustomAccessibilityAction("Darken card") {
        val base = committedRecipeState.value
        commitPadStep(base.withCoordinates(depth = base.coordinates.depth - 0.10f))
        true
      },
    )
  }

  Column(modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
    val effectivePadPigment = remember {
      derivedStateOf {
        val raw = if (isDraggingPigmentState.value || isDraggingPadState.value) {
          liveRecipeState.value.coordinates.pigment
        } else {
          animPigment.value
        }
        raw.coerceAtLeast(0.10f)
      }
    }
    val padModifier = Modifier
      .fillMaxWidth()
      .weight(1f)
      .clip(padShape)
      .drawWithContent {
        drawContent()
        drawOutline(padShape.createOutline(size, layoutDirection, this), onStage().copy(alpha = 0.20f), style = Stroke(2f * ceil(1.25.dp.toPx())))
      }
      .then(padSemanticsModifier)
      .pointerInput(Unit) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val width = size.width.coerceAtLeast(1)
          val height = size.height.coerceAtLeast(1)
          unfinishedDrag[0]?.invoke()
          val useLiveVisual = isDraggingPadState.value || isDraggingPigmentState.value
          val visualHue = if (useLiveVisual) liveRecipeState.value.coordinates.hue else animHue.value
          val visualDepth = if (useLiveVisual) liveRecipeState.value.coordinates.depth else animDepth.value
          val reticleCenter = mapCoordsToPad(visualHue, visualDepth, width.toFloat(), height.toFloat())
          val grabbedReticle = hypot(down.position.x - reticleCenter.x, down.position.y - reticleCenter.y) <= grabRadiusPx
          val grabOffset = if (grabbedReticle) Offset(reticleCenter.x - down.position.x, reticleCenter.y - down.position.y) else Offset.Zero
          val myPeekGen = ++padPeekGen.intValue

          if (grabbedReticle) {
            peekCoordsState.value = visualHue to visualDepth
            isPeekingPadState.value = true
            haptics.sliderGrab()
            scope.launch {
              animHue.stop()
              animDepth.stop()
              animSeparation.stop()
            }
          }

          var isDragging = false
          var myDragGen = 0
          var completedCleanly = false
          var lastTickPos = Offset.Zero
          var lastTickTimeMs = SystemClock.uptimeMillis()
          var topEdgeArmed = true
          var bottomEdgeArmed = true
          var topEdgeY = Float.NaN
          var bottomEdgeY = Float.NaN

          // A drag that starts away from the marker lets it, and the color, glide to the finger instead of jumping there.
          var pointer = down.position
          var lag = Offset.Zero
          var lagShare = 0f
          var catchUp: Job? = null

          fun padTarget() = clampPadPos(pointer + grabOffset + lag * lagShare, width.toFloat(), height.toFloat())
          fun movePad(target: Offset): CardColorRecipe {
            val updated = mapPadTouch(target, width, height, liveRecipeState.value)
            liveRecipeState.value = updated
            currentOnLive(updated)
            return updated
          }

          try {
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break

              if (!change.pressed) {
                if (!change.isConsumed) completedCleanly = true
                break
              }

              if (change.isConsumed) break

              if (!isDragging) {
                val moved = hypot(change.position.x - down.position.x, change.position.y - down.position.y)
                if (moved < touchSlopPx) continue

                isDragging = true
                myDragGen = ++padDragGen.intValue
                isPeekingPadState.value = false
                peekCoordsState.value = null
                isDraggingPadState.value = true

                scope.launch {
                  animHue.stop()
                  animDepth.stop()
                  animSeparation.stop()
                }

                pointer = change.position
                if (!grabbedReticle) {
                  haptics.sliderGrab()
                  lag = reticleCenter - pointer
                  lagShare = 1f
                  catchUp = scope.launch {
                    animate(1f, 0f, animationSpec = tween(150)) { share, _ ->
                      lagShare = share
                      movePad(padTarget())
                    }
                  }
                }

                val startDepth = liveRecipeState.value.coordinates.depth
                topEdgeArmed = startDepth < 0.98f
                bottomEdgeArmed = startDepth > 0.02f
                topEdgeY = if (topEdgeArmed) Float.NaN else down.position.y
                bottomEdgeY = if (bottomEdgeArmed) Float.NaN else down.position.y

                val startTarget = padTarget()
                val updated = movePad(startTarget)
                lastTickPos = startTarget
                lastTickTimeMs = SystemClock.uptimeMillis()

                val updatedDepth = updated.coordinates.depth
                if (updatedDepth >= 0.995f && topEdgeArmed) {
                  haptics.bookend(upper = true)
                  topEdgeArmed = false
                  topEdgeY = startTarget.y
                } else if (updatedDepth <= 0.005f && bottomEdgeArmed) {
                  haptics.bookend(upper = false)
                  bottomEdgeArmed = false
                  bottomEdgeY = startTarget.y
                }

                change.consume()
                continue
              }

              change.consume()
              pointer = change.position
              val clampedPos = padTarget()
              val updated = movePad(clampedPos)

              val depth = updated.coordinates.depth
              if (depth >= 0.995f && topEdgeArmed) {
                haptics.bookend(upper = true)
                topEdgeArmed = false
                topEdgeY = clampedPos.y
                lastTickPos = clampedPos
                lastTickTimeMs = SystemClock.uptimeMillis()
              } else if (!topEdgeArmed && (topEdgeY.isNaN() || abs(clampedPos.y - topEdgeY) >= edgeRearmPx) && depth < 0.95f) {
                topEdgeArmed = true
              }

              if (depth <= 0.005f && bottomEdgeArmed) {
                haptics.bookend(upper = false)
                bottomEdgeArmed = false
                bottomEdgeY = clampedPos.y
                lastTickPos = clampedPos
                lastTickTimeMs = SystemClock.uptimeMillis()
              } else if (!bottomEdgeArmed && (bottomEdgeY.isNaN() || abs(clampedPos.y - bottomEdgeY) >= edgeRearmPx) && depth > 0.05f) {
                bottomEdgeArmed = true
              }

              val distPx = hypot(clampedPos.x - lastTickPos.x, clampedPos.y - lastTickPos.y)
              if (distPx >= tickSpacingPx) {
                val nowMs = SystemClock.uptimeMillis()
                val dtSec = ((nowMs - lastTickTimeMs).coerceAtLeast(8L)) / 1000f
                val speedDpPerSec = (distPx / density.density) / dtSec
                val velocityFactor = (speedDpPerSec / 900f).coerceIn(0f, 1f)
                haptics.padDragTick(depth = depth, velocityFactor = velocityFactor)
                lastTickPos = clampedPos
                lastTickTimeMs = nowMs
              }
            }
          } finally {
            isPeekingPadState.value = false
            peekCoordsState.value = null
            if (!completedCleanly) catchUp?.cancel()

            if (isDragging) {
              if (!completedCleanly) {
                val baseCommitted = committedRecipeState.value
                val revertCoords = baseCommitted.coordinates
                val restored = if (isDraggingPigmentState.value) {
                  liveRecipeState.value.withCoordinates(hue = revertCoords.hue, depth = revertCoords.depth)
                } else {
                  baseCommitted
                }

                liveRecipeState.value = restored
                scope.launch {
                  val j1 = launch { animHue.snapTo(revertCoords.hue) }
                  val j2 = launch { animDepth.snapTo(revertCoords.depth) }
                  val j3 = launch { animSeparation.snapTo(revertCoords.separation) }
                  j1.join()
                  j2.join()
                  j3.join()
                  if (padDragGen.intValue == myDragGen) {
                    isDraggingPadState.value = false
                  }
                }

                if (isDraggingPigmentState.value) {
                  currentOnLive(restored)
                } else {
                  currentOnCancel()
                }
              } else {
                val glide = catchUp?.takeIf { it.isActive }
                fun finishDrag() {
                  val padCoords = liveRecipeState.value.coordinates
                  val committed = committedRecipeState.value.withCoordinates(hue = padCoords.hue, depth = padCoords.depth)
                  val pigmentStillHeld = isDraggingPigmentState.value
                  committedRecipeState.value = committed

                  scope.launch {
                    val j1 = launch { animHue.snapTo(padCoords.hue) }
                    val j2 = launch { animDepth.snapTo(padCoords.depth) }
                    val j3 = launch { animSeparation.snapTo(committed.coordinates.separation) }
                    j1.join()
                    j2.join()
                    j3.join()
                    if (padDragGen.intValue == myDragGen) {
                      isDraggingPadState.value = false
                    }
                  }

                  currentOnCommit(committed, true)
                  if (pigmentStillHeld) {
                    currentOnLive(liveRecipeState.value)
                  }
                }

                if (glide == null) {
                  finishDrag()
                } else {
                  fun finishOnce() {
                    unfinishedDrag[0] = null
                    glide.cancel()
                    lagShare = 0f
                    movePad(padTarget())
                    finishDrag()
                  }
                  val finish = ::finishOnce
                  unfinishedDrag[0] = finish
                  scope.launch {
                    glide.join()
                    if (unfinishedDrag[0] === finish) finish()
                  }
                }
              }
            } else if (grabbedReticle) {
              val targetCoords = committedRecipeState.value.coordinates
              scope.launch {
                if (padPeekGen.intValue == myPeekGen && !isDraggingPadState.value) {
                  launch { animHue.animateTo(targetCoords.hue, glideSpring) }
                  launch { animDepth.animateTo(targetCoords.depth, glideSpring) }
                  launch { animSeparation.animateTo(targetCoords.separation, glideSpring) }
                }
              }
            } else if (completedCleanly) {
              haptics.segmentTick()
              val committed = mapPadTouch(down.position, width, height, committedRecipeState.value)
              val pigmentStillHeld = isDraggingPigmentState.value
              committedRecipeState.value = committed
              liveRecipeState.value = if (pigmentStillHeld) {
                committed.withCoordinates(pigment = liveRecipeState.value.coordinates.pigment)
              } else {
                committed
              }

              currentOnCommit(committed, false)
              if (pigmentStillHeld) {
                currentOnLive(liveRecipeState.value)
              }
            }
          }
        }
      }

    Box(padModifier.onGloballyPositioned { hud.anchor = Rect(it.positionInRoot(), it.size.toSize()) }) {
      // Isolated cached GPU layer for the 8-step OKLCH gamut-search shader: hue/depth reticle drags do not re-run it when pigment is constant.
      Spacer(
        Modifier
          .fillMaxSize()
          .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
          .drawBehind {
            if (size.width <= 0f || size.height <= 0f) return@drawBehind
            padShader.setFloatUniform("uSize", size.width, size.height)
            padShader.setFloatUniform("uPigment", effectivePadPigment.value)
            drawRect(padBrush)
          },
      )
      Canvas(Modifier.fillMaxSize()) {
        val baseRecipe = liveRecipeState.value
        val visualRecipe = if (isDraggingPadState.value || isDraggingPigmentState.value) {
          baseRecipe
        } else {
          baseRecipe.withCoordinates(
            hue = animHue.value,
            depth = animDepth.value,
            pigment = animPigment.value,
            separation = animSeparation.value,
          )
        }

        val visualCoords = visualRecipe.coordinates
        val target = mapCoordsToPad(visualCoords.hue, visualCoords.depth, size.width, size.height)
        val x = target.x
        val y = target.y

        // Continuous floating-point OKLCH stops eliminate 8-bit RGB round-trip shiver on dark colors.
        val oklchStops = visualRecipe.evaluateOklchStops()
        val bodyStop = oklchStops[visualRecipe.bodyIndex.coerceIn(0, oklchStops.lastIndex)]
        val bodyColor = Color(CardColorRecipe.oklchToPackedArgb(bodyStop.l, bodyStop.c, bodyStop.h))
        val reticleR = 10.dp.toPx() * reticleScale
        val minDotClearance = reticleR + 3.dp.toPx() + 5.4.dp.toPx() + 2.dp.toPx()

        oklchStops.forEach { stop ->
          val stopDepth = ((stop.l - 0.18f) / 0.72f).coerceIn(0f, 1f)
          val stopCenter = mapCoordsToPad(stop.h, stopDepth, size.width, size.height)
          val stopX = stopCenter.x
          val stopY = stopCenter.y

          if (hypot(stopX - x, stopY - y) > minDotClearance) {
            val stopColor = Color(CardColorRecipe.oklchToPackedArgb(stop.l, stop.c, stop.h))
            drawCircle(
              color = Color.Black.copy(alpha = 0.34f),
              radius = 5.4.dp.toPx(),
              center = stopCenter,
            )

            drawCircle(
              color = stopColor,
              radius = 4.1.dp.toPx(),
              center = stopCenter,
            )

            drawCircle(
              color = Color.White.copy(alpha = 0.78f),
              radius = 4.4.dp.toPx(),
              center = stopCenter,
              style = Stroke(width = 1.25.dp.toPx()),
            )
          }
        }

        val lineAlpha = if (isDraggingPadState.value || isPeekingPadState.value) 0.42f else 0.22f
        drawLine(Color.White.copy(alpha = lineAlpha), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
        drawLine(Color.White.copy(alpha = lineAlpha), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())

        drawCircle(
          color = bodyColor,
          radius = reticleR - 1.5.dp.toPx(),
          center = target,
        )

        drawCircle(
          color = Color.Black.copy(alpha = 0.38f),
          radius = reticleR + 1.5.dp.toPx(),
          center = target,
          style = Stroke(width = 3.dp.toPx()),
        )

        drawCircle(
          color = Color.White,
          radius = reticleR,
          center = target,
          style = Stroke(width = 2.4.dp.toPx()),
        )
      }

    }

    // Keep track endpoint colors and pigment value in draw/effect reads so pad & slider drags never recompose MoodPadInstrument.
    val trackColorsState = remember {
      derivedStateOf {
        val pigmentEndpointKey = liveRecipeState.value.withCoordinates(pigment = 0f)
        val fullStops = pigmentEndpointKey.withCoordinates(pigment = 1f).evaluateOklchStops()
        val vividStop = fullStops.maxByOrNull { it.c } ?: fullStops[pigmentEndpointKey.bodyIndex.coerceIn(0, fullStops.lastIndex)]
        val targetL = vividStop.l.coerceIn(0.48f, 0.72f)
        val gamutMaxC = (CardColorRecipe.maxChromaInSrgb(targetL, vividStop.h) * 0.96f).coerceAtLeast(0.012f)
        val targetC = vividStop.c.coerceAtLeast(0.12f).coerceAtMost(gamutMaxC)
        val neutral = Color(CardColorRecipe.oklchToPackedArgb(targetL, 0.012f.coerceAtMost(gamutMaxC), vividStop.h))
        val mid = Color(CardColorRecipe.oklchToPackedArgb(targetL, targetC * 0.5f, vividStop.h))
        val vivid = Color(CardColorRecipe.oklchToPackedArgb(targetL, targetC, vividStop.h))
        Triple(neutral, mid, vivid)
      }
    }

    PigmentExpressiveSlider(
      pigmentValueProvider = { if (isDraggingPigmentState.value) liveRecipeState.value.coordinates.pigment else animPigment.value },
      trackColorsProvider = { trackColorsState.value },
      tonalContainer = tonalContainer,
      onTonalContainer = onTonalContainer,
      activeContainer = activeContainer,
      haptics = haptics,
      onInteractStateChange = { interacting -> isInteractingPigmentState.value = interacting },
      onDragStateChange = { dragging, hasDragged ->
        val myGen = ++pigmentGestureGen.intValue
        if (dragging) {
          scope.launch { animPigment.stop() }
          isDraggingPigmentState.value = true
        } else if (!hasDragged) {
          // A tap leaves the thumb where it was and lets the new color carry it over.
          isDraggingPigmentState.value = false
        } else {
          val targetPigment = liveRecipeState.value.coordinates.pigment
          scope.launch {
            animPigment.snapTo(targetPigment)
            if (pigmentGestureGen.intValue == myGen) {
              isDraggingPigmentState.value = false
            }
          }
        }
      },
      onLivePigment = { p ->
        val updated = liveRecipeState.value.withCoordinates(pigment = p)
        liveRecipeState.value = updated
        currentOnLive(updated)
      },
      onCommitPigment = { p, fromDrag ->
        val committed = committedRecipeState.value.withCoordinates(pigment = p)
        val padStillHeld = isDraggingPadState.value
        committedRecipeState.value = committed
        liveRecipeState.value = if (padStillHeld) {
          liveRecipeState.value.withCoordinates(pigment = p)
        } else {
          committed
        }

        currentOnCommit(committed, fromDrag)
        // The touch stopped the thumb. A second tap on the same spot changes no color, so nothing else would send it on.
        if (!fromDrag) scope.launch { animPigment.animateTo(p, glideSpring) }
        if (padStillHeld) {
          currentOnLive(liveRecipeState.value)
        }
      },
      onCancelPigment = {
        val baseCommitted = committedRecipeState.value
        val revertPigment = baseCommitted.coordinates.pigment
        val restored = if (isDraggingPadState.value) {
          liveRecipeState.value.withCoordinates(pigment = revertPigment)
        } else {
          baseCommitted
        }

        liveRecipeState.value = restored
        if (isDraggingPadState.value) {
          currentOnLive(restored)
        } else {
          currentOnCancel()
        }
      },
    )

    HarmonyButtonRow(
      separation = recipe.coordinates.separation,
      showReset = !recipe.isAtOrigin,
      buttonColors = buttonColors,
      onSelectHarmony = { preset ->
        haptics.segmentTick()
        val base = committedRecipeState.value
        val updated = if (preset == HarmonyPreset.MONO) base.alignHues() else base.withCoordinates(separation = preset.separation, clearResiduals = true)
        committedRecipeState.value = updated
        liveRecipeState.value = updated
        currentOnCommit(updated, false)
      },
      onReset = {
        haptics.confirm()
        val reset = committedRecipeState.value.resetToOrigin()
        committedRecipeState.value = reset
        liveRecipeState.value = reset
        currentOnCommit(reset, false)
      },
    )
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HarmonyButtonRow(separation: Float, showReset: Boolean, buttonColors: Modifier, onSelectHarmony: (HarmonyPreset) -> Unit, onReset: () -> Unit) {
  val harmonies = HarmonyPreset.entries
  val selectedHarmonyIndex = remember(separation) {
    when {
      abs(separation) < 0.16f -> 0
      separation > 0f -> 1
      else -> 2
    }
  }

  val interactions = remember { List(harmonies.size) { MutableInteractionSource() } }
  val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
  val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
  val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
  val iconShapes = IconButtonDefaults.shapes()
  val iconColors = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
  )

  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
    checkedContainerColor = ControlInk.ACTIVE,
    checkedContentColor = ControlInk.ON_ACTIVE,
  )

  Row(buttonColors.fillMaxWidth().height(40.dp), Arrangement.Start, Alignment.CenterVertically) {
    ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
      harmonies.forEachIndexed { index, preset ->
        val shapes = when (index) {
          0 -> leadingShapes
          harmonies.lastIndex -> trailingShapes
          else -> middleShapes
        }

        val checked = selectedHarmonyIndex == index
        customItem(
          buttonGroupContent = {
            ToggleButton(checked, { if (it) onSelectHarmony(preset) }, Modifier.weight(1f).height(40.dp).animateWidth(interactions[index]), shapes = shapes, colors = toggleColors, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), interactionSource = interactions[index]) {
              Row(Modifier, Arrangement.Center, Alignment.CenterVertically) {
                HarmonyGlyphIcon(preset = preset)

                Spacer(Modifier.width(6.dp))

                Text(
                  text = preset.label,
                  fontFamily = CardFonts.appUi,
                  fontWeight = if (checked) CardFonts.UI_ACTIVE_WEIGHT else FontWeight.Medium,
                  fontSize = 13.sp,
                  letterSpacing = 0.015.em,
                  softWrap = false,
                  maxLines = 1,
                )
              }
            }
          },
          menuContent = { state ->
            DropdownMenuItem(
              text = { Text(preset.label) },
              onClick = {
                onSelectHarmony(preset)
                state.dismiss()
              },
            )
          },
        )
      }
    }

    AnimatedVisibility(
      visible = showReset,
      enter = expandHorizontally(CardNestMotion.layoutSpring(), expandFrom = Alignment.End, clip = false) + fadeIn(tween(120, delayMillis = 100)),
      exit = shrinkHorizontally(CardNestMotion.layoutSpring(), shrinkTowards = Alignment.End, clip = false) + fadeOut(tween(90)),
    ) {
      FilledTonalIconButton(onReset, iconShapes, Modifier.padding(start = 8.dp).size(40.dp), colors = iconColors) {
        Icon(
          painter = rememberIcon(R.drawable.ic_reset),
          contentDescription = "Restore preset colors",
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun HarmonyGlyphIcon(preset: HarmonyPreset) {
  val ink = LocalContentColor.current

  Canvas(Modifier.size(width = 16.dp, height = 14.dp)) {
    val cy = size.height * 0.5f
    val cx = size.width * 0.5f

    when (preset) {
      HarmonyPreset.MONO -> {
        drawCircle(
          color = ink,
          radius = 3.8.dp.toPx(),
          center = Offset(cx, cy),
        )
      }

      HarmonyPreset.FLOW -> {
        val r = 3.2.dp.toPx()
        val shift = 3.0.dp.toPx()
        drawCircle(
          color = ink.copy(alpha = 0.50f),
          radius = r,
          center = Offset(cx - shift, cy),
        )

        drawCircle(
          color = ink,
          radius = r,
          center = Offset(cx + shift, cy),
        )
      }

      HarmonyPreset.SPLIT -> {
        val r = 2.8.dp.toPx()
        val shift = 4.8.dp.toPx()
        drawLine(
          color = ink.copy(alpha = 0.52f),
          start = Offset(cx - shift + r, cy),
          end = Offset(cx + shift - r, cy),
          strokeWidth = 1.25.dp.toPx(),
          cap = StrokeCap.Round,
        )

        drawCircle(
          color = ink,
          radius = r,
          center = Offset(cx - shift, cy),
          style = Stroke(width = 1.4.dp.toPx()),
        )

        drawCircle(
          color = ink,
          radius = r,
          center = Offset(cx + shift, cy),
        )
      }
    }
  }
}

// What the value bubble shows, already rounded, so it only updates when a digit does.
internal data class ColorHudValues(val mode: ColorHudMode, val hue: Int, val depth: Int, val pigment: Int)

// Links the color instrument to its value bubble. The bubble floats over the card, outside the dock that holds the instrument.
// A popup would do that too, but opening its window froze the first frames of every drag.
@Stable
internal class ColorHudState {
  // Null while no finger is on an instrument.
  var values: State<ColorHudValues?>? by mutableStateOf(null)
  var anchor by mutableStateOf(Rect.Zero)
}

@Composable
internal fun ColorValueHud(state: ColorHudState, isPanelOpen: () -> Boolean, overlayOriginInRoot: () -> Offset, containerColor: () -> Color, contentColor: () -> Color, modifier: Modifier = Modifier) {
  val source = state.values ?: return
  val isActive by remember(source) { derivedStateOf { source.value != null && isPanelOpen() } }

  // Built once the panel has settled, so that neither opening it nor the first touch pays for it.
  var isReady by remember(source) { mutableStateOf(false) }
  LaunchedEffect(source) {
    delay(400)
    isReady = true
  }
  // Keeps the last values while fading out.
  val shown = remember(source) { mutableStateOf(ColorHudValues(ColorHudMode.PAD, 0, 0, 0)) }
  source.value?.let { shown.value = it }

  val alpha = animateFloatAsState(if (isActive) 1f else 0f, CardNestMotion.fastEffects(), label = "hudAlpha")
  // Not placed once it has faded: invisible or not, it would take the touches meant for the card under it.
  val isPlaced by remember(source) { derivedStateOf { isActive || alpha.value > 0f } }
  if (!isReady && !isPlaced) return

  val scale = remember { Animatable(0.88f) }
  val scaleSpec = CardNestMotion.fastSpatial<Float>()
  LaunchedEffect(isActive) {
    if (isActive && alpha.value < 0.01f) scale.snapTo(0.88f)
    scale.animateTo(if (isActive) 1f else 0.92f, scaleSpec)
  }

  Box(
    modifier
      .layout { measurable, constraints ->
        val bubble = measurable.measure(Constraints())
        layout(constraints.maxWidth, constraints.maxHeight) {
          if (!isPlaced) return@layout
          val margin = 12.dp.roundToPx()
          val anchor = state.anchor.translate(-overlayOriginInRoot())
          val x = (anchor.center.x - bubble.width / 2f).roundToInt().coerceIn(margin, (constraints.maxWidth - bubble.width - margin).coerceAtLeast(margin))
          val y = (anchor.top - bubble.height - 82.dp.toPx()).roundToInt().coerceAtLeast(margin)
          bubble.place(x, y)
        }
      }
      .graphicsLayer {
        this.alpha = alpha.value
        scaleX = scale.value
        scaleY = scale.value
        clip = false
      }
      .clearAndSetSemantics {},
  ) {
    ColorHudBubble(shown.value, containerColor, contentColor)
  }
}

@Composable
private fun ColorHudBubble(values: ColorHudValues, containerColor: () -> Color, contentColor: () -> Color) {
  val displayMode = values.mode
  val tabularStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

  // Colored while drawing: a color drag moves the room, and with it these colors, on every frame.
  Box(Modifier.shadow(4.dp, CircleShape).drawBehind { drawRect(containerColor()) }) {
    Row(Modifier.graphicsLayer { colorFilter = ColorFilter.tint(contentColor()) }.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
      if (displayMode == ColorHudMode.PAD || displayMode == ColorHudMode.BOTH) {
        Text(
          text = "Hue",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.Medium,
          fontSize = 12.sp,
          letterSpacing = 0.01.em,
          color = Color.White.copy(alpha = 0.86f),
        )

        Text(
          text = "${values.hue}°",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.5.sp,
          letterSpacing = 0.01.em,
          color = Color.White,
          style = tabularStyle,
        )

        Text(
          text = "·",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.sp,
          color = Color.White.copy(alpha = 0.62f),
        )

        Text(
          text = "Depth",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.Medium,
          fontSize = 12.sp,
          letterSpacing = 0.01.em,
          color = Color.White.copy(alpha = 0.86f),
        )

        Text(
          text = "${values.depth}%",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.5.sp,
          letterSpacing = 0.01.em,
          color = Color.White,
          style = tabularStyle,
        )
      }

      if (displayMode == ColorHudMode.BOTH) {
        Text(
          text = "·",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.sp,
          color = Color.White.copy(alpha = 0.62f),
        )
      }

      if (displayMode == ColorHudMode.PIGMENT || displayMode == ColorHudMode.BOTH) {
        Text(
          text = "Pigment",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.Medium,
          fontSize = 12.sp,
          letterSpacing = 0.01.em,
          color = Color.White.copy(alpha = 0.86f),
        )

        Text(
          text = "${values.pigment}%",
          fontFamily = CardFonts.appUi,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.5.sp,
          letterSpacing = 0.01.em,
          color = Color.White,
          style = tabularStyle,
        )
      }
    }
  }
}

private class TrackBrushCache {
  private var neutral: Color = Color.Unspecified
  private var mid: Color = Color.Unspecified
  private var accent: Color = Color.Unspecified
  private var rtl: Boolean = false
  private var widthPx: Float = -1f
  private var brush: Brush? = null

  fun resolve(neutralColor: Color, midColor: Color, accentColor: Color, isRtl: Boolean, trackWidthPx: Float): Brush {
    val cached = brush
    if (cached != null && neutral == neutralColor && mid == midColor && accent == accentColor && rtl == isRtl && widthPx == trackWidthPx) {
      return cached
    }

    neutral = neutralColor
    mid = midColor
    accent = accentColor
    rtl = isRtl
    widthPx = trackWidthPx
    val created = Brush.horizontalGradient(
      colors = listOf(neutralColor, midColor, accentColor),
      startX = if (isRtl) trackWidthPx else 0f,
      endX = if (isRtl) 0f else trackWidthPx,
    )

    brush = created
    return created
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PigmentExpressiveSlider(pigmentValueProvider: () -> Float, trackColorsProvider: () -> Triple<Color, Color, Color>, tonalContainer: () -> Color, onTonalContainer: () -> Color, activeContainer: () -> Color, haptics: CardNestHaptics, onInteractStateChange: (Boolean) -> Unit, onDragStateChange: (dragging: Boolean, hasDragged: Boolean) -> Unit, onLivePigment: (Float) -> Unit, onCommitPigment: (Float, Boolean) -> Unit, onCancelPigment: () -> Unit) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val isDragged by interactionSource.collectIsDraggedAsState()

  val currentInteract by rememberUpdatedState(onInteractStateChange)
  val currentDragState by rememberUpdatedState(onDragStateChange)
  val currentLive by rememberUpdatedState(onLivePigment)
  val currentCommit by rememberUpdatedState(onCommitPigment)
  val currentCancel by rememberUpdatedState(onCancelPigment)

  val initialPigment = remember { pigmentValueProvider().coerceIn(0f, 1f) }
  val isActivelySliding = remember { mutableStateOf(false) }
  val didDragRef = remember { mutableStateOf(false) }
  val dragCancelledRef = remember { mutableStateOf(false) }
  val latestPigmentRef = remember { mutableFloatStateOf(initialPigment) }
  val lastTickPigmentRef = remember { mutableFloatStateOf(initialPigment) }
  val lastTickTimeMsRef = remember { mutableLongStateOf(0L) }
  val lowArmedRef = remember { mutableStateOf(initialPigment > 0.03f) }
  val highArmedRef = remember { mutableStateOf(initialPigment < 0.97f) }

  val isInteracting = isPressed || isDragged || isActivelySliding.value
  LaunchedEffect(isInteracting) {
    currentInteract(isInteracting)
  }

  DisposableEffect(Unit) {
    onDispose {
      currentInteract(false)
    }
  }

  LaunchedEffect(interactionSource) {
    withContext(Dispatchers.Main.immediate) {
      interactionSource.interactions.collect { interaction ->
        when (interaction) {
          is PressInteraction.Press -> {
            didDragRef.value = false
            dragCancelledRef.value = false
          }

          is DragInteraction.Start -> {
            didDragRef.value = true
            dragCancelledRef.value = false
          }

          is DragInteraction.Stop -> {
            dragCancelledRef.value = false
          }

          is DragInteraction.Cancel -> {
            didDragRef.value = false
            dragCancelledRef.value = true
            if (isActivelySliding.value) {
              isActivelySliding.value = false
              currentCancel()
              currentDragState(false, true)
            }
          }
        }
      }
    }
  }

  val sliderState = rememberSliderState(
    value = initialPigment,
    trackRange = 0f..1f,
  )

  LaunchedEffect(sliderState) {
    // Follows the end of a slide too, so a cancelled one goes back to where it was.
    snapshotFlow { if (isActivelySliding.value) null else pigmentValueProvider().coerceIn(0f, 1f) }.collect { clampedValue ->
      if (clampedValue != null) {
        if (sliderState.value != clampedValue) sliderState.value = clampedValue
        latestPigmentRef.floatValue = clampedValue
      }
    }
  }

  val thumbHalfDp by animateDpAsState(
    targetValue = if (isPressed || isDragged) 1.dp else 2.dp,
    animationSpec = CardNestMotion.visualEffectSpring(),
    label = "pigmentThumbHalfWidth",
  )

  // The track draws itself, and the thumb is tinted while drawing.
  val sliderColors = SliderDefaults.colors(thumbColor = Color.White)

  val trackPath = remember { Path() }
  val dropletPath = remember { Path() }
  val brushCache = remember { TrackBrushCache() }

  Slider(
    state = sliderState,
    onValueChange = { nextP ->
      val clamped = nextP.coerceIn(0f, 1f)
      val nowMs = SystemClock.uptimeMillis()
      sliderState.value = clamped

      if (!isActivelySliding.value) {
        val preGestureValue = latestPigmentRef.floatValue
        isActivelySliding.value = true
        currentDragState(true, false)
        lastTickPigmentRef.floatValue = clamped
        lastTickTimeMsRef.longValue = nowMs
        lowArmedRef.value = preGestureValue > 0.03f
        highArmedRef.value = preGestureValue < 0.97f
        // Pressed right at an end, the knock below says it all.
        val isKnocking = (clamped <= 0.005f && lowArmedRef.value) || (clamped >= 0.995f && highArmedRef.value)
        if (!isKnocking) haptics.sliderGrab()
      }

      latestPigmentRef.floatValue = clamped
      currentLive(clamped)

      if (clamped <= 0.005f && lowArmedRef.value) {
        haptics.bookend(upper = false)
        lowArmedRef.value = false
        lastTickPigmentRef.floatValue = clamped
        lastTickTimeMsRef.longValue = nowMs
      } else if (!lowArmedRef.value && clamped > 0.05f) {
        lowArmedRef.value = true
      }

      if (clamped >= 0.995f && highArmedRef.value) {
        haptics.bookend(upper = true)
        highArmedRef.value = false
        lastTickPigmentRef.floatValue = clamped
        lastTickTimeMsRef.longValue = nowMs
      } else if (!highArmedRef.value && clamped < 0.95f) {
        highArmedRef.value = true
      }

      val delta = abs(clamped - lastTickPigmentRef.floatValue)
      if (delta >= 0.028f) {
        val dtSec = ((nowMs - lastTickTimeMsRef.longValue).coerceAtLeast(8L)) / 1000f
        val velocityFactor = ((delta / dtSec) / 2.2f).coerceIn(0f, 1f)
        haptics.sliderTick(progress = clamped, velocityFactor = velocityFactor)
        lastTickPigmentRef.floatValue = clamped
        lastTickTimeMsRef.longValue = nowMs
      }
    },
    modifier = Modifier
      .fillMaxWidth()
      .height(42.dp)
      .semantics { contentDescription = "Pigment" },
    onValueChangeFinished = {
      val wasCancelled = dragCancelledRef.value
      val fromDrag = didDragRef.value
      didDragRef.value = false
      dragCancelledRef.value = false

      if (isActivelySliding.value) {
        isActivelySliding.value = false
        currentDragState(false, fromDrag || wasCancelled)
        // The slider has already moved its thumb to the tap. Put it back, or it shows there for a frame before it glides over.
        if (!fromDrag && !wasCancelled) sliderState.value = pigmentValueProvider().coerceIn(0f, 1f)

        if (wasCancelled) {
          currentCancel()
        } else {
          currentCommit(latestPigmentRef.floatValue, fromDrag)
        }
      }
    },
    colors = sliderColors,
    interactionSource = interactionSource,
    thumb = {
      SliderDefaults.Thumb(
        interactionSource = interactionSource,
        modifier = Modifier.graphicsLayer { colorFilter = ColorFilter.tint(activeContainer()) },
        colors = sliderColors,
        thumbSize = DpSize(4.dp, 38.dp),
      )
    },
    track = { state ->
      Canvas(Modifier.fillMaxWidth().height(26.dp)) {
        val fraction = state.coercedValueAsFraction.coerceIn(0f, 1f)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val thumbCenterX = if (isRtl) (1f - fraction) * size.width else fraction * size.width
        val thumbHalfPx = thumbHalfDp.toPx()
        val gapPx = 6.dp.toPx()
        val outerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
        val innerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val (neutralColor, midColor, accentColor) = trackColorsProvider()
        val activeBrush = brushCache.resolve(neutralColor, midColor, accentColor, isRtl, size.width)

        val leftSegRight = (thumbCenterX - thumbHalfPx - gapPx).coerceAtLeast(0f)
        val rightSegLeft = (thumbCenterX + thumbHalfPx + gapPx).coerceAtMost(size.width)

        if (leftSegRight > 1.dp.toPx()) {
          trackPath.reset()
          trackPath.addRoundRect(
            RoundRect(
              left = 0f,
              top = 0f,
              right = leftSegRight,
              bottom = size.height,
              topLeftCornerRadius = outerRadius,
              bottomLeftCornerRadius = outerRadius,
              topRightCornerRadius = innerRadius,
              bottomRightCornerRadius = innerRadius,
            ),
          )

          if (isRtl) {
            drawPath(path = trackPath, color = tonalContainer())

            val stopX = size.height * 0.5f
            if (leftSegRight - stopX > 6.dp.toPx()) {
              drawCircle(
                color = onTonalContainer().copy(alpha = 0.42f),
                radius = 2.dp.toPx(),
                center = Offset(stopX, size.height * 0.5f),
              )
            }
          } else {
            drawPath(path = trackPath, brush = activeBrush)
          }
        }

        if (size.width - rightSegLeft > 1.dp.toPx()) {
          trackPath.reset()
          trackPath.addRoundRect(
            RoundRect(
              left = rightSegLeft,
              top = 0f,
              right = size.width,
              bottom = size.height,
              topLeftCornerRadius = innerRadius,
              bottomLeftCornerRadius = innerRadius,
              topRightCornerRadius = outerRadius,
              bottomRightCornerRadius = outerRadius,
            ),
          )

          if (isRtl) {
            drawPath(path = trackPath, brush = activeBrush)
          } else {
            drawPath(path = trackPath, color = tonalContainer())

            val stopX = size.width - size.height * 0.5f
            if (stopX - rightSegLeft > 6.dp.toPx()) {
              drawCircle(
                color = onTonalContainer().copy(alpha = 0.42f),
                radius = 2.dp.toPx(),
                center = Offset(stopX, size.height * 0.5f),
              )
            }
          }
        }

        // The droplet sits on one side of the thumb only: it fades out on one before it fades in on the other.
        val activeLen = if (isRtl) size.width - rightSegLeft else leftSegRight
        val inactiveLen = if (isRtl) leftSegRight else size.width - rightSegLeft
        val minCapForIconPx = 26.dp.toPx()
        val iconInsetPx = 14.dp.toPx()
        val cy = size.height * 0.5f

        val iconAlpha = (abs(activeLen - minCapForIconPx) / 4.dp.toPx()).coerceAtMost(1f)

        if (activeLen >= minCapForIconPx) {
          val iconX = if (isRtl) size.width - iconInsetPx else iconInsetPx
          val ink = if (neutralColor.luminance() > 0.20f) {
            Color(0xFF14171D).copy(alpha = 0.84f * iconAlpha)
          } else {
            Color(0xFFF8FAFC).copy(alpha = 0.90f * iconAlpha)
          }

          drawPigmentDropletIcon(dropletPath, Offset(iconX, cy), ink, isRtl)
        } else if (inactiveLen >= minCapForIconPx) {
          val iconX = if (isRtl) leftSegRight - iconInsetPx else rightSegLeft + iconInsetPx
          drawPigmentDropletIcon(dropletPath, Offset(iconX, cy), onTonalContainer().copy(alpha = 0.78f * iconAlpha), isRtl)
        }
      }
    },
  )
}

private fun DrawScope.drawPigmentDropletIcon(path: Path, center: Offset, ink: Color, isRtl: Boolean) {
  val r = 4.2.dp.toPx()
  val bowlCy = center.y + 1.5.dp.toPx()
  val tipY = center.y - 5.8.dp.toPx()
  val dist = (bowlCy - tipY).coerceAtLeast(r + 0.5f)
  val angleDeg = Math.toDegrees(asin((r / dist).coerceIn(0f, 0.95f).toDouble())).toFloat()

  path.reset()
  path.moveTo(center.x, tipY)
  path.arcTo(
    rect = Rect(center.x - r, bowlCy - r, center.x + r, bowlCy + r),
    startAngleDegrees = -angleDeg,
    sweepAngleDegrees = 180f + 2f * angleDeg,
    forceMoveTo = false,
  )
  path.close()

  clipRect(
    left = if (isRtl) center.x - r - 2f else center.x,
    top = tipY - 2f,
    right = if (isRtl) center.x else center.x + r + 2f,
    bottom = bowlCy + r + 2f,
  ) {
    drawPath(path = path, color = ink)
  }

  drawPath(
    path = path,
    color = ink,
    style = Stroke(
      width = 1.35.dp.toPx(),
      cap = StrokeCap.Round,
      join = StrokeJoin.Round,
    ),
  )
}
