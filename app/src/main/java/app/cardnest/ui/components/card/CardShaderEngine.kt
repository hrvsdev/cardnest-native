package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import java.util.concurrent.atomic.AtomicReference
import androidx.compose.animation.Animatable as ColorAnimatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

// Drift eases back and forth inside a bounded range, so it can also be wound down to zero without a visible spin.
private const val SHADER_DRIFT_RANGE_SEC = 14f
private const val SHADER_DRIFT_PAUSE_MS = 10L

private fun <T> fluidMorphSpring() = spring<T>(
  dampingRatio = Spring.DampingRatioNoBouncy,
  stiffness = 135f,
)

@Stable
internal class CardShaderState(
  val spec: CardSurfaceSpec,
  val color0Anim: Animatable<Color, *>,
  val color1Anim: Animatable<Color, *>,
  val color2Anim: Animatable<Color, *>,
  val color3Anim: Animatable<Color, *>,
  val seedState: State<Float>,
  val grainState: State<Float>,
  val colorCountState: State<Float>,
  val lightCardState: State<Float>,
  val prevShader: CardShader,
  val currShader: CardShader,
  val shaderMorph: Animatable<Float, *>,
  val prevFinish: CardFinish,
  val currFinish: CardFinish,
  val finishMorph: Animatable<Float, *>,
  val timeState: State<Float>,
  val snapToken: Int,
  val appliedSnapToken: Int,
  private val paletteCache: CardPaletteCache,
) {
  // The slab edge follows the same morphing colors as the face instead of snapping to the next spec.
  fun currentColors(): List<Color> {
    if (snapToken != appliedSnapToken) return listOf(spec.color0, spec.color1, spec.color2, spec.color3).take(spec.colorCount.coerceIn(1, 4))
    return listOf(color0Anim.value, color1Anim.value, color2Anim.value, color3Anim.value).take(spec.colorCount.coerceIn(1, 4))
  }

  fun applyCommonUniforms(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    tilt: Offset,
    liveColors: List<Color>?,
    pxScale: Float = 1f,
    recessAlpha: Float = 0f,
    recessColor: Color = Color.Black,
    backShade: Float = 0f,
    driftAmount: Float = 1f,
  ) {
    val live = liveColors?.takeIf { it.isNotEmpty() }
    val useImmediateSpec = live == null && snapToken != appliedSnapToken
    val c0 = live?.getOrNull(0) ?: if (useImmediateSpec) spec.color0 else color0Anim.value
    val c1 = live?.getOrElse(1) { live[0] } ?: if (useImmediateSpec) spec.color1 else color1Anim.value
    val c2 = live?.getOrElse(2) { live.getOrElse(1) { live[0] } } ?: if (useImmediateSpec) spec.color2 else color2Anim.value
    val c3 = live?.getOrElse(3) { live.getOrElse(2) { live.getOrElse(1) { live[0] } } } ?: if (useImmediateSpec) spec.color3 else color3Anim.value
    val count = live?.size?.coerceIn(1, 4)?.toFloat() ?: if (useImmediateSpec) spec.colorCount.toFloat() else colorCountState.value

    shader.setFloatUniform("uSize", widthPx, heightPx)
    shader.setFloatUniform("uTilt", tilt.x, tilt.y)
    shader.setFloatUniform("uTime", timeState.value * driftAmount)
    shader.setFloatUniform("uSeed", if (useImmediateSpec) spec.seed else seedState.value)
    shader.setFloatUniform("uGrain", if (useImmediateSpec) spec.grain else grainState.value)
    shader.setFloatUniform("uCornerRadius", cornerRadiusPx)
    shader.setFloatUniform("uColorCount", count)
    shader.setFloatUniform("uPrevShader", shaderModeIndex(if (useImmediateSpec) spec.shader else prevShader))
    shader.setFloatUniform("uShaderMode", shaderModeIndex(if (useImmediateSpec) spec.shader else currShader))
    shader.setFloatUniform("uShaderMorph", if (useImmediateSpec) 1f else shaderMorph.value)
    shader.setFloatUniform("uPrevFinish", finishModeIndex(if (useImmediateSpec) spec.finish else prevFinish))
    shader.setFloatUniform("uFinishMode", finishModeIndex(if (useImmediateSpec) spec.finish else currFinish))
    shader.setFloatUniform("uFinishMorph", if (useImmediateSpec) 1f else finishMorph.value)
    shader.setFloatUniform("uLightCard", if (useImmediateSpec) (if (spec.useDarkInk) 1f else 0f) else lightCardState.value)
    shader.setFloatUniform("uPxScale", pxScale.coerceAtLeast(0.15f))
    shader.setFloatUniform("uRecessAlpha", recessAlpha.coerceIn(0f, 1f))
    shader.setFloatUniform("uRecessColor", recessColor.red, recessColor.green, recessColor.blue)
    shader.setFloatUniform("uBackShade", backShade.coerceIn(0f, 1f))
    shader.setFloatUniform("uColor0", c0.red, c0.green, c0.blue)
    shader.setFloatUniform("uColor1", c1.red, c1.green, c1.blue)
    shader.setFloatUniform("uColor2", c2.red, c2.green, c2.blue)
    shader.setFloatUniform("uColor3", c3.red, c3.green, c3.blue)
    paletteCache.get(c0, c1, c2, c3, count).applyTo(shader)
  }
}

