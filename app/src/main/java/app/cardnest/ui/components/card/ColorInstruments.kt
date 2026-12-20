package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import app.cardnest.R
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.theme.CardFonts
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.intellij.lang.annotations.Language

private enum class HarmonyPreset(val label: String, val separation: Float) {
  MONO("Mono", 0f),
  FLOW("Flow", 0.45f),
  SPLIT("Split", -0.85f),
}

private enum class AxisLock {
  NONE,
  HORIZONTAL,
  VERTICAL,
  FREE,
}

private enum class ColorHudMode {
  PAD,
  PIGMENT,
  BOTH,
}

private class RollerStripCache {
  var recipe: CardColorRecipe? = null
  var samples: List<Pair<Color, Color>> = emptyList()

  fun resolve(current: CardColorRecipe): List<Pair<Color, Color>> {
    if (recipe === current && samples.size == 5) return samples

    recipe = current
    samples = SAMPLE_OFFSETS_DP.map { dpOffset ->
      val sampleRecipe = current.withCoordinates(hue = current.coordinates.hue + dpOffset * 1.5f)
      val cols = sampleRecipe.evaluateComposeColors()
      val body = cols[sampleRecipe.bodyIndex.coerceIn(0, cols.lastIndex)]
      val glintColor = cols[sampleRecipe.glowIndex.coerceIn(0, cols.lastIndex)]
      body to glintColor
    }

    return samples
  }

  companion object {
    private val SAMPLE_OFFSETS_DP = floatArrayOf(64f, 32f, 0f, -32f, -64f)
  }
}

@Language("AGSL")
private const val LATHE_STRIP_AGSL = """
uniform float2 uSize;
uniform float uGrooveShift;
uniform float uPressed;
uniform float3 uB0;
uniform float3 uB1;
uniform float3 uB2;
uniform float3 uB3;
uniform float3 uB4;
uniform float3 uG0;
uniform float3 uG1;
uniform float3 uG2;
uniform float3 uG3;
uniform float3 uG4;

float3 srgbToLinear(float3 c) {
  return pow(max(c, float3(1e-6)), float3(2.2));
}

float3 linearToSrgb(float3 c) {
  return pow(max(c, float3(1e-6)), float3(1.0 / 2.2));
}

float3 linearToOklab(float3 c) {
  float l = 0.4122214708 * c.r + 0.5363325363 * c.g + 0.0514459929 * c.b;
  float m = 0.2119034982 * c.r + 0.6806995451 * c.g + 0.1073969566 * c.b;
  float s = 0.0883024619 * c.r + 0.2817188376 * c.g + 0.6299787005 * c.b;
  float l_ = pow(max(l, 1e-6), 0.33333333);
  float m_ = pow(max(m, 1e-6), 0.33333333);
  float s_ = pow(max(s, 1e-6), 0.33333333);
  return float3(
    0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_,
    1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_,
    0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_
  );
}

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

float3 sample5Oklab(float x, float3 c0, float3 c1, float3 c2, float3 c3, float3 c4) {
  float t = clamp(x, 0.0, 1.0) * 4.0;
  float3 o0 = linearToOklab(srgbToLinear(c0));
  float3 o1 = linearToOklab(srgbToLinear(c1));
  float3 o2 = linearToOklab(srgbToLinear(c2));
  float3 o3 = linearToOklab(srgbToLinear(c3));
  float3 o4 = linearToOklab(srgbToLinear(c4));
  if (t < 1.0) return mix(o0, o1, t);
  if (t < 2.0) return mix(o1, o2, t - 1.0);
  if (t < 3.0) return mix(o2, o3, t - 2.0);
  return mix(o3, o4, t - 3.0);
}

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;

  float3 bodyLab = sample5Oklab(uv.x, uB0, uB1, uB2, uB3, uB4);
  float3 glintLab = sample5Oklab(uv.x, uG0, uG1, uG2, uG3, uG4);

  float crownDelta = (uv.y - 0.32) * 2.35;
  float crown = exp(-(crownDelta * crownDelta));
  float3 lab = mix(bodyLab, glintLab, clamp(crown * 0.44, 0.0, 1.0));

  float3 rgb = linearToSrgb(oklabToLinear(lab));

  float highlightDelta = (uv.y - 0.22) * 4.5;
  float cylLight = 0.88 + 0.16 * sin(uv.y * 3.14159265) + exp(-(highlightDelta * highlightDelta)) * 0.07;
  float edgeVignette = 1.0 - pow(max(abs(uv.x - 0.5) * 2.0, 1e-6), 2.4) * 0.14;
  rgb *= cylLight * edgeVignette * (1.0 - uPressed * 0.04);

  float groove = sin((fragCoord.x - uGrooveShift) * 0.46);
  float grooveFade = sin(uv.y * 3.14159265);
  rgb += float3(groove * 0.015 * grooveFade);

  return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
}
"""

