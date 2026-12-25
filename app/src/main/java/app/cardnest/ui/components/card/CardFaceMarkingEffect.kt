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
private const val CARD_UNIFIED_FACE_AGSL = CARD_SLAB_COMMON_AGSL + """
uniform shader content;
uniform float uDensity;
uniform float uShowStripe;
uniform float uPrintAmount;

float3 applyMagneticStripe(float3 slabSrgb, SlabSample slab, float2 uv, float2 res) {
  float stripeTop = 0.098;
  float stripeBottom = 0.292;
  float pxY = 1.0 / res.y;

  float inStripe = smoothstep(stripeTop - pxY, stripeTop + pxY, uv.y)
    * (1.0 - smoothstep(stripeBottom - pxY, stripeBottom + pxY, uv.y));

  // Subtle milled recess seam directly outside the top and bottom edges of the tape.
  float topGap = stripeTop - uv.y;
  float botGap = uv.y - stripeBottom;
  float seamPx = max(1.0, 0.80 * uDensity) * pxY;
  float topLipShadow = exp(-pow(max(topGap, 0.0) / (seamPx * 1.25), 2.0)) * step(0.0, topGap) * step(topGap, seamPx * 3.8);
  float botLipCatch = exp(-pow(max(botGap, 0.0) / (seamPx * 1.2), 2.0)) * step(0.0, botGap) * step(botGap, seamPx * 3.8);

  float3 seamedSlab = slabSrgb;
  seamedSlab *= 1.0 - topLipShadow * mix(0.14, 0.08, uLightCard);
  seamedSlab += float3(botLipCatch * mix(0.060, 0.045, uLightCard));

  if (inStripe <= 0.001) {
    return seamedSlab;
  }

  float stripeU = clamp((uv.y - stripeTop) / (stripeBottom - stripeTop), 0.0, 1.0);

  // Use the card's actual spatial OKLab field (including multi-color Mesh/Orbs/Pearl gradients)
  // before harsh specular/fluted highlights, so multi-color cards flow visibly through the stripe
  // without white highlight blowout.
  float3 localLab = slab.fieldLab;

  // Refined horizontal calendared brushed-foil texture along the swipe axis + fine micro-grain.
  float trackCoarse = gnoise(float2(uv.x * 8.0 + uSeed * 3.1, uv.y * 240.0 + uSeed * 7.0)) - 0.5;
  float trackFine = gnoise(float2(uv.x * 24.0 + uSeed * 1.7, uv.y * 560.0)) - 0.5;
  float brushedTracks = trackCoarse * 0.62 + trackFine * 0.38;
  float tactileTex = brushedTracks * 0.023 + slab.grain * 0.008;

  // Gentle recessed channel depth: understated upper wall shadow + subtle lower inner edge catch.
  float innerTopWall = exp(-stripeU * 15.0);
  float innerTopCore = exp(-stripeU * 42.0);
  float innerBotEdge = exp(-(1.0 - stripeU) * 28.0);
  float recessDark = 1.0 - innerTopWall * 0.08 - innerTopCore * 0.10;

  // Flat, wide diagonal grazing reflection + subtle brushed anisotropic catch (zero center blob).
  float diag = (uv.x - 0.54 - uTilt.x * 0.50) * 0.72 + (uv.y - 0.195 - uTilt.y * 0.26) * 0.68;
  float grazingSheen = exp(-diag * diag * 2.1) * 0.58 + exp(-(diag - 0.12) * (diag - 0.12) * 7.5) * 0.26;
  float fiberDelta = diag + 0.06;
  float fiberSheen = exp(-(fiberDelta * fiberDelta) * 14.0) * (0.5 + brushedTracks * 1.15);

  // Spatial OKLab Tonal Satin for dark cards: deepens L while preserving rich local hue/chroma.
  float darkTonalL = clamp(localLab.x * 0.54 + 0.02, 0.15, 0.34);
  float2 darkTonalAB = localLab.yz * 0.82;
  float3 darkTonalBase = linearToSrgb(max(oklabToLinear(float3(darkTonalL, darkTonalAB)), float3(0.0)));
  float3 darkSheenTint = mix(float3(1.0), darkTonalBase / max(max(darkTonalBase.r, max(darkTonalBase.g, darkTonalBase.b)), 0.001), 0.35);
  float3 darkTonal = darkTonalBase * (0.94 + 0.08 * slab.dome) * recessDark
    + darkSheenTint * (0.056 * grazingSheen + 0.018 * fiberSheen)
    + float3(tactileTex * 0.88)
    + float3(innerBotEdge * 0.026);

  // Spatial OKLab Tonal Satin for light cards: compresses L into a distinct metallic ribbon while
  // slightly enriching pastel/iridescent chroma (e.g. Porcelain Pearl, Lavender Pearl).
  float lightTonalL = clamp(localLab.x * 0.78 - 0.04, 0.54, 0.73);
  float2 lightTonalAB = localLab.yz * 1.12;
  float lightLen = length(lightTonalAB);
  if (lightLen > 0.095) {
    lightTonalAB *= 0.095 / lightLen;
  }
  float3 lightTonalBase = linearToSrgb(max(oklabToLinear(float3(lightTonalL, lightTonalAB)), float3(0.0)));
  float lightRecess = 1.0 - innerTopWall * 0.06 - innerTopCore * 0.07;
  float3 lightTonal = lightTonalBase * (0.95 + 0.07 * slab.dome) * lightRecess
    + float3(0.068 * grazingSheen + 0.022 * fiberSheen)
    + float3(tactileTex)
    + float3(innerBotEdge * 0.034);

  float3 stripeColor = mix(darkTonal, lightTonal, uLightCard);

  if (slab.crystalCoat > 0.001) {
    stripeColor += float3(slab.crystalCoat * 0.10);
  }

  return mix(seamedSlab, clamp(stripeColor, 0.0, 1.0), inStripe);
}

float3 networkFloor(float3 slabRgb, float3 textRgb) {
  float3 slab = srgbToLinear(clamp(slabRgb, 0.0, 1.0));
  float3 ink = srgbToLinear(clamp(textRgb, 0.0, 1.0));
  float3 weights = float3(0.2126, 0.7152, 0.0722);
  float ys = dot(slab, weights);
  float yt = dot(ink, weights);
  float delta = yt - ys;

  if (abs(delta) < 0.0001) return textRgb;

  float textRatio = (max(ys, yt) + 0.05) / (min(ys, yt) + 0.05);
  float ratio = min(pow(textRatio, 0.90), max(3.60, pow(textRatio, 0.77)));
  float targetY = delta > 0.0
    ? (ys + 0.05) * ratio - 0.05
    : (ys + 0.05) / ratio - 0.05;

  float amount = clamp((targetY - ys) / delta, 0.0, 1.0);
  return linearToSrgb(mix(slab, ink, amount));
}

half4 main(float2 fragCoord) {
  SlabSample slab = evalCardSlab(fragCoord);
  float3 slabSrgb = linearToSrgb(slab.linearRgb);

  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;

  if (uShowStripe > 0.5) {
    slabSrgb = applyMagneticStripe(slabSrgb, slab, uv, res);
  }

  float printAmt = clamp(uPrintAmount, 0.0, 1.0);

  float3 combined = slabSrgb;
  if (printAmt > 0.001) {
    half4 src = content.eval(fragCoord);
    float cov = float(src.a);
    // Premultiplied RGB selects marking mode: white (tone >= 0.5) = primary text/numerals,
    // black (tone < 0.5) = network mark sharing the text's engraved material at calibrated local contrast.
    float tone = (cov > 0.002) ? clamp(float(src.r) / cov, 0.0, 1.0) : 1.0;
    // Yellow (blue channel empty) = a preset name on a thumbnail. Its strokes are barely wider than the cut's own shading,
    // which would fill them with gray, so on dark cards it gets a flat bright floor instead.
    float fineName = (cov > 0.002) ? clamp(tone - float(src.b) / cov, 0.0, 1.0) : 0.0;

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
        float3 darkInk = clamp(floorLit * floorShade, 0.0, 1.0);
        if (tone < 0.5) {
          darkInk = networkFloor(slabSrgb, darkInk);
        }

        darkInk = mix(darkInk, float3(0.955, 0.965, 0.985), fineName);
        darkResult = mix(mix(shadedDarkSlab, slabSrgb, fineName), darkInk, cov);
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

      // Slate ink looks washed out on a saturated card, so there the ink becomes a deep shade of the card.
      // One shade for the whole card: following the field would change ink color from digit to digit.
      float2 cardTint = linearToOklab(srgbToLinear(mix(uColor0, uColor1, 0.5))).yz;
      float cardChroma = length(cardTint);
      float inkTint = smoothstep(0.060, 0.100, cardChroma);
      float2 inkHue = cardTint / max(cardChroma, 1e-4) * 0.062;
      float3 tintedDeep = linearToSrgb(max(oklabToLinear(float3(0.250, inkHue)), float3(0.0)));
      float3 tintedSheen = linearToSrgb(max(oklabToLinear(float3(0.385, inkHue * 1.25)), float3(0.0)));
      float3 inkDeep = mix(float3(0.15, 0.17, 0.23), tintedDeep, inkTint);
      float3 inkSheen = mix(float3(0.32, 0.36, 0.46), tintedSheen, inkTint);
      float3 inkLip = mix(float3(0.50, 0.55, 0.66), mix(tintedSheen, slabSrgb, 0.35), inkTint);

      float3 lightFloor = mix(inkDeep, inkSheen, floorSheen) + float3(slab.grain * 0.035);
      float3 textCarved = lightFloor * (1.0 - clamp(topWall * 0.58 + leftWall * 0.22, 0.0, 0.72));
      textCarved = mix(textCarved, inkLip, botWall * 0.40);

      float3 lightInk = clamp(textCarved, 0.0, 1.0);
      if (tone < 0.5) {
        lightInk = networkFloor(slabSrgb, lightInk);
      }

      lightResult = mix(slabSrgb, lightInk, cov);
    }

    float3 engraved = mix(darkResult, lightResult, uLightCard);
    if (slab.crystalCoat > 0.001 && cov > 0.002) {
      engraved += float3(slab.crystalCoat * 0.22 * cov);
    }
    combined = mix(slabSrgb, engraved, printAmt);
  }

  float3 finalSrgb = clamp(combined + float3(slab.rimGlow), 0.0, 1.0);
  if (uRecessAlpha > 0.001) {
    finalSrgb = mix(finalSrgb, uRecessColor, clamp(uRecessAlpha, 0.0, 1.0));
  }
  if (uBackShade > 0.001) {
    finalSrgb *= (1.0 - clamp(uBackShade, 0.0, 1.0));
  }
  return half4(half3(finalSrgb * slab.coverage), half(slab.coverage));
}
"""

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
  val shader = remember { RuntimeShader(CARD_UNIFIED_FACE_AGSL) }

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
    shader.setFloatUniform("uShowStripe", if (showStripe) 1f else 0f)
    shader.setFloatUniform("uPrintAmount", printAmountProvider().coerceIn(0f, 1f))

    renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
  }
}