@Composable
internal fun rememberCardShaderState(spec: CardSurfaceSpec, animateTime: () -> Boolean = { false }, morphTransitions: Boolean = true, snapToken: Int = 0): CardShaderState {
  val currentAnimateTime by rememberUpdatedState(animateTime)
  val color0Anim = remember { ColorAnimatable(spec.color0) }
  val color1Anim = remember { ColorAnimatable(spec.color1) }
  val color2Anim = remember { ColorAnimatable(spec.color2) }
  val color3Anim = remember { ColorAnimatable(spec.color3) }
  val seedAnim = remember { Animatable(spec.seed) }
  val grainAnim = remember { Animatable(spec.grain) }
  val colorCountAnim = remember { Animatable(spec.colorCount.toFloat()) }
  val lightCardAnim = remember { Animatable(if (spec.useDarkInk) 1f else 0f) }
  var prevShader by remember { mutableStateOf(spec.shader) }
  var currShader by remember { mutableStateOf(spec.shader) }
  val shaderMorph = remember { Animatable(1f) }
  var prevFinish by remember { mutableStateOf(spec.finish) }
  var currFinish by remember { mutableStateOf(spec.finish) }
  val finishMorph = remember { Animatable(1f) }
  var appliedSnapToken by remember { mutableIntStateOf(snapToken) }

  LaunchedEffect(spec, morphTransitions, snapToken) {
    val shouldSnap = !morphTransitions || snapToken != appliedSnapToken
    val targetLight = if (spec.useDarkInk) 1f else 0f
    if (shouldSnap) {
      color0Anim.snapTo(spec.color0)
      color1Anim.snapTo(spec.color1)
      color2Anim.snapTo(spec.color2)
      color3Anim.snapTo(spec.color3)
      seedAnim.snapTo(spec.seed)
      grainAnim.snapTo(spec.grain)
      colorCountAnim.snapTo(spec.colorCount.toFloat())
      lightCardAnim.snapTo(targetLight)
      prevShader = spec.shader
      currShader = spec.shader
      shaderMorph.snapTo(1f)
      prevFinish = spec.finish
      currFinish = spec.finish
      finishMorph.snapTo(1f)
      appliedSnapToken = snapToken
    } else {
      val colorSpec = fluidMorphSpring<Color>()
      val floatSpec = fluidMorphSpring<Float>()
      launch { color0Anim.animateTo(spec.color0, colorSpec) }
      launch { color1Anim.animateTo(spec.color1, colorSpec) }
      launch { color2Anim.animateTo(spec.color2, colorSpec) }
      launch { color3Anim.animateTo(spec.color3, colorSpec) }
      launch { seedAnim.animateTo(spec.seed, floatSpec) }
      launch { grainAnim.animateTo(spec.grain, floatSpec) }
      launch { colorCountAnim.animateTo(spec.colorCount.toFloat(), floatSpec) }
      launch { lightCardAnim.animateTo(targetLight, floatSpec) }
      if (spec.shader != currShader) {
        prevShader = currShader
        currShader = spec.shader
        launch {
          shaderMorph.snapTo(0f)
          shaderMorph.animateTo(1f, floatSpec)
        }
      } else if (shaderMorph.value < 1f) {
        // A newer look with the same shader cancelled this morph. Finish it, or the card stays half blended.
        launch { shaderMorph.animateTo(1f, floatSpec) }
      }
      if (spec.finish != currFinish) {
        prevFinish = currFinish
        currFinish = spec.finish
        launch {
          finishMorph.snapTo(0f)
          finishMorph.animateTo(1f, floatSpec)
        }
      } else if (finishMorph.value < 1f) {
        // A newer look with the same finish cancelled this morph. Finish it, or the card stays half blended.
        launch { finishMorph.animateTo(1f, floatSpec) }
      }
    }
  }

  val seedState = seedAnim.asState()
  val grainState = grainAnim.asState()
  val colorCountState = colorCountAnim.asState()
  val lightCardState = lightCardAnim.asState()

  val paletteCache = remember { CardPaletteCache() }
  val timeState = remember { mutableFloatStateOf(0f) }
  val elapsedSeconds = remember { mutableFloatStateOf(0f) }

  LaunchedEffect(Unit) {
    // Pausing holds the current pattern in place. Resetting it to zero made the card jump on every touch.
    snapshotFlow { currentAnimateTime() }.collectLatest { isRunning ->
      if (!isRunning) return@collectLatest
      var lastNanos = withFrameNanos { it }

      while (true) {
        // The drift is too slow to need 120 steps a second, and each one redraws the whole card.
        delay(SHADER_DRIFT_PAUSE_MS)
        withFrameNanos { frameNanos ->
          elapsedSeconds.floatValue += (frameNanos - lastNanos) / 1_000_000_000f
          lastNanos = frameNanos
          timeState.floatValue = SHADER_DRIFT_RANGE_SEC * sin(elapsedSeconds.floatValue / SHADER_DRIFT_RANGE_SEC)
        }
      }
    }
  }

  return CardShaderState(
    spec = spec,
    color0Anim = color0Anim,
    color1Anim = color1Anim,
    color2Anim = color2Anim,
    color3Anim = color3Anim,
    seedState = seedState,
    grainState = grainState,
    colorCountState = colorCountState,
    lightCardState = lightCardState,
    prevShader = prevShader,
    currShader = currShader,
    shaderMorph = shaderMorph,
    prevFinish = prevFinish,
    currFinish = currFinish,
    finishMorph = finishMorph,
    timeState = timeState,
    snapToken = snapToken,
    appliedSnapToken = appliedSnapToken,
    paletteCache = paletteCache,
  )
}

