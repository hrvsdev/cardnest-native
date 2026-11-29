package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cardnest.R
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.theme.CardFonts
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language

enum class ColorInstrumentMode(val label: String) {
  LATHE("Lathe"),
  MOOD_PAD("Pad"),
  RIBBONS("Ribbons"),
}

private enum class LatheChannel(val label: String) {
  BODY("Body"),
  GLINT("Glint"),
}

private enum class AxisLock {
  NONE,
  HORIZONTAL,
  VERTICAL,
  FREE,
}

private class RollerStripCache {
  var recipe: CardColorRecipe? = null
  var isGlint: Boolean = false
  var samples: List<Pair<Color, Color>> = emptyList()

  fun resolve(current: CardColorRecipe, glint: Boolean): List<Pair<Color, Color>> {
    if (recipe === current && isGlint == glint && samples.size == 5) return samples

    recipe = current
    isGlint = glint
    samples = SAMPLE_OFFSETS_DP.map { dpOffset ->
      val sampleRecipe = if (glint) {
        current.withCoordinates(separation = (current.coordinates.separation + dpOffset / 96f).coerceIn(-1f, 1f))
      } else {
        current.withCoordinates(hue = current.coordinates.hue + dpOffset * 1.5f)
      }

      val cols = sampleRecipe.evaluateComposeColors()
      val body = cols[sampleRecipe.bodyIndex.coerceIn(0, cols.lastIndex)]
      val glintColor = cols[sampleRecipe.glowIndex.coerceIn(0, cols.lastIndex)]
      body to glintColor
    }

    return samples
  }

  companion object {
    // Left-to-right negated offsets so pushing right (+dx) rolls the left-hand material 1:1 under the center index.
    private val SAMPLE_OFFSETS_DP = floatArrayOf(64f, 32f, 0f, -32f, -64f)
  }
}

