package app.cardnest.ui.components.card

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun Modifier.cardUnifiedFaceSurface(
  state: CardShaderState,
  tiltProvider: () -> Offset,
  showStripe: Boolean = false,
  cornerRadius: Dp = 24.dp,
  liveColorsProvider: (() -> List<Color>?)? = null,
  pxScaleProvider: () -> Float = { 1f },
  printAmountProvider: () -> Float = { 1f },
  isVisibleProvider: () -> Boolean = { true },
  driftAmountProvider: () -> Float = { 1f },
): Modifier {
  val density = LocalDensity.current.density
  val shader = remember(showStripe) {
    if (!showStripe) takePrebuiltFrontUnifiedShader() else RuntimeShader(CARD_UNIFIED_FACE_AGSL)
  }

  return graphicsLayer {
    // A hidden face reads nothing that moves, so it does not redo this work every frame.
    if (size.width <= 0f || size.height <= 0f || !isVisibleProvider()) return@graphicsLayer

    state.applyCommonUniforms(
      shader = shader,
      widthPx = size.width,
      heightPx = size.height,
      cornerRadiusPx = cornerRadius.toPx(),
      tilt = tiltProvider(),
      liveColors = liveColorsProvider?.invoke(),
      pxScale = pxScaleProvider(),
      driftAmount = driftAmountProvider(),
    )

    shader.setFloatUniform("uDensity", density)
    shader.setFloatUniform("uMarkOnly", 0f)
    shader.setFloatUniform("uShowStripe", if (showStripe) 1f else 0f)
    shader.setFloatUniform("uPrintAmount", printAmountProvider().coerceIn(0f, 1f))

    renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
  }
}

// The mark to cut, already drawn: white cuts full-strength text, yellow fine text. [topLeft] is its place on the card. [inset]
// leaves out an empty border, so the patch stays clear of the card's own edge.
internal class EngravingMask(bitmap: Bitmap, topLeft: Offset, inset: Float = 0f) {
  val topLeft = topLeft + Offset(inset, inset)
  val size = Size(bitmap.width - inset * 2f, bitmap.height - inset * 2f)
  val shader = BitmapShader(bitmap, Shader.TileMode.DECAL, Shader.TileMode.DECAL).apply {
    filterMode = BitmapShader.FILTER_MODE_LINEAR
    setLocalMatrix(Matrix().apply { setTranslate(topLeft.x, topLeft.y) })
  }
}

// A second copy of the engraving program, fed a mask instead of live content. Main thread only, shared like the others.
private val maskEngravingShader by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(CARD_UNIFIED_FACE_AGSL) }

private val noMark by lazy(LazyThreadSafetyMode.NONE) { BitmapShader(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888), Shader.TileMode.DECAL, Shader.TileMode.DECAL) }

// The shared program holds on to the last mark it cut. Called when that may be a card number that is no longer shown.
internal fun forgetEngravingMask() = maskEngravingShader.setInputShader("content", noMark)

private val maskEngravingBrush by lazy(LazyThreadSafetyMode.NONE) { ShaderBrush(maskEngravingShader) }

internal fun DrawScope.drawEngravedMark(
  mark: EngravingMask,
  spec: CardSurfaceSpec,
  palette: CardPalette,
  cornerRadiusPx: Float,
  tilt: Offset,
  pxScale: Float,
  amount: Float,
  recessAlpha: Float,
  recessColor: Color,
  backShade: Float,
) {
  val clamped = amount.coerceIn(0f, 1f)
  if (clamped <= 0.001f || size.width <= 0f || size.height <= 0f) return
  val shader = maskEngravingShader
  applyStaticCardSlabUniforms(
    shader = shader,
    spec = spec,
    palette = palette,
    widthPx = size.width,
    heightPx = size.height,
    cornerRadiusPx = cornerRadiusPx,
    tilt = tilt,
    pxScale = pxScale,
    recessAlpha = recessAlpha,
    recessColor = if (recessAlpha > 0f) recessColor else Color.Black,
    backShade = backShade,
  )
  shader.setInputShader("content", mark.shader)
  shader.setFloatUniform("uDensity", density * 0.55f)
  shader.setFloatUniform("uShowStripe", 0f)
  // Leaves the card between the letters alone, so a mark coming in does not wipe out one still fading under it.
  shader.setFloatUniform("uMarkOnly", 1f)
  shader.setFloatUniform("uPrintAmount", clamped)
  drawRect(brush = maskEngravingBrush, topLeft = mark.topLeft, size = mark.size)
}

// Engraves a small mark into a still card, drawn over that card's own surface: same program, material and light, so the patch
// has no visible edge. A render effect would do it too, but each one costs the GPU half a millisecond whatever its size, and a
// page of cards has twelve.
@Composable
internal fun Modifier.engravedMark(
  mask: () -> EngravingMask?,
  spec: CardSurfaceSpec,
  tiltProvider: () -> Offset,
  cornerRadius: Dp,
  pxScaleProvider: () -> Float,
  amountProvider: () -> Float,
  recessAlphaProvider: () -> Float,
  recessColorProvider: () -> Color,
  backShadeProvider: () -> Float,
): Modifier {
  val palette = remember(spec) { CardPalette.of(spec) }

  return drawBehind {
    val amount = amountProvider().coerceIn(0f, 1f)
    if (amount <= 0.001f || size.width <= 0f || size.height <= 0f) return@drawBehind
    val mark = mask() ?: return@drawBehind
    val recessAlpha = recessAlphaProvider()
    drawEngravedMark(
      mark = mark,
      spec = spec,
      palette = palette,
      cornerRadiusPx = cornerRadius.toPx(),
      tilt = tiltProvider(),
      pxScale = pxScaleProvider(),
      amount = amount,
      recessAlpha = recessAlpha,
      recessColor = if (recessAlpha > 0f) recessColorProvider() else Color.Black,
      backShade = backShadeProvider(),
    )
  }
}
