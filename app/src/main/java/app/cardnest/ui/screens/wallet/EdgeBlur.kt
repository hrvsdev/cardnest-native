package app.cardnest.ui.screens.wallet

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp

// One direction of a soft blur that starts at nothing and grows down the page. Android's own blur is the same strength everywhere.
// The second direction also blends in a color, which is nearly all there before the blur is.
private const val EDGE_BLUR_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float2 uStep;
uniform float uReach;
uniform float uTint;
layout(color) uniform half4 uColor;

half4 main(float2 p) {
  float t = p.y / uSize.y;
  float reach = uReach * smoothstep(0.18, 1.0, t);
  half tint = half(uTint * smoothstep(0.1, 0.9, t));
  if (reach < 0.5) return mix(content.eval(p), uColor, tint);
  // The samples lie a few pixels apart at the bottom. Shifted a little differently at every pixel, they cannot line up into a grid.
  float shift = fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))) - 0.5;
  half4 sum = half4(0.0);
  float total = 0.0;
  for (int i = -16; i <= 16; i++) {
    float k = (float(i) + shift) / 16.0;
    float weight = exp(-4.0 * k * k);
    float2 at = clamp(p + uStep * k * reach, float2(0.5), uSize - 0.5);
    sum += content.eval(at) * half(weight);
    total += weight;
  }
  half4 soft = sum / half(total);
  return mix(soft, uColor, tint);
}
"""

/**
 * Shows the lower edge of [backdrop] again, blurred more and more towards the bottom and sinking into [tint], by [tintAmount] at the
 * most. Must be as wide as the backdrop and sit on its bottom edge, [backdropHeight] pixels down. [onEachFrame] reads whatever moves in the backdrop, as a layer
 * drawn twice only reports its changes once.
 */
@Composable
internal fun Modifier.edgeBlur(backdrop: GraphicsLayer, backdropHeight: Float, reach: Dp, tint: () -> Color, tintAmount: () -> Float, onEachFrame: () -> Unit): Modifier {
  val across = remember { RuntimeShader(EDGE_BLUR_AGSL) }
  val down = remember { RuntimeShader(EDGE_BLUR_AGSL) }

  return graphicsLayer {
    if (size.width <= 0f || size.height <= 0f) return@graphicsLayer
    onEachFrame()

    for (shader in arrayOf(across, down)) {
      shader.setFloatUniform("uSize", size.width, size.height)
      shader.setFloatUniform("uReach", reach.toPx())
    }
    across.setFloatUniform("uStep", 1f, 0f)
    across.setFloatUniform("uTint", 0f)
    down.setFloatUniform("uStep", 0f, 1f)
    down.setFloatUniform("uTint", tintAmount())
    down.setColorUniform("uColor", tint().toArgb())
    clip = true
    renderEffect = RenderEffect.createChainEffect(
      RenderEffect.createRuntimeShaderEffect(down, "content"),
      RenderEffect.createRuntimeShaderEffect(across, "content"),
    ).asComposeRenderEffect()
  }.drawBehind {
    // Given from outside, as nothing would draw this again when only the backdrop's own size changes.
    translate(top = size.height - backdropHeight) { drawLayer(backdrop) }
  }
}