// Shared like staticSurfaceShader: each RenderEffect keeps its own copy of the uniforms.
// A card with nothing to engrave right now draws the plain surface instead, which is far cheaper. Both come from the same
// slab code, so changing over does not show. The content must hide itself while the amount is 0.
private val staticFaceShader by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(CARD_UNIFIED_FACE_AGSL) }

@Composable
internal fun Modifier.staticCardUnifiedFaceSurface(
  spec: CardSurfaceSpec,
  tiltProvider: () -> Offset,
  cornerRadius: Dp = 11.5.dp,
  pxScaleProvider: () -> Float = { 1f },
  printAmountProvider: () -> Float = { 1f },
  recessAlphaProvider: () -> Float = { 0f },
  recessColorProvider: () -> Color = { Color.Black },
  backShadeProvider: () -> Float = { 0f },
): Modifier {
  val density = LocalDensity.current.density
  val shader = staticFaceShader

  return graphicsLayer {
    if (size.width <= 0f || size.height <= 0f) return@graphicsLayer

    val printAmount = printAmountProvider().coerceIn(0f, 1f)
    if (printAmount <= 0.001f) {
      renderEffect = null
      return@graphicsLayer
    }

    val recessAlpha = recessAlphaProvider()
    applyStaticCardSlabUniforms(
      shader = shader,
      spec = spec,
      widthPx = size.width,
      heightPx = size.height,
      cornerRadiusPx = cornerRadius.toPx(),
      tilt = tiltProvider(),
      pxScale = pxScaleProvider(),
      recessAlpha = recessAlpha,
      recessColor = if (recessAlpha > 0f) recessColorProvider() else Color.Black,
      backShade = backShadeProvider(),
    )

    shader.setFloatUniform("uDensity", density * 0.55f)
    shader.setFloatUniform("uShowStripe", 0f)
    shader.setFloatUniform("uPrintAmount", printAmount)

    renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
  }.then(
    Modifier.staticCardShaderSurface(
      spec = spec,
      tiltProvider = tiltProvider,
      cornerRadius = cornerRadius,
      pxScaleProvider = pxScaleProvider,
      recessAlphaProvider = recessAlphaProvider,
      recessColorProvider = recessColorProvider,
      backShadeProvider = backShadeProvider,
      isVisibleProvider = { printAmountProvider() <= 0.001f },
    ),
  )
}