@Language("AGSL")
private const val LATHE_STRIP_AGSL = """
uniform float2 uSize;
uniform float uGrooveShift;
uniform float uIsGlint;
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

  // Cylindrical drum curvature: top-lit crown with gentle bottom rolloff
  float crownDelta = (uv.y - 0.32) * 2.35;
  float crown = exp(-(crownDelta * crownDelta));
  float glintMix = mix(crown * 0.44, 0.28 + crown * 0.64, uIsGlint);
  float3 lab = mix(bodyLab, glintLab, clamp(glintMix, 0.0, 1.0));

  float3 rgb = linearToSrgb(oklabToLinear(lab));

  // Convex 3D cylindrical shading
  float highlightDelta = (uv.y - 0.22) * 4.5;
  float cylLight = 0.88 + 0.16 * sin(uv.y * 3.14159265) + exp(-(highlightDelta * highlightDelta)) * 0.07;
  float edgeVignette = 1.0 - pow(max(abs(uv.x - 0.5) * 2.0, 1e-6), 2.4) * 0.14;
  rgb *= cylLight * edgeVignette * (1.0 - uPressed * 0.04);

  // Fine machined knurl grooves tracking 1:1 with thumb displacement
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

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;

  float hueRad = uv.x * 6.2831853;
  float depth = 1.0 - uv.y;
  float l = clamp(0.18 + depth * 0.72, 0.14, 0.92);
  float bell = sin(clamp(0.16 + depth * 0.74, 0.05, 0.95) * 3.14159265);
  float c = clamp(uPigment, 0.0, 1.0) * 0.145 * bell;

  float3 lab = float3(l, c * cos(hueRad), c * sin(hueRad));
  float3 rgb = linearToSrgb(oklabToLinear(lab));
  return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
}
"""

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ColorLatheInstrument(recipe: CardColorRecipe, tonalContainer: Color, onTonalContainer: Color, activeContainer: Color, onActiveContainer: Color, onStage: Color, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  var channel by remember { mutableStateOf(LatheChannel.BODY) }
  val grooveOffsetState = remember { mutableFloatStateOf(0f) }
  val liveRecipeState = remember(recipe) { mutableStateOf(recipe) }

  val isGlint = channel == LatheChannel.GLINT
  val axisHint = if (isGlint) "↔ Separation   ↕ Pigment" else "↔ Hue   ↕ Depth"

  val channels = LatheChannel.entries
  val interactions = remember { List(channels.size) { MutableInteractionSource() } }
  val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
  val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
  val iconShapes = IconButtonDefaults.shapes()
  val iconColors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = tonalContainer, contentColor = onTonalContainer)
  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = tonalContainer,
    contentColor = onTonalContainer,
    checkedContainerColor = activeContainer,
    checkedContentColor = onActiveContainer,
  )

  val handleAlignClick = {
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    val aligned = recipe.alignHues()
    liveRecipeState.value = aligned
    onCommitRecipe(aligned, false)
  }

  val handleResetClick = {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    val reset = recipe.resetToOrigin()
    liveRecipeState.value = reset
    onCommitRecipe(reset, false)
  }

  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    MachinedRollerSurface(
      committedRecipe = recipe,
      liveRecipeProvider = { liveRecipeState.value },
      isGlint = isGlint,
      grooveOffsetProvider = { grooveOffsetState.floatValue },
      axisLabel = axisHint,
      showCenterDetent = isGlint,
      borderColor = onStage.copy(alpha = 0.22f),
      height = 84.dp,
      onGrooveDelta = { grooveOffsetState.floatValue += it },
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
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        liveRecipeState.value = updated
        onCommitRecipe(updated, false)
      },
    )

    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
      ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        channels.forEachIndexed { index, item ->
          val shapes = if (index == 0) leadingShapes else trailingShapes
          val checked = channel == item
          val onToggleChannel: (Boolean) -> Unit = { isChecked ->
            if (isChecked) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              channel = item
            }
          }

          customItem(
            buttonGroupContent = {
              ToggleButton(checked, onToggleChannel, Modifier.weight(1f).height(44.dp).animateWidth(interactions[index]), shapes = shapes, colors = toggleColors, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), interactionSource = interactions[index]) {
                Text(
                  text = item.label,
                  fontFamily = CardFonts.brandDisplay,
                  fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 13.sp,
                  softWrap = false,
                  maxLines = 1,
                )
              }
            },
            menuContent = { state ->
              DropdownMenuItem(
                text = { Text(item.label) },
                onClick = {
                  channel = item
                  state.dismiss()
                },
              )
            },
          )
        }
      }

      if (recipe.hasResidualOffsets && isGlint) {
        FilledTonalIconButton(handleAlignClick, iconShapes, Modifier.size(44.dp), colors = iconColors) {
          Icon(
            painter = painterResource(R.drawable.ic_align_hues),
            contentDescription = "Align hues",
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (!recipe.isAtOrigin) {
        FilledTonalIconButton(handleResetClick, iconShapes, Modifier.size(44.dp), colors = iconColors) {
          Icon(
            painter = painterResource(R.drawable.ic_reset),
            contentDescription = "Restore preset colors",
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoodPadInstrument(recipe: CardColorRecipe, tonalContainer: Color, onTonalContainer: Color, activeContainer: Color, onActiveContainer: Color, onStage: Color, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  val currentRecipe by rememberUpdatedState(recipe)
  val currentOnLive by rememberUpdatedState(onLiveRecipeChange)
  val currentOnCommit by rememberUpdatedState(onCommitRecipe)
  val currentOnCancel by rememberUpdatedState(onCancelGesture)

  val liveRecipeState = remember(recipe) { mutableStateOf(recipe) }
  val isDraggingPadState = remember { mutableStateOf(false) }

  val padShader = remember { RuntimeShader(MOOD_PAD_AGSL) }
  val padBrush = remember(padShader) { ShaderBrush(padShader) }
  val padShape = RoundedCornerShape(20.dp)

  val harmonies = remember {
    listOf(
      "Mono" to 0f,
      "Flow" to 0.45f,
      "Split" to -0.85f,
    )
  }

  val selectedHarmonyIndex = remember(recipe.coordinates.separation) {
    val s = recipe.coordinates.separation
    when {
      abs(s) < 0.16f -> 0
      s > 0f -> 1
      else -> 2
    }
  }

  val accentColor = remember(recipe) { Color(recipe.evaluateColors().last()) }
  val interactions = remember { List(harmonies.size) { MutableInteractionSource() } }
  val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
  val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
  val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = tonalContainer,
    contentColor = onTonalContainer,
    checkedContainerColor = activeContainer,
    checkedContentColor = onActiveContainer,
  )

  fun mapPadTouch(pos: Offset, width: Int, height: Int, base: CardColorRecipe): CardColorRecipe {
    val hue = ((pos.x / width.coerceAtLeast(1)) * 360f).coerceIn(0f, 359.9f)
    val depth = (1f - (pos.y / height.coerceAtLeast(1))).coerceIn(0f, 1f)
    return base.withCoordinates(hue = hue, depth = depth)
  }

  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    val padModifier = Modifier
      .fillMaxWidth()
      .height(84.dp)
      .clip(padShape)
      .border(1.25.dp, onStage.copy(alpha = 0.22f), padShape)
      .drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        padShader.setFloatUniform("uSize", size.width, size.height)
        padShader.setFloatUniform("uPigment", liveRecipeState.value.coordinates.pigment.coerceAtLeast(0.10f))
        drawRect(padBrush)
      }
      .pointerInput(Unit) {
        detectTapGestures { pos ->
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          val updated = mapPadTouch(pos, size.width, size.height, currentRecipe)
          liveRecipeState.value = updated
          currentOnCommit(updated, false)
        }
      }
      .pointerInput(Unit) {
        var gestureLatest = currentRecipe
        detectDragGestures(
          onDragStart = { start ->
            isDraggingPadState.value = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            gestureLatest = mapPadTouch(start, size.width, size.height, currentRecipe)
            liveRecipeState.value = gestureLatest
            currentOnLive(gestureLatest)
          },
          onDragEnd = {
            isDraggingPadState.value = false
            currentOnCommit(gestureLatest, true)
          },
          onDragCancel = {
            isDraggingPadState.value = false
            liveRecipeState.value = currentRecipe
            currentOnCancel()
          },
          onDrag = { change, _ ->
            change.consume()
            gestureLatest = mapPadTouch(change.position, size.width, size.height, gestureLatest)
            liveRecipeState.value = gestureLatest
            currentOnLive(gestureLatest)
          },
        )
      }

    Box(padModifier) {
      Canvas(Modifier.fillMaxSize()) {
        val liveCoords = liveRecipeState.value.coordinates
        val x = (liveCoords.hue / 360f).coerceIn(0f, 1f) * size.width
        val y = (1f - liveCoords.depth.coerceIn(0f, 1f)) * size.height
        val target = Offset(x, y)
        val reticleR = if (isDraggingPadState.value) 12.dp.toPx() else 9.dp.toPx()

        drawLine(Color.White.copy(alpha = 0.30f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.30f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())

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
          style = Stroke(width = 2.2.dp.toPx()),
        )
      }

      MoodPadReadoutBadge(
        liveRecipeState = liveRecipeState,
        modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 8.dp, vertical = 6.dp),
      )
    }

    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
      ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.weight(1.2f), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        harmonies.forEachIndexed { index, (label, sep) ->
          val shapes = when (index) {
            0 -> leadingShapes
            harmonies.lastIndex -> trailingShapes
            else -> middleShapes
          }

          val checked = selectedHarmonyIndex == index
          val onSelectHarmony: (Boolean) -> Unit = { isChecked ->
            if (isChecked) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              val updated = if (sep == 0f) currentRecipe.alignHues() else currentRecipe.withCoordinates(separation = sep, clearResiduals = true)
              liveRecipeState.value = updated
              currentOnCommit(updated, false)
            }
          }

          customItem(
            buttonGroupContent = {
              ToggleButton(checked, onSelectHarmony, Modifier.weight(1f).height(44.dp).animateWidth(interactions[index]), shapes = shapes, colors = toggleColors, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp), interactionSource = interactions[index]) {
                Text(
                  text = label,
                  fontFamily = CardFonts.brandDisplay,
                  fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 12.sp,
                  softWrap = false,
                  maxLines = 1,
                )
              }
            },
            menuContent = { state ->
              DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                  val updated = if (sep == 0f) currentRecipe.alignHues() else currentRecipe.withCoordinates(separation = sep, clearResiduals = true)
                  liveRecipeState.value = updated
                  currentOnCommit(updated, false)
                  state.dismiss()
                },
              )
            },
          )
        }
      }

      PigmentPillScrubber(
        pigmentProvider = { liveRecipeState.value.coordinates.pigment },
        accentColor = accentColor,
        borderColor = onStage.copy(alpha = 0.20f),
        modifier = Modifier.weight(0.8f).height(44.dp),
        onLivePigment = { p ->
          val updated = liveRecipeState.value.withCoordinates(pigment = p)
          liveRecipeState.value = updated
          currentOnLive(updated)
        },
        onCommitPigment = { p, fromDrag ->
          val updated = liveRecipeState.value.withCoordinates(pigment = p)
          liveRecipeState.value = updated
          currentOnCommit(updated, fromDrag)
        },
        onCancel = {
          liveRecipeState.value = currentRecipe
          currentOnCancel()
        },
      )
    }
  }
}

