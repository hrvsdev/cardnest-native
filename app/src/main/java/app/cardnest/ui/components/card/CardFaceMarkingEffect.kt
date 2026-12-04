package app.cardnest.ui.components.card

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.intellij.lang.annotations.Language

@Language("AGSL")
private const val CARD_UNIFIED_FRONT_AGSL = CARD_SLAB_COMMON_AGSL + """
uniform shader content;
uniform float uDensity;

half4 main(float2 fragCoord) {
  SlabSample slab = evalCardSlab(fragCoord);
  float3 slabSrgb = linearToSrgb(slab.linearRgb);

  float cov = float(content.eval(fragCoord).a);
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;

  // Continuous 3D height field H = 1.0 on card slab, H = 0.0 inside laser-cut marking.
  // Central differences compute the true surface normal across the 1-pixel cut edge.
  float eps = max(1.0, 0.45 * uDensity);
  float aL = float(content.eval(fragCoord - float2(eps, 0.0)).a);
  float aR = float(content.eval(fragCoord + float2(eps, 0.0)).a);
  float aU = float(content.eval(fragCoord - float2(0.0, eps)).a);
  float aD = float(content.eval(fragCoord + float2(0.0, eps)).a);

  float gx = (aL - aR) * 0.5; // dH/dx since H = 1 - a
  float gy = (aU - aD) * 0.5; // dH/dy since H = 1 - a
  float gradMag = length(float2(gx, gy));

  // Real 3D studio light vector driven live by phone tilt
  float3 lightDir = normalize(float3(-0.22 + uTilt.x * 0.65, -0.52 + uTilt.y * 0.55, 0.82));
  float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));

  float3 darkResult = slabSrgb;
  if (uLightCard < 0.999) {
    // 3D normal on the machined groove edge (flat (0,0,1) everywhere away from cut edges)
    float3 grooveN = normalize(float3(-gx * 2.1, -gy * 2.1, 1.0));
    float flatNdotL = max(lightDir.z, 0.001);
    float relDiffuse = max(dot(grooveN, lightDir), 0.0) / flatNdotL;
    float edgeMask = smoothstep(0.05, 0.42, gradMag);

    // Subtle specular gleam on the lower machined lip where the dark slab tilts toward light
    float rimSpec = pow(max(dot(grooveN, halfVec), 0.0), 26.0) * edgeMask;

    // Bend the dark slab's own lighting right at the microscopic laser cut lip:
    // top lip shadows down into the cut (recessed cue); bottom lip catches a hairline specular gleam.
    float3 shadedDarkSlab = slabSrgb * mix(1.0, clamp(relDiffuse, 0.58, 1.12), edgeMask * 0.82)
      + float3(rimSpec * 0.24) * (1.0 - cov);

    if (cov > 0.002) {
      // Exposed micro-blasted satin titanium/silver floor inside the laser-cut channel:
      // crisp high contrast, zero 2012 3-band bevel stripes, synced to slab beam & brush grain.
      float broadLobe = exp(-5.5 * slab.beamCoord * slab.beamCoord);
      float3 metalBase = mix(float3(0.80, 0.83, 0.88), max(uColor2, float3(0.55)), 0.08);
      float3 floorLit = metalBase * (0.94 + 0.08 * slab.dome + 0.09 * broadLobe)
        + float3(slab.brush * 0.032 + slab.grain * 0.024);

      // Whisper-quiet upper groove self-shadowing strictly at the cut boundary (never a black bar)
      float floorShade = mix(1.0, clamp(relDiffuse, 0.80, 1.06), edgeMask * 0.70);
      float3 darkEngraved = floorLit * floorShade;

      darkResult = mix(shadedDarkSlab, darkEngraved, cov);
    } else {
      darkResult = shadedDarkSlab;
    }
  }

  float3 lightResult = slabSrgb;
  if (uLightCard > 0.001 && cov > 0.002) {
    // Restored grounded Light Engraved look (zero whitish outer halo, sculpted mineral charcoal)
    float stepPx = max(1.0, 0.50 * uDensity);
    float aUp = float(content.eval(fragCoord - float2(0.0, stepPx)).a);
    float aDown = float(content.eval(fragCoord + float2(0.0, stepPx)).a);
    float aLeft = float(content.eval(fragCoord - float2(stepPx * 0.8, 0.0)).a);
    float aRight = float(content.eval(fragCoord + float2(stepPx * 0.8, 0.0)).a);

    float rawTop = clamp((cov - aUp) * 1.75, 0.0, 1.0);
    float rawBot = clamp((cov - aDown) * 1.65, 0.0, 1.0);
    float rawLeft = clamp((cov - aLeft) * 1.10, 0.0, 1.0);
    float rawRight = clamp((cov - aRight) * 1.10, 0.0, 1.0);

    // Attenuate overlapping walls on thin strokes so contactless arcs and expiry stay clean
    float topWall = max(0.0, rawTop - rawBot * 0.60);
    float botWall = max(0.0, rawBot - rawTop * 0.60);
    float leftWall = max(0.0, rawLeft - rawRight * 0.60);

    float2 c = uv - float2(0.46 + uTilt.x * 0.42, 0.38 + uTilt.y * 0.30);
    float dPrimary = c.x * 0.78 + c.y * 0.62;
    float dSecondary = c.x * 0.42 - c.y * 0.90 + 0.16;
    float floorSheen = clamp(
      exp(-dPrimary * dPrimary * 7.5) * 0.55 +
      exp(-(dPrimary - 0.05) * (dPrimary - 0.05) * 44.0) * 0.45 +
      exp(-dSecondary * dSecondary * 14.0) * 0.35,
      0.0,
      1.0
    );

    float3 lightFloor = mix(float3(0.15, 0.17, 0.23), float3(0.32, 0.36, 0.46), floorSheen) + float3(slab.grain * 0.035);
    float3 lightCarved = lightFloor * (1.0 - clamp(topWall * 0.58 + leftWall * 0.22, 0.0, 0.72));
    lightCarved = mix(lightCarved, float3(0.50, 0.55, 0.66), botWall * 0.40);

    lightResult = mix(slabSrgb, lightCarved, cov);
  }

  float3 combined = mix(darkResult, lightResult, uLightCard);
  if (slab.crystalCoat > 0.001 && cov > 0.002) {
    combined += float3(slab.crystalCoat * 0.22 * cov);
  }

  float3 finalSrgb = clamp(combined + float3(slab.rimGlow), 0.0, 1.0);
  return half4(half3(finalSrgb), 1.0);
}
"""

@Composable
internal fun Modifier.cardUnifiedFrontSurface(state: CardShaderState, tiltProvider: () -> Offset, cornerRadius: Dp = 24.dp, liveColorsProvider: (() -> List<Color>?)? = null): Modifier {
  val density = LocalDensity.current.density
  val shader = remember { RuntimeShader(CARD_UNIFIED_FRONT_AGSL) }

  return graphicsLayer {
    if (size.width <= 0f || size.height <= 0f) return@graphicsLayer

    state.applyCommonUniforms(
      shader = shader,
      widthPx = size.width,
      heightPx = size.height,
      cornerRadiusPx = cornerRadius.toPx(),
      tilt = tiltProvider(),
      liveColors = liveColorsProvider?.invoke(),
    )

    shader.setFloatUniform("uDensity", density)

    renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
  }
}