@Composable
internal fun Modifier.cardShaderSurface(state: CardShaderState, tiltProvider: () -> Offset, cornerRadius: Dp = 24.dp, liveColorsProvider: (() -> List<Color>?)? = null): Modifier {
  val shader = remember { RuntimeShader(CARD_SURFACE_ONLY_AGSL) }
  val brush = remember(shader) { ShaderBrush(shader) }

  return drawBehind {
    if (size.width <= 0f || size.height <= 0f) return@drawBehind

    state.applyCommonUniforms(
      shader = shader,
      widthPx = size.width,
      heightPx = size.height,
      cornerRadiusPx = cornerRadius.toPx(),
      tilt = tiltProvider(),
      liveColors = liveColorsProvider?.invoke(),
    )

    drawRect(brush = brush)
  }
}

@Composable
fun Modifier.cardShaderSurface(spec: CardSurfaceSpec, tiltProvider: () -> Offset, cornerRadius: Dp = 24.dp, animateTime: () -> Boolean = { false }, morphTransitions: Boolean = true, liveColorsProvider: (() -> List<Color>?)? = null, snapToken: Int = 0): Modifier {
  val state = rememberCardShaderState(
    spec = spec,
    animateTime = animateTime,
    morphTransitions = morphTransitions,
    snapToken = snapToken,
  )

  return cardShaderSurface(
    state = state,
    tiltProvider = tiltProvider,
    cornerRadius = cornerRadius,
    liveColorsProvider = liveColorsProvider,
  )
}