@Composable
private fun MoodPadReadoutBadge(liveRecipeState: MutableState<CardColorRecipe>, modifier: Modifier = Modifier) {
  val coords = liveRecipeState.value.coordinates

  Box(modifier.clip(CircleShape).background(Color(0xFF0A0C12).copy(alpha = 0.54f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
    Text(
      text = "HUE ${coords.hue.toInt()}°  ·  DEPTH ${(coords.depth * 100).toInt()}%",
      fontFamily = CardFonts.cardNumerals,
      fontWeight = FontWeight.SemiBold,
      fontSize = 9.5.sp,
      letterSpacing = 0.7.sp,
      color = Color.White.copy(alpha = 0.92f),
    )
  }
}

@Composable
fun DualRibbonsInstrument(recipe: CardColorRecipe, onStage: Color, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  val bodyGrooveState = remember { mutableFloatStateOf(0f) }
  val glintGrooveState = remember { mutableFloatStateOf(0f) }
  val liveRecipeState = remember(recipe) { mutableStateOf(recipe) }

  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    MachinedRollerSurface(
      committedRecipe = recipe,
      liveRecipeProvider = { liveRecipeState.value },
      isGlint = false,
      grooveOffsetProvider = { bodyGrooveState.floatValue },
      axisLabel = "BODY  ·  ↔ Hue   ↕ Depth",
      showCenterDetent = false,
      borderColor = onStage.copy(alpha = 0.22f),
      height = 64.dp,
      onGrooveDelta = { bodyGrooveState.floatValue += it },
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
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        liveRecipeState.value = updated
        onCommitRecipe(updated, false)
      },
    )

    MachinedRollerSurface(
      committedRecipe = recipe,
      liveRecipeProvider = { liveRecipeState.value },
      isGlint = true,
      grooveOffsetProvider = { glintGrooveState.floatValue },
      axisLabel = "GLINT  ·  ↔ Split   ↕ Pigment",
      showCenterDetent = true,
      borderColor = onStage.copy(alpha = 0.22f),
      height = 64.dp,
      onGrooveDelta = { glintGrooveState.floatValue += it },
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
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        liveRecipeState.value = updated
        onCommitRecipe(updated, false)
      },
    )
  }
}