@Language("AGSL")
private const val MOOD_PAD_AGSL = """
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
fun MoodPadInstrument(recipe: CardColorRecipe, tonalContainer: Color, onTonalContainer: Color, activeContainer: Color, onActiveContainer: Color, onStage: Color, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit, modifier: Modifier = Modifier) {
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

  // Critically-damped glide for taps and harmony switches so reticle + ghost dots move in unison without bounce-back.
  val glideSpring = remember { spring<Float>(dampingRatio = 0.96f, stiffness = 540f) }
  val animHue = remember { Animatable(recipe.coordinates.hue) }
  val animDepth = remember { Animatable(recipe.coordinates.depth) }
  val animSeparation = remember { Animatable(recipe.coordinates.separation) }
  val animPigment = remember { Animatable(recipe.coordinates.pigment) }

  LaunchedEffect(recipe) {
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
      launch { animHue.animateTo(recipe.coordinates.hue, glideSpring) }
      launch { animDepth.animateTo(recipe.coordinates.depth, glideSpring) }
      launch { animSeparation.animateTo(recipe.coordinates.separation, glideSpring) }
    }

    if (!isDraggingPigmentState.value) {
      launch { animPigment.animateTo(recipe.coordinates.pigment, glideSpring) }
    }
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
    val padModifier = Modifier
      .fillMaxWidth()
      .weight(1f)
      .clip(padShape)
      .border(1.25.dp, onStage.copy(alpha = 0.20f), padShape)
      .drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val livePigment = if (isDraggingPigmentState.value || isDraggingPadState.value) {
          liveRecipeState.value.coordinates.pigment
        } else {
          animPigment.value
        }

        padShader.setFloatUniform("uSize", size.width, size.height)
        padShader.setFloatUniform("uPigment", livePigment.coerceAtLeast(0.10f))
        drawRect(padBrush)
      }
      .then(padSemanticsModifier)
      .pointerInput(Unit) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val width = size.width.coerceAtLeast(1)
          val height = size.height.coerceAtLeast(1)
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

                if (!grabbedReticle) {
                  haptics.sliderGrab()
                }

                val startDepth = liveRecipeState.value.coordinates.depth
                topEdgeArmed = startDepth < 0.98f
                bottomEdgeArmed = startDepth > 0.02f
                topEdgeY = if (topEdgeArmed) Float.NaN else down.position.y
                bottomEdgeY = if (bottomEdgeArmed) Float.NaN else down.position.y

                val startTarget = clampPadPos(change.position + grabOffset, width.toFloat(), height.toFloat())

                val updated = mapPadTouch(startTarget, width, height, liveRecipeState.value)
                liveRecipeState.value = updated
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

                currentOnLive(updated)
                change.consume()
                continue
              }

              change.consume()
              val clampedPos = clampPadPos(change.position + grabOffset, width.toFloat(), height.toFloat())

              val updated = mapPadTouch(clampedPos, width, height, liveRecipeState.value)
              liveRecipeState.value = updated
              currentOnLive(updated)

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

    Box(padModifier) {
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

      val padHudActive = isDraggingPadState.value || isPeekingPadState.value
      val pigmentHudActive = isDraggingPigmentState.value || isInteractingPigmentState.value
      val hudMode = when {
        padHudActive && pigmentHudActive -> ColorHudMode.BOTH
        pigmentHudActive -> ColorHudMode.PIGMENT
        else -> ColorHudMode.PAD
      }

      ColorValueHudPopup(
        visible = padHudActive || pigmentHudActive,
        mode = hudMode,
        hue = peekCoordsState.value?.first ?: liveRecipeState.value.coordinates.hue,
        depth = peekCoordsState.value?.second ?: liveRecipeState.value.coordinates.depth,
        pigment = if (isDraggingPigmentState.value) liveRecipeState.value.coordinates.pigment else animPigment.value,
        containerColor = activeContainer,
        contentColor = onActiveContainer,
      )
    }

    val pigmentEndpointKey = liveRecipeState.value.withCoordinates(pigment = 0f)
    val (neutralTrackColor, midTrackColor, accentTrackColor) = remember(pigmentEndpointKey) {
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

    PigmentExpressiveSlider(
      pigmentValue = if (isDraggingPigmentState.value) liveRecipeState.value.coordinates.pigment else animPigment.value,
      neutralColor = neutralTrackColor,
      midColor = midTrackColor,
      accentColor = accentTrackColor,
      tonalContainer = tonalContainer,
      onTonalContainer = onTonalContainer,
      activeContainer = activeContainer,
      haptics = haptics,
      onInteractStateChange = { interacting -> isInteractingPigmentState.value = interacting },
      onDragStateChange = { dragging ->
        val myGen = ++pigmentGestureGen.intValue
        if (dragging) {
          scope.launch { animPigment.stop() }
          isDraggingPigmentState.value = true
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
      tonalContainer = tonalContainer,
      onTonalContainer = onTonalContainer,
      activeContainer = activeContainer,
      onActiveContainer = onActiveContainer,
      onSelectHarmony = { preset ->
        haptics.toggleOn()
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
private fun HarmonyButtonRow(separation: Float, showReset: Boolean, tonalContainer: Color, onTonalContainer: Color, activeContainer: Color, onActiveContainer: Color, onSelectHarmony: (HarmonyPreset) -> Unit, onReset: () -> Unit) {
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
    containerColor = tonalContainer,
    contentColor = onTonalContainer,
  )

  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = tonalContainer,
    contentColor = onTonalContainer,
    checkedContainerColor = activeContainer,
    checkedContentColor = onActiveContainer,
  )

  Row(Modifier.fillMaxWidth().height(40.dp), Arrangement.Start, Alignment.CenterVertically) {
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

    AnimatedVisibility(showReset, enter = expandHorizontally(CardNestMotion.visualEffectSpring()) + fadeIn(), exit = shrinkHorizontally(CardNestMotion.visualEffectSpring()) + fadeOut()) {
      FilledTonalIconButton(onReset, iconShapes, Modifier.padding(start = 8.dp).size(40.dp), colors = iconColors) {
        Icon(
          painter = painterResource(R.drawable.ic_reset),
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

@Composable
private fun ColorValueHudPopup(visible: Boolean, mode: ColorHudMode, hue: Float, depth: Float, pigment: Float, containerColor: Color, contentColor: Color) {
  val density = LocalDensity.current
  val transitionState = remember { MutableTransitionState(false) }
  val renderedMode = remember { mutableStateOf(mode) }
  val renderedHue = remember { mutableFloatStateOf(hue) }
  val renderedDepth = remember { mutableFloatStateOf(depth) }
  val renderedPigment = remember { mutableFloatStateOf(pigment) }
  if (visible) {
    renderedMode.value = mode
    renderedHue.floatValue = hue
    renderedDepth.floatValue = depth
    renderedPigment.floatValue = pigment
  }

  transitionState.targetState = visible
  if (transitionState.isIdle && !transitionState.currentState && !transitionState.targetState) return

  val gapPx = with(density) { 82.dp.toPx().roundToInt() }
  val edgeMarginPx = with(density) { 12.dp.toPx().roundToInt() }
  val positionProvider = remember(gapPx, edgeMarginPx) {
    object : PopupPositionProvider {
      override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2)
          .coerceIn(edgeMarginPx, (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx))

        val y = (anchorBounds.top - popupContentSize.height - gapPx).coerceAtLeast(edgeMarginPx)
        return IntOffset(x, y)
      }
    }
  }

  val hudFadeSpec = CardNestMotion.fastEffects<Float>()
  val hudScaleSpec = CardNestMotion.fastSpatial<Float>()
  val enter = remember(hudFadeSpec, hudScaleSpec) { fadeIn(hudFadeSpec) + scaleIn(hudScaleSpec, initialScale = 0.88f) }
  val exit = remember(hudFadeSpec, hudScaleSpec) { fadeOut(hudFadeSpec) + scaleOut(hudScaleSpec, targetScale = 0.92f) }
  val tabularStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

  Popup(popupPositionProvider = positionProvider, properties = PopupProperties(focusable = false, clippingEnabled = false)) {
    AnimatedVisibility(visibleState = transitionState, enter = enter, exit = exit) {
      val displayMode = renderedMode.value
      val displayHue = renderedHue.floatValue
      val displayDepth = renderedDepth.floatValue
      val displayPigment = renderedPigment.floatValue

      Surface(color = containerColor, contentColor = contentColor, shape = CircleShape, shadowElevation = 4.dp) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
          if (displayMode == ColorHudMode.PAD || displayMode == ColorHudMode.BOTH) {
            Text(
              text = "Hue",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              letterSpacing = 0.01.em,
              color = contentColor.copy(alpha = 0.86f),
            )

            Text(
              text = "${displayHue.roundToInt()}°",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.5.sp,
              letterSpacing = 0.01.em,
              color = contentColor,
              style = tabularStyle,
            )

            Text(
              text = "·",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              color = contentColor.copy(alpha = 0.62f),
            )

            Text(
              text = "Depth",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              letterSpacing = 0.01.em,
              color = contentColor.copy(alpha = 0.86f),
            )

            Text(
              text = "${(displayDepth * 100f).roundToInt()}%",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.5.sp,
              letterSpacing = 0.01.em,
              color = contentColor,
              style = tabularStyle,
            )
          }

          if (displayMode == ColorHudMode.BOTH) {
            Text(
              text = "·",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              color = contentColor.copy(alpha = 0.62f),
            )
          }

          if (displayMode == ColorHudMode.PIGMENT || displayMode == ColorHudMode.BOTH) {
            Text(
              text = "Pigment",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.Medium,
              fontSize = 12.sp,
              letterSpacing = 0.01.em,
              color = contentColor.copy(alpha = 0.86f),
            )

            Text(
              text = "${(displayPigment.coerceIn(0f, 1f) * 100f).roundToInt()}%",
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.5.sp,
              letterSpacing = 0.01.em,
              color = contentColor,
              style = tabularStyle,
            )
          }
        }
      }
    }
  }
}

@Composable
fun QuickPresetTintRibbon(recipe: CardColorRecipe, borderColor: Color, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit, modifier: Modifier = Modifier) {
  val grooveState = remember { mutableFloatStateOf(0f) }
  val liveRecipeState = remember { mutableStateOf(recipe) }
  val isDraggingState = remember { mutableStateOf(false) }
  val haptics = rememberCardNestHaptics()

  LaunchedEffect(recipe) {
    if (!isDraggingState.value) {
      liveRecipeState.value = recipe
    }
  }

  MachinedRollerSurface(
    committedRecipe = recipe,
    liveRecipeProvider = { liveRecipeState.value },
    grooveOffsetProvider = { grooveState.floatValue },
    axisLabel = "↔ Hue   ↕ Depth",
    borderColor = borderColor,
    height = 42.dp,
    modifier = modifier,
    onDragStateChange = { isDraggingState.value = it },
    onGrooveDelta = { grooveState.floatValue += it },
    onLiveRecipe = { updated ->
      liveRecipeState.value = updated
      onLiveRecipeChange(updated)
    },
    onCommitRecipe = { committed ->
      liveRecipeState.value = committed
      onCommitRecipe(committed, true)
    },
    onCancelGesture = {
      liveRecipeState.value = recipe
      onCancelGesture()
    },
    onStepAction = { updated ->
      haptics.segmentTick()
      liveRecipeState.value = updated
      onCommitRecipe(updated, false)
    },
  )
}

@Composable
private fun MachinedRollerSurface(committedRecipe: CardColorRecipe, liveRecipeProvider: () -> CardColorRecipe, grooveOffsetProvider: () -> Float, axisLabel: String, borderColor: Color, height: Dp, modifier: Modifier = Modifier, onDragStateChange: (Boolean) -> Unit, onGrooveDelta: (Float) -> Unit, onLiveRecipe: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe) -> Unit, onCancelGesture: () -> Unit, onStepAction: (CardColorRecipe) -> Unit) {
  val density = LocalDensity.current
  val haptics = rememberCardNestHaptics()
  val viewConfig = LocalViewConfiguration.current
  val scope = rememberCoroutineScope()

  val currentCommitted by rememberUpdatedState(committedRecipe)
  val currentDragState by rememberUpdatedState(onDragStateChange)
  val currentGrooveDelta by rememberUpdatedState(onGrooveDelta)
  val currentOnLive by rememberUpdatedState(onLiveRecipe)
  val currentOnCommit by rememberUpdatedState(onCommitRecipe)
  val currentOnCancel by rememberUpdatedState(onCancelGesture)

  val pressSinkAnim = remember { Animatable(0f) }
  val releaseSinkSpec = CardNestMotion.fastSpatial<Float>()
  val shader = remember { RuntimeShader(LATHE_STRIP_AGSL) }
  val brush = remember(shader) { ShaderBrush(shader) }
  val stripCache = remember { RollerStripCache() }
  val rollerShape = RoundedCornerShape(16.dp)

  val committedBodyColor = remember(committedRecipe) {
    val cols = committedRecipe.evaluateComposeColors()
    cols[committedRecipe.bodyIndex.coerceIn(0, cols.lastIndex)]
  }

  val overlayInk = if (CardPresets.relativeLuminance(committedBodyColor) > 0.44f) Color(0xFF0F172A) else Color(0xFFF8FAFC)

  val semanticsModifier = Modifier.semantics {
    contentDescription = "Quick recolor roller"
    customActions = listOf(
      CustomAccessibilityAction("Shift hue forward") {
        onStepAction(committedRecipe.withCoordinates(hue = committedRecipe.coordinates.hue + 18f))
        true
      },
      CustomAccessibilityAction("Shift hue backward") {
        onStepAction(committedRecipe.withCoordinates(hue = committedRecipe.coordinates.hue - 18f))
        true
      },
      CustomAccessibilityAction("Lighten card") {
        onStepAction(committedRecipe.withCoordinates(depth = committedRecipe.coordinates.depth + 0.10f))
        true
      },
      CustomAccessibilityAction("Darken card") {
        onStepAction(committedRecipe.withCoordinates(depth = committedRecipe.coordinates.depth - 0.10f))
        true
      },
    )
  }

  val gestureModifier = Modifier.pointerInput(Unit) {
    val touchSlopPx = viewConfig.touchSlop
    val rearmPx = with(density) { 8.dp.toPx() }
    val tickStepPx = with(density) { 18.dp.toPx() }

    awaitEachGesture {
      val down = awaitFirstDown(requireUnconsumed = false)
      val startSnapshot = currentCommitted
      val startCoords = startSnapshot.coordinates

      currentDragState(true)
      scope.launch { pressSinkAnim.animateTo(1f, CardNestMotion.visualEffectSpring()) }

      var passedSlop = false
      var axisLock = AxisLock.NONE
      var totalDxPx = 0f
      var totalDyPx = 0f
      var tickAccumPx = 0f
      var activeRecipe = startSnapshot
      var verticalEndArmedLow = startCoords.depth > 0.02f
      var verticalEndArmedHigh = startCoords.depth < 0.98f
      var lowEndpointY = Float.NaN
      var highEndpointY = Float.NaN
      var completedCleanly = false
      var cancelled = false

      try {
        while (true) {
          val event = awaitPointerEvent()
          val change = event.changes.firstOrNull { it.id == down.id }
          if (change == null) {
            cancelled = true
            break
          }

          if (!change.pressed) {
            if (change.isConsumed) cancelled = true
            break
          }

          if (change.isConsumed) {
            cancelled = true
            break
          }

          val delta = change.positionChange()
          if (delta == Offset.Zero) continue

          totalDxPx += delta.x
          totalDyPx += delta.y

          if (!passedSlop) {
            val dist = hypot(totalDxPx, totalDyPx)
            if (dist < touchSlopPx) continue

            val angleDeg = abs(atan2(totalDyPx.toDouble(), totalDxPx.toDouble()) * 180.0 / PI)
            axisLock = when {
              angleDeg <= 15.0 || angleDeg >= 165.0 -> AxisLock.HORIZONTAL
              abs(angleDeg - 90.0) <= 15.0 -> AxisLock.VERTICAL
              else -> AxisLock.FREE
            }

            passedSlop = true
            haptics.segmentTick()
            val excessRatio = ((dist - touchSlopPx) / dist).coerceAtLeast(0f)
            totalDxPx *= excessRatio
            totalDyPx *= excessRatio
          }

          change.consume()

          val effDxPx = if (axisLock == AxisLock.VERTICAL) 0f else totalDxPx
          val effDyPx = if (axisLock == AxisLock.HORIZONTAL) 0f else totalDyPx
          val dxDp = effDxPx / density.density
          val dyDp = effDyPx / density.density

          if (axisLock != AxisLock.VERTICAL) {
            currentGrooveDelta(delta.x)
          }

          tickAccumPx += hypot(
            if (axisLock == AxisLock.VERTICAL) 0f else delta.x,
            if (axisLock == AxisLock.HORIZONTAL) 0f else delta.y,
          )

          if (tickAccumPx >= tickStepPx) {
            haptics.frequentTick()
            tickAccumPx %= tickStepPx
          }

          val nextHue = startCoords.hue + dxDp * 1.5f
          val nextDepth = (startCoords.depth - dyDp / 110f).coerceIn(0f, 1f)

          if (nextDepth <= 0.005f && verticalEndArmedLow) {
            haptics.threshold()
            verticalEndArmedLow = false
            lowEndpointY = effDyPx
          } else if (!verticalEndArmedLow && (lowEndpointY.isNaN() || abs(effDyPx - lowEndpointY) >= rearmPx) && nextDepth > 0.04f) {
            verticalEndArmedLow = true
          }

          if (nextDepth >= 0.995f && verticalEndArmedHigh) {
            haptics.threshold()
            verticalEndArmedHigh = false
            highEndpointY = effDyPx
          } else if (!verticalEndArmedHigh && (highEndpointY.isNaN() || abs(effDyPx - highEndpointY) >= rearmPx) && nextDepth < 0.96f) {
            verticalEndArmedHigh = true
          }

          activeRecipe = startSnapshot.withCoordinates(hue = nextHue, depth = nextDepth)
          currentOnLive(activeRecipe)
        }

        completedCleanly = !cancelled
      } finally {
        currentDragState(false)
        scope.launch { pressSinkAnim.animateTo(0f, releaseSinkSpec) }

        if (!completedCleanly) {
          currentOnCancel()
        } else if (passedSlop) {
          currentOnCommit(activeRecipe)
        }
      }
    }
  }

  val surfaceModifier = modifier
    .fillMaxWidth()
    .height(height)
    .graphicsLayer {
      val sink = pressSinkAnim.value
      translationY = sink * 1.5.dp.toPx()
      val scale = 1f - sink * 0.010f
      scaleX = scale
      scaleY = scale
    }
    .clip(rollerShape)
    .border(1.25.dp, borderColor, rollerShape)
    .drawBehind {
      if (size.width <= 0f || size.height <= 0f) return@drawBehind
      val sampledStrip = stripCache.resolve(liveRecipeProvider())

      shader.setFloatUniform("uSize", size.width, size.height)
      shader.setFloatUniform("uGrooveShift", grooveOffsetProvider())
      shader.setFloatUniform("uPressed", pressSinkAnim.value)

      for (i in 0..4) {
        val (b, g) = sampledStrip[i]
        shader.setFloatUniform("uB$i", b.red, b.green, b.blue)
        shader.setFloatUniform("uG$i", g.red, g.green, g.blue)
      }

      drawRect(brush)
    }
    .then(semanticsModifier)
    .then(gestureModifier)

  Box(surfaceModifier) {
    Canvas(Modifier.fillMaxSize()) {
      val liveCoords = liveRecipeProvider().coordinates
      val centerX = size.width * 0.5f

      drawLine(
        color = overlayInk.copy(alpha = 0.88f),
        start = Offset(centerX, 0f),
        end = Offset(centerX, 11.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )

      val trackTop = 10.dp.toPx()
      val trackBottom = size.height - 10.dp.toPx()
      val gaugeY = trackBottom - (trackBottom - trackTop) * liveCoords.depth.coerceIn(0f, 1f)
      val edgeInset = 9.dp.toPx()

      listOf(edgeInset, size.width - edgeInset).forEach { gx ->
        drawLine(
          color = overlayInk.copy(alpha = 0.24f),
          start = Offset(gx, trackTop),
          end = Offset(gx, trackBottom),
          strokeWidth = 1.5.dp.toPx(),
          cap = StrokeCap.Round,
        )

        drawCircle(
          color = overlayInk.copy(alpha = 0.90f),
          radius = 2.6.dp.toPx(),
          center = Offset(gx, gaugeY),
        )
      }
    }

    Text(
      text = axisLabel,
      fontFamily = CardFonts.appUi,
      fontWeight = FontWeight.SemiBold,
      fontSize = 10.sp,
      letterSpacing = 0.04.em,
      color = overlayInk.copy(alpha = 0.78f),
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
    )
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
private fun PigmentExpressiveSlider(pigmentValue: Float, neutralColor: Color, midColor: Color, accentColor: Color, tonalContainer: Color, onTonalContainer: Color, activeContainer: Color, haptics: CardNestHaptics, onInteractStateChange: (Boolean) -> Unit, onDragStateChange: (Boolean) -> Unit, onLivePigment: (Float) -> Unit, onCommitPigment: (Float, Boolean) -> Unit, onCancelPigment: () -> Unit) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val isDragged by interactionSource.collectIsDraggedAsState()

  val currentInteract by rememberUpdatedState(onInteractStateChange)
  val currentDragState by rememberUpdatedState(onDragStateChange)
  val currentLive by rememberUpdatedState(onLivePigment)
  val currentCommit by rememberUpdatedState(onCommitPigment)
  val currentCancel by rememberUpdatedState(onCancelPigment)

  val isActivelySliding = remember { mutableStateOf(false) }
  val didDragRef = remember { mutableStateOf(false) }
  val dragCancelledRef = remember { mutableStateOf(false) }
  val latestPigmentRef = remember { mutableFloatStateOf(pigmentValue) }
  val lastTickPigmentRef = remember { mutableFloatStateOf(pigmentValue) }
  val lastTickTimeMsRef = remember { mutableLongStateOf(0L) }
  val lowArmedRef = remember { mutableStateOf(pigmentValue > 0.03f) }
  val highArmedRef = remember { mutableStateOf(pigmentValue < 0.97f) }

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
              currentDragState(false)
            }
          }
        }
      }
    }
  }

  val clampedValue = pigmentValue.coerceIn(0f, 1f)
  val sliderState = rememberSliderState(
    value = clampedValue,
    trackRange = 0f..1f,
  )

  if (!isActivelySliding.value) {
    if (sliderState.value != clampedValue) {
      sliderState.value = clampedValue
    }

    latestPigmentRef.floatValue = clampedValue
  }

  val thumbHalfDp by animateDpAsState(
    targetValue = if (isPressed || isDragged) 1.dp else 2.dp,
    animationSpec = CardNestMotion.visualEffectSpring(),
    label = "pigmentThumbHalfWidth",
  )

  val sliderColors = SliderDefaults.colors(
    thumbColor = activeContainer,
    activeTrackColor = activeContainer,
    inactiveTrackColor = tonalContainer,
  )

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
        currentDragState(true)
        haptics.sliderGrab()
        lastTickPigmentRef.floatValue = clamped
        lastTickTimeMsRef.longValue = nowMs
        lowArmedRef.value = preGestureValue > 0.03f
        highArmedRef.value = preGestureValue < 0.97f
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
        currentDragState(false)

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
            drawPath(path = trackPath, color = tonalContainer)

            val stopX = size.height * 0.5f
            if (leftSegRight - stopX > 6.dp.toPx()) {
              drawCircle(
                color = onTonalContainer.copy(alpha = 0.42f),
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
            drawPath(path = trackPath, color = tonalContainer)

            val stopX = size.width - size.height * 0.5f
            if (stopX - rightSegLeft > 6.dp.toPx()) {
              drawCircle(
                color = onTonalContainer.copy(alpha = 0.42f),
                radius = 2.dp.toPx(),
                center = Offset(stopX, size.height * 0.5f),
              )
            }
          }
        }

        // Strict single-side inset chroma droplet: switches cleanly at the threshold so it never ghosts on both sides.
        val activeLen = if (isRtl) size.width - rightSegLeft else leftSegRight
        val inactiveLen = if (isRtl) leftSegRight else size.width - rightSegLeft
        val minCapForIconPx = 26.dp.toPx()
        val iconInsetPx = 14.dp.toPx()
        val cy = size.height * 0.5f

        if (activeLen >= minCapForIconPx) {
          val iconX = if (isRtl) size.width - iconInsetPx else iconInsetPx
          val ink = if (neutralColor.luminance() > 0.20f) {
            Color(0xFF14171D).copy(alpha = 0.84f)
          } else {
            Color(0xFFF8FAFC).copy(alpha = 0.90f)
          }

          drawPigmentDropletIcon(dropletPath, Offset(iconX, cy), ink, isRtl)
        } else if (inactiveLen >= minCapForIconPx) {
          val iconX = if (isRtl) leftSegRight - iconInsetPx else rightSegLeft + iconInsetPx
          drawPigmentDropletIcon(dropletPath, Offset(iconX, cy), onTonalContainer.copy(alpha = 0.78f), isRtl)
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