internal fun applyStaticCardSlabUniforms(
  shader: RuntimeShader,
  spec: CardSurfaceSpec,
  palette: CardPalette,
  widthPx: Float,
  heightPx: Float,
  cornerRadiusPx: Float,
  tilt: Offset,
  pxScale: Float = 1f,
  recessAlpha: Float = 0f,
  recessColor: Color = Color.Black,
  backShade: Float = 0f,
) {
  val modeIdx = shaderModeIndex(spec.shader)
  val finishIdx = finishModeIndex(spec.finish)
  shader.setFloatUniform("uSize", widthPx, heightPx)
  shader.setFloatUniform("uTilt", tilt.x, tilt.y)
  shader.setFloatUniform("uTime", 0f)
  shader.setFloatUniform("uSeed", spec.seed)
  shader.setFloatUniform("uGrain", spec.grain)
  shader.setFloatUniform("uCornerRadius", cornerRadiusPx)
  shader.setFloatUniform("uColorCount", spec.colorCount.toFloat())
  shader.setFloatUniform("uPrevShader", modeIdx)
  shader.setFloatUniform("uShaderMode", modeIdx)
  shader.setFloatUniform("uShaderMorph", 1f)
  shader.setFloatUniform("uPrevFinish", finishIdx)
  shader.setFloatUniform("uFinishMode", finishIdx)
  shader.setFloatUniform("uFinishMorph", 1f)
  shader.setFloatUniform("uLightCard", if (spec.useDarkInk) 1f else 0f)
  shader.setFloatUniform("uPxScale", pxScale.coerceAtLeast(0.15f))
  shader.setFloatUniform("uRecessAlpha", recessAlpha.coerceIn(0f, 1f))
  shader.setFloatUniform("uRecessColor", recessColor.red, recessColor.green, recessColor.blue)
  shader.setFloatUniform("uBackShade", backShade.coerceIn(0f, 1f))
  shader.setFloatUniform("uColor0", spec.color0.red, spec.color0.green, spec.color0.blue)
  shader.setFloatUniform("uColor1", spec.color1.red, spec.color1.green, spec.color1.blue)
  shader.setFloatUniform("uColor2", spec.color2.red, spec.color2.green, spec.color2.blue)
  shader.setFloatUniform("uColor3", spec.color3.red, spec.color3.green, spec.color3.blue)
  palette.applyTo(shader)
}

// Thread-safe lazy allows background startup pre-warming without racing the first frame.
private val staticSurfaceShader by lazy { RuntimeShader(CARD_SURFACE_ONLY_AGSL) }
private val prebuiltFrontUnifiedShader = AtomicReference<RuntimeShader?>(null)

internal fun preloadFirstFrameShaders() {
  runCatching {
    staticSurfaceShader
    prebuiltFrontUnifiedShader.compareAndSet(null, RuntimeShader(CARD_UNIFIED_FACE_AGSL))
  }
}

internal fun takePrebuiltFrontUnifiedShader(): RuntimeShader =
  prebuiltFrontUnifiedShader.getAndSet(null) ?: RuntimeShader(CARD_UNIFIED_FACE_AGSL)

private val staticSurfaceBrush by lazy { ShaderBrush(staticSurfaceShader) }

internal fun DrawScope.drawStaticCardSlab(
  spec: CardSurfaceSpec,
  palette: CardPalette,
  cornerRadiusPx: Float,
  tilt: Offset,
  pxScale: Float = 1f,
  recessAlpha: Float = 0f,
  recessColor: Color = Color.Black,
  backShade: Float = 0f,
) {
  if (size.width <= 0f || size.height <= 0f) return
  applyStaticCardSlabUniforms(
    shader = staticSurfaceShader,
    spec = spec,
    palette = palette,
    widthPx = size.width,
    heightPx = size.height,
    cornerRadiusPx = cornerRadiusPx,
    tilt = tilt,
    pxScale = pxScale,
    recessAlpha = recessAlpha,
    recessColor = recessColor,
    backShade = backShade,
  )
  drawRect(brush = staticSurfaceBrush)
}