@Composable
fun QuickPresetTintRibbon(recipe: CardColorRecipe, borderColor: Color, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit, modifier: Modifier = Modifier) {
  val grooveState = remember { mutableFloatStateOf(0f) }
  val liveRecipeState = remember(recipe) { mutableStateOf(recipe) }
  val haptics = LocalHapticFeedback.current

  MachinedRollerSurface(
    committedRecipe = recipe,
    liveRecipeProvider = { liveRecipeState.value },
    isGlint = false,
    grooveOffsetProvider = { grooveState.floatValue },
    axisLabel = "SLIDE TO RECOLOR PRESET  ·  ↔ Hue   ↕ Depth",
    showCenterDetent = false,
    borderColor = borderColor,
    height = 42.dp,
    modifier = modifier,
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
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      liveRecipeState.value = updated
      onCommitRecipe(updated, false)
    },
  )
}

@Composable
private fun MachinedRollerSurface(committedRecipe: CardColorRecipe, liveRecipeProvider: () -> CardColorRecipe, isGlint: Boolean, grooveOffsetProvider: () -> Float, axisLabel: String, showCenterDetent: Boolean, borderColor: Color, height: Dp, modifier: Modifier = Modifier, onGrooveDelta: (Float) -> Unit, onLiveRecipe: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe) -> Unit, onCancelGesture: () -> Unit, onStepAction: (CardColorRecipe) -> Unit) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val viewConfig = LocalViewConfiguration.current
  val scope = rememberCoroutineScope()

  val currentCommitted by rememberUpdatedState(committedRecipe)
  val currentIsGlint by rememberUpdatedState(isGlint)
  val currentGrooveDelta by rememberUpdatedState(onGrooveDelta)
  val currentOnLive by rememberUpdatedState(onLiveRecipe)
  val currentOnCommit by rememberUpdatedState(onCommitRecipe)
  val currentOnCancel by rememberUpdatedState(onCancelGesture)

  val pressSinkAnim = remember { Animatable(0f) }
  val shader = remember { RuntimeShader(LATHE_STRIP_AGSL) }
  val brush = remember(shader) { ShaderBrush(shader) }
  val stripCache = remember { RollerStripCache() }
  val rollerShape = RoundedCornerShape(if (height <= 46.dp) 16.dp else 20.dp)

  val committedBodyColor = remember(committedRecipe) {
    val cols = committedRecipe.evaluateComposeColors()
    cols[committedRecipe.bodyIndex.coerceIn(0, cols.lastIndex)]
  }

  val overlayInk = if (CardPresets.relativeLuminance(committedBodyColor) > 0.44f) Color(0xFF0F172A) else Color(0xFFF8FAFC)

  val semanticsModifier = Modifier.semantics {
    contentDescription = if (isGlint) "Glint color roller" else "Body color roller"
    customActions = if (isGlint) {
      listOf(
        CustomAccessibilityAction("Increase separation") {
          onStepAction(committedRecipe.withCoordinates(separation = committedRecipe.coordinates.separation + 0.15f))
          true
        },
        CustomAccessibilityAction("Decrease separation") {
          onStepAction(committedRecipe.withCoordinates(separation = committedRecipe.coordinates.separation - 0.15f))
          true
        },
        CustomAccessibilityAction("Increase pigment") {
          onStepAction(committedRecipe.withCoordinates(pigment = committedRecipe.coordinates.pigment + 0.12f))
          true
        },
        CustomAccessibilityAction("Decrease pigment") {
          onStepAction(committedRecipe.withCoordinates(pigment = committedRecipe.coordinates.pigment - 0.12f))
          true
        },
      )
    } else {
      listOf(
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
  }

  val gestureModifier = Modifier.pointerInput(Unit) {
    val touchSlopPx = viewConfig.touchSlop
    val rearmPx = with(density) { 6.dp.toPx() }

    awaitEachGesture {
      val down = awaitFirstDown(requireUnconsumed = false)
      val startSnapshot = currentCommitted
      val startCoords = startSnapshot.coordinates
      val glintMode = currentIsGlint

      scope.launch { pressSinkAnim.animateTo(1f, CardNestMotion.visualEffectSpring()) }

      var passedSlop = false
      var axisLock = AxisLock.NONE
      var totalDxPx = 0f
      var totalDyPx = 0f
      var activeRecipe = startSnapshot
      var prevSep = startCoords.separation
      var lastZeroTickX = Float.NaN
      var verticalEndArmedLow = (if (glintMode) startCoords.pigment else startCoords.depth) > 0.02f
      var verticalEndArmedHigh = (if (glintMode) startCoords.pigment else startCoords.depth) < 0.98f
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
            val excessRatio = ((dist - touchSlopPx) / dist).coerceAtLeast(0f)
            totalDxPx *= excessRatio
            totalDyPx *= excessRatio
          }

          change.consume()

          val effDxPx = if (axisLock == AxisLock.VERTICAL) 0f else totalDxPx
          val effDyPx = if (axisLock == AxisLock.HORIZONTAL) 0f else totalDyPx
          val dxDp = effDxPx / density.density
          val dyDp = effDyPx / density.density

          activeRecipe = if (glintMode) {
            val nextSep = (startCoords.separation + dxDp / 96f).coerceIn(-1f, 1f)
            val nextPigment = (startCoords.pigment - dyDp / 96f).coerceIn(0f, 1f)

            if (axisLock != AxisLock.VERTICAL && abs(nextSep - prevSep) > 1e-4f) {
              currentGrooveDelta(delta.x)
            }

            val crossedZero = (prevSep < 0f && nextSep >= 0f) || (prevSep > 0f && nextSep <= 0f)
            val canTickZero = lastZeroTickX.isNaN() || abs(effDxPx - lastZeroTickX) >= rearmPx

            if (crossedZero && canTickZero) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              lastZeroTickX = effDxPx
            }

            prevSep = nextSep

            if (nextPigment <= 0.005f && verticalEndArmedLow) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              verticalEndArmedLow = false
              lowEndpointY = effDyPx
            } else if (!verticalEndArmedLow && !lowEndpointY.isNaN() && abs(effDyPx - lowEndpointY) >= rearmPx && nextPigment > 0.04f) {
              verticalEndArmedLow = true
            }

            if (nextPigment >= 0.995f && verticalEndArmedHigh) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              verticalEndArmedHigh = false
              highEndpointY = effDyPx
            } else if (!verticalEndArmedHigh && !highEndpointY.isNaN() && abs(effDyPx - highEndpointY) >= rearmPx && nextPigment < 0.96f) {
              verticalEndArmedHigh = true
            }

            startSnapshot.withCoordinates(separation = nextSep, pigment = nextPigment)
          } else {
            if (axisLock != AxisLock.VERTICAL) {
              currentGrooveDelta(delta.x)
            }

            val nextHue = startCoords.hue + dxDp * 1.5f
            val nextDepth = (startCoords.depth - dyDp / 110f).coerceIn(0f, 1f)

            if (nextDepth <= 0.005f && verticalEndArmedLow) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              verticalEndArmedLow = false
              lowEndpointY = effDyPx
            } else if (!verticalEndArmedLow && !lowEndpointY.isNaN() && abs(effDyPx - lowEndpointY) >= rearmPx && nextDepth > 0.04f) {
              verticalEndArmedLow = true
            }

            if (nextDepth >= 0.995f && verticalEndArmedHigh) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              verticalEndArmedHigh = false
              highEndpointY = effDyPx
            } else if (!verticalEndArmedHigh && !highEndpointY.isNaN() && abs(effDyPx - highEndpointY) >= rearmPx && nextDepth < 0.96f) {
              verticalEndArmedHigh = true
            }

            startSnapshot.withCoordinates(hue = nextHue, depth = nextDepth)
          }

          currentOnLive(activeRecipe)
        }

        completedCleanly = !cancelled
      } finally {
        scope.launch { pressSinkAnim.animateTo(0f, CardNestMotion.spatialBouncySpring()) }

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
      val sampledStrip = stripCache.resolve(liveRecipeProvider(), isGlint)

      shader.setFloatUniform("uSize", size.width, size.height)
      shader.setFloatUniform("uGrooveShift", grooveOffsetProvider())
      shader.setFloatUniform("uIsGlint", if (isGlint) 1f else 0f)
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
      val verticalFraction = if (isGlint) liveCoords.pigment else liveCoords.depth
      val centerX = size.width * 0.5f

      // Stationary top-lip center index notch
      drawLine(
        color = overlayInk.copy(alpha = 0.88f),
        start = Offset(centerX, 0f),
        end = Offset(centerX, 11.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )

      // Engraved upper-lane zero-separation witness mark in Glint mode (clear of bottom axis label)
      if (showCenterDetent) {
        val sepX = (centerX + liveCoords.separation * 96.dp.toPx()).coerceIn(16.dp.toPx(), size.width - 16.dp.toPx())
        drawCircle(
          color = overlayInk.copy(alpha = if (abs(liveCoords.separation) < 0.03f) 0.95f else 0.45f),
          radius = 2.8.dp.toPx(),
          center = Offset(sepX, 17.dp.toPx()),
        )
      }

      // Outer vertical depth / pigment witness gauges on both edges
      val trackTop = 10.dp.toPx()
      val trackBottom = size.height - 10.dp.toPx()
      val gaugeY = trackBottom - (trackBottom - trackTop) * verticalFraction.coerceIn(0f, 1f)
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
      fontFamily = CardFonts.brandDisplay,
      fontWeight = FontWeight.SemiBold,
      fontSize = 9.5.sp,
      letterSpacing = 0.9.sp,
      color = overlayInk.copy(alpha = 0.78f),
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (height <= 46.dp) 5.dp else 7.dp),
    )
  }
}