@Composable
fun Modifier.staticCardShaderSurface(
  spec: CardSurfaceSpec,
  tiltProvider: () -> Offset,
  cornerRadius: Dp = 16.dp,
  pxScaleProvider: () -> Float = { 1f },
  recessAlphaProvider: () -> Float = { 0f },
  recessColorProvider: () -> Color = { Color.Black },
  backShadeProvider: () -> Float = { 0f },
  isVisibleProvider: () -> Boolean = { true },
): Modifier {
  val palette = remember(spec) { CardPalette.of(spec) }

  return drawBehind {
    if (size.width <= 0f || size.height <= 0f || !isVisibleProvider()) return@drawBehind
    val recessAlpha = recessAlphaProvider()
    drawStaticCardSlab(
      spec = spec,
      palette = palette,
      cornerRadiusPx = cornerRadius.toPx(),
      tilt = tiltProvider(),
      pxScale = pxScaleProvider(),
      recessAlpha = recessAlpha,
      // Only a recessed card follows the dock colour. Reading it always would redraw every card on each frame of a room change.
      recessColor = if (recessAlpha > 0f) recessColorProvider() else Color.Black,
      backShade = backShadeProvider(),
    )
  }
}

private val specimenShader by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(FINISH_SPECIMEN_AGSL) }

@Composable
fun Modifier.finishSpecimenSurface(spec: CardSurfaceSpec, tiltProvider: () -> Offset, cornerRadius: Dp = 16.dp, magnify: Float = 1f, showRim: Boolean = false): Modifier {
  val shader = specimenShader
  val palette = remember(spec) { CardPalette.of(spec) }
  val brush = remember(shader) { ShaderBrush(shader) }

  return drawBehind {
    if (size.width <= 0f || size.height <= 0f) return@drawBehind
    val tilt = tiltProvider()
    applyStaticSpecimenUniforms(shader, spec, palette, size.width, size.height, cornerRadius.toPx(), tilt)
    shader.setFloatUniform("uMagnify", magnify)
    shader.setFloatUniform("uShowRim", if (showRim) 1f else 0f)
    drawRect(brush = brush)
  }
}

private fun applyStaticSpecimenUniforms(shader: RuntimeShader, spec: CardSurfaceSpec, palette: CardPalette, widthPx: Float, heightPx: Float, cornerRadiusPx: Float, tilt: Offset) {
  shader.setFloatUniform("uSize", widthPx, heightPx)
  shader.setFloatUniform("uTilt", tilt.x, tilt.y)
  shader.setFloatUniform("uTime", 0f)
  shader.setFloatUniform("uSeed", spec.seed)
  shader.setFloatUniform("uGrain", spec.grain)
  shader.setFloatUniform("uCornerRadius", cornerRadiusPx)
  shader.setFloatUniform("uColorCount", spec.colorCount.toFloat())
  shader.setFloatUniform("uShaderMode", shaderModeIndex(spec.shader))
  shader.setFloatUniform("uFinishMode", finishModeIndex(spec.finish))
  shader.setFloatUniform("uLightCard", if (spec.useDarkInk) 1f else 0f)
  shader.setFloatUniform("uColor0", spec.color0.red, spec.color0.green, spec.color0.blue)
  shader.setFloatUniform("uColor1", spec.color1.red, spec.color1.green, spec.color1.blue)
  shader.setFloatUniform("uColor2", spec.color2.red, spec.color2.green, spec.color2.blue)
  shader.setFloatUniform("uColor3", spec.color3.red, spec.color3.green, spec.color3.blue)
  palette.applyTo(shader)
}

private fun shaderModeIndex(shader: CardShader): Float = when (shader) {
  CardShader.MESH -> 0f
  CardShader.HORIZON -> 1f
  CardShader.ORBS -> 2f
  CardShader.FLUID -> 3f
  CardShader.METALLIC -> 4f
}

private fun finishModeIndex(finish: CardFinish): Float = when (finish) {
  CardFinish.ANODIZED_GRAIN -> 0f
  CardFinish.SATIN_MATTE -> 1f
  CardFinish.BRUSHED_METAL -> 2f
  CardFinish.SUNBURST -> 3f
  CardFinish.LIQUID_GLASS -> 4f
  CardFinish.FROSTED_GLASS -> 5f
  CardFinish.FROSTED_PEARL -> 6f
  CardFinish.MICRO_WEAVE -> 7f
}