@Composable
private fun PigmentPillScrubber(pigmentProvider: () -> Float, accentColor: Color, borderColor: Color, modifier: Modifier = Modifier, onLivePigment: (Float) -> Unit, onCommitPigment: (Float, Boolean) -> Unit, onCancel: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  val currentLive by rememberUpdatedState(onLivePigment)
  val currentCommit by rememberUpdatedState(onCommitPigment)
  val currentCancel by rememberUpdatedState(onCancel)
  val pillShape = RoundedCornerShape(22.dp)
  val neutralEnd = Color(0xFF474E59)
  val midLuminance = remember(accentColor) { CardPresets.relativeLuminance(lerp(neutralEnd, accentColor, 0.5f)) }
  val pillInk = if (midLuminance > 0.42f) Color(0xFF0F172A) else Color(0xFFF8FAFC)

  val pillModifier = modifier
    .clip(pillShape)
    .border(1.dp, borderColor, pillShape)
    .drawBehind {
      drawRect(
        Brush.horizontalGradient(
          colors = listOf(neutralEnd, accentColor),
        ),
      )
    }
    .pointerInput(Unit) {
      detectTapGestures { pos ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val p = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
        currentCommit(p, false)
      }
    }
    .pointerInput(Unit) {
      var lastP = pigmentProvider()
      detectDragGestures(
        onDragStart = { pos ->
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          lastP = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
          currentLive(lastP)
        },
        onDragEnd = { currentCommit(lastP, true) },
        onDragCancel = { currentCancel() },
        onDrag = { change, _ ->
          change.consume()
          lastP = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
          currentLive(lastP)
        },
      )
    }

  Box(pillModifier, Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
      val p = pigmentProvider().coerceIn(0f, 1f)
      val thumbX = (p * (size.width - 16.dp.toPx())) + 8.dp.toPx()
      drawRoundRect(
        color = pillInk.copy(alpha = 0.92f),
        topLeft = Offset(thumbX - 2.dp.toPx(), 7.dp.toPx()),
        size = Size(4.dp.toPx(), size.height - 14.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
      )
    }

    Text(
      text = "PIGMENT",
      fontFamily = CardFonts.brandDisplay,
      fontWeight = FontWeight.Bold,
      fontSize = 9.5.sp,
      letterSpacing = 1.1.sp,
      color = pillInk.copy(alpha = 0.88f),
    )
  }
}
