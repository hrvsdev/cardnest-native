package app.cardnest.ui.components.card

import org.intellij.lang.annotations.Language

// The phone compiles each program the first time it is drawn, and the time grows with every copy of the colour field it
// has to inline. Repeated samples are loops here on purpose: unrolling them takes this from 0.2 to over 1 second.

@Language("AGSL")
private const val NORMAL = """float2 safeNormalize(float2 v, float2 fallback) {
  float len = length(v);
  return len > 1e-5 ? v / len : fallback;
}

"""

@Language("AGSL")
private const val HUE = """float3 mixOklab(float3 a, float3 b, float t) {
  t = clamp(t, 0.0, 1.0);
  float3 m = mix(a, b, t);
  float ca = length(a.yz);
  float cb = length(b.yz);
  float chromaGate = smoothstep(0.012, 0.045, min(ca, cb));
  if (chromaGate > 0.001) {
    float ha = atan(a.z, a.y);
    float hb = atan(b.z, b.y);
    float dh = hb - ha;
    dh -= 6.2831853 * floor((dh + 3.14159265) / 6.2831853);
    float arcWeight = chromaGate * (1.0 - smoothstep(2.65, 3.12, abs(dh))) * 0.72;
    float cTarget = mix(ca, cb, t);
    float h = ha + dh * t;
    float3 arcLab = float3(m.x, cTarget * cos(h), cTarget * sin(h));
    return mix(m, arcLab, arcWeight);
  }
  return m;
}

"""

@Language("AGSL")
private const val ROTATION = """float3 mixOklab(float3 a, float3 b, float t) {
  if (t <= 0.0) return a;
  if (t >= 1.0) return b;
  float3 m = mix(a, b, t);
  float ca = length(a.yz);
  float cb = length(b.yz);
  float chromaGate = smoothstep(0.012, 0.045, min(ca, cb));
  if (chromaGate > 0.001) {
    // Compute the shortest relative angle directly. The chroma gate
    // guarantees that the rotation starts at a nonzero radius.
    float dh = atan(a.y * b.z - a.z * b.y, dot(a.yz,b.yz));
    float arcWeight = chromaGate * (1.0 - smoothstep(2.65, 3.12, abs(dh))) * 0.72;
    float cTarget = mix(ca, cb, t);
    float h = dh * t;
    float2 rotated = a.yz * cos(h) + float2(-a.z, a.y) * sin(h);
    float3 arcLab = float3(m.x, rotated * (cTarget / ca));
    return mix(m, arcLab, arcWeight);
  }
  return m;
}

"""

@Language("AGSL")
private const val PRE_BRUSH = """struct SlabSample {
  float3 linearRgb;
  float3 fieldLab;
  float beamCoord;
  float dome;
  float brush;
  float grain;
  float rimGlow;
  float coverage;
  float crystalCoat;
  float pearlWeight;
};

SlabSample evalCardSlab(float2 fragCoord, bool needsInkBrush) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;
  float2 rawUv = uv;
  float aspect = res.x / res.y;

  float anodizedW = finishWeight(0.0);
  float matteW = finishWeight(1.0);
  float brushedW = finishWeight(2.0);
  float sunburstW = finishWeight(3.0);
  float crystalW = finishWeight(4.0);
  float frostedW = finishWeight(5.0);
  float pearlW = finishWeight(6.0);
  float weaveW = finishWeight(7.0);

  float3 o0 = uLabA;
  float3 o1 = uLabB;
  float3 o2 = uLabC;
  float3 o3 = uLabD;

  float2 tiltShift = uTilt * 0.09;
  bool diffuse = frostedW > 0.04;
  float r = 0.036 * frostedW;
  float3 lab = float3(0.0);
  // One copy of the field even with four extra diffusion samples.
  float3 taps = float3(0.0);
  for (int i = 0; i < 5; ++i) {
    float2 offset = i < 3 ? float2(r, r * 0.65) : float2(-r * 0.85, r * 0.78);
    float2 pos = i == 0 ? uv : clamp(uv + ((i == 1 || i == 3) ? offset : -offset), float2(0.0), float2(1.0));
    float3 value = evalShaderMorphed(pos, aspect, o0, o1, o2, o3, tiltShift);
    if (i == 0) lab = value; else taps += value;
    if (!diffuse) break;
  }
  if (diffuse) lab = mix(lab, lab * 0.24 + taps * 0.19, frostedW);

  // 6. Pearl: untouched 02406ac mother-of-pearl iridescence.
  if (pearlW > 0.005) {
    float theta = (rawUv.x - 0.5) * 1.45 + (rawUv.y - 0.5) * 0.95 + uTilt.x * 0.72 + uTilt.y * 0.48;
    float film = theta * 3.6 + uSeed * 1.4;
    float fresnelBand = 0.5 + 0.5 * cos(theta * 2.1);
    float2 iridShift = float2(cos(film), sin(film + 0.65)) * (0.030 * (0.55 + 0.45 * fresnelBand));
    lab.y += iridShift.x * pearlW;
    lab.z += iridShift.y * pearlW;
    // The cap fades with the pearl. Left whole to the end, it let go all at once and the bright parts of the card jumped.
    lab.x = mix(lab.x, clamp(lab.x + fresnelBand * 0.038, 0.04, 0.96), pearlW);
  }

  float3 rgb = linearToSrgb(max(oklabToLinear(lab), float3(0.0)));
  float maxRgb = max(rgb.r, max(rgb.g, rgb.b));
  float3 albedoTint = mix(float3(1.0), rgb / max(maxRgb, 0.08), 0.44);

  float2 lightCenter = float2(0.28 + uTilt.x * 0.34, 0.24 + uTilt.y * 0.28);
  float distToLight = length((rawUv - lightCenter) * float2(1.4, 1.0));
  float dome = exp(-distToLight * distToLight * 2.4);
  float softDiffuse = exp(-distToLight * distToLight * 0.65);
  float specPower =
    anodizedW * 0.105 +
    matteW * 0.015 +
    brushedW * 0.082 +
    sunburstW * 0.072 +
    crystalW * 0.105 +
    frostedW * 0.068 +
    pearlW * 0.115 +
    weaveW * 0.075;
  rgb += float3(dome * specPower + softDiffuse * 0.062 * matteW);

  // Card-anchored directional brushed grain (shared with exposed-metal markings).
"""

@Language("AGSL")
private const val CONDITIONAL_BRUSH = """  float hair = 0.0;
  if (brushedW > 0.005 || needsInkBrush) {
    float hairA = gnoise(float2(rawUv.x * 14.0 + uSeed * 5.0, rawUv.y * 260.0 + uSeed * 17.0));
    float hairB = gnoise(float2(rawUv.x * 32.0, rawUv.y * 520.0));
    hair = (hairA * 0.62 + hairB * 0.38 - 0.5);
  }

"""

@Language("AGSL")
private const val POST_BRUSH = """  float2 bc = rawUv - float2(0.5 + uTilt.x * 0.24, 0.5 + uTilt.y * 0.17);
  float beamCoord = bc.x * 0.85 + bc.y * 0.53;

  // 2. Brushed Metal: crisp horizontal striations + bold metallic anisotropic sheen.
  if (brushedW > 0.005) {
    float anisoBeam = exp(-beamCoord * beamCoord * 22.0) * mix(0.115, 0.088, uLightCard)
      + exp(-(beamCoord - 0.22) * (beamCoord - 0.22) * 44.0) * mix(0.048, 0.036, uLightCard);
    rgb += albedoTint * ((hair * 0.068 + anisoBeam * (0.86 + hair * 0.48)) * brushedW);
  }

  // 3. Sunburst: refined radial watch-dial micro-brushing with smooth rotating butterfly sheen.
  if (sunburstW > 0.005) {
    float2 sp = float2((rawUv.x - 0.5) * aspect, rawUv.y - 0.5);
    float radius = length(sp);
    float centerSmooth = smoothstep(0.0, 0.14, radius);
    float angle = (radius > 1e-5) ? atan(sp.y, sp.x) : 0.0;
    float lightAngle = 0.68 + uTilt.x * 1.15 - uTilt.y * 0.72;

    float cos2 = cos(2.0 * (angle - lightAngle));
    float sunBeam = pow(max(0.5 + 0.5 * cos2, 1e-6), 2.8);
    float sunSub = pow(max(0.5 + 0.5 * cos(2.0 * (angle - lightAngle - 0.36)), 1e-6), 6.0);
    float sunShadow = pow(max(0.5 - 0.5 * cos2, 1e-6), 2.0);

    float2 unitDir = sp / max(radius, 0.012);
    float rayA = gnoise(unitDir * 64.0 + float2(uSeed * 7.0, 3.0));
    float rayB = gnoise(unitDir * 140.0 + float2(11.0, uSeed * 13.0));
    float radialHair = (rayA * 0.58 + rayB * 0.42 - 0.5) * centerSmooth;

    rgb *= (1.0 - sunShadow * mix(0.115, 0.055, uLightCard) * centerSmooth * sunburstW);
    float sunGlow = (sunBeam * mix(0.105, 0.055, uLightCard)
      + sunSub * mix(0.038, 0.020, uLightCard)
      + radialHair * (0.048 + sunBeam * 0.045)) * centerSmooth;
    rgb += mix(float3(1.0), albedoTint, 0.58) * (sunGlow * sunburstW);
  }

  // 4. Crystal (Liquid Glass): organic curved clearcoat sheen + crisp deep clarity (zero straight fake stripes).
  float crystalCoat = 0.0;
  if (crystalW > 0.005) {
    float2 cc = rawUv - float2(0.46 + uTilt.x * 0.34, 0.42 + uTilt.y * 0.26);
    float curve = (rawUv.x - 0.5) * (rawUv.x - 0.5) * 0.22 - (rawUv.y - 0.5) * (rawUv.y - 0.5) * 0.14;
    float d1 = cc.x * 0.72 + cc.y * 0.69 + curve;
    float broadGlare = exp(-d1 * d1 * 15.0) * mix(0.095, 0.068, uLightCard);
    float softGlint = exp(-(d1 + 0.14) * (d1 + 0.14) * 58.0) * mix(0.055, 0.036, uLightCard);
    float lowerEdgeGlow = smoothstep(0.60, 1.0, rawUv.y) * mix(0.032, 0.018, uLightCard);
    crystalCoat = (broadGlare + softGlint) * crystalW;
    float3 glassRefl = mix(float3(0.96, 0.985, 1.0), albedoTint, 0.28);
    rgb *= (1.0 - mix(0.032, 0.012, uLightCard) * crystalW);
    rgb += glassRefl * crystalCoat + albedoTint * (lowerEdgeGlow * crystalW);
  }

  // 5. Frosted Glass surface: fine acid-etched silica micro-frost + soft uniform translucency (no wide white frame).
  float2 centered = (rawUv - 0.5) * 2.0;
  if (frostedW > 0.005) {
    float frostCell = hash21(floor(fragCoord * 0.95) + float2(uSeed * 29.0, 17.0)) - 0.5;
    float frostSparkle = smoothstep(0.34, 0.50, frostCell) * (0.25 + 0.75 * dome) * mix(0.048, 0.034, uLightCard);
    float frostVeil = mix(0.032, 0.016, uLightCard) * frostedW;
    rgb = mix(rgb, mix(rgb, float3(0.95, 0.975, 1.0), 0.11), frostedW * mix(0.42, 0.22, uLightCard));
    rgb += float3(0.94, 0.97, 1.0) * (frostVeil + (frostSparkle + frostCell * 0.042) * frostedW);
  }

  // 7. Micro-Weave: crisp diagonal carbon/twill facets catching tilt light per perpendicular fiber.
  if (weaveW > 0.005) {
    float2 wp = fragCoord / 4.8;
    float2 rotWp = float2(wp.x * 0.7071 - wp.y * 0.7071, wp.x * 0.7071 + wp.y * 0.7071);
    float2 cell = floor(rotWp);
    float2 local = fract(rotWp);
    float checker = mod(cell.x + cell.y, 2.0);

    float warpCurve = sin(local.x * 3.14159265);
    float weftCurve = sin(local.y * 3.14159265);
    float strand = mix(warpCurve, weftCurve, checker);
    float tiltFacet = mix(0.5 + uTilt.x * 0.52, 0.5 - uTilt.x * 0.52, checker);
    float weaveShade = ((strand - 0.56) * 0.068 + (tiltFacet - 0.5) * strand * 0.058) * weaveW;
    rgb += albedoTint * weaveShade;
  }

  // 0. Anodized bead-blasted micro-sparkle (distinct from velvety Satin Matte).
  float micro = hash21(fragCoord + float2(uSeed * 37.0, 11.0)) - 0.5;
  if (anodizedW > 0.005) {
    float sparkleCell = hash21(floor(fragCoord * 0.75) + float2(uSeed * 19.0, 5.0));
    float sparkle = smoothstep(0.94, 1.0, sparkleCell) * (0.35 + 0.65 * dome) * mix(0.085, 0.045, uLightCard);
    rgb += albedoTint * (sparkle * anodizedW);
  }

  float grainAmp =
    anodizedW * (0.036 + 0.022 * uGrain) +
    matteW * 0.009 +
    brushedW * 0.008 +
    sunburstW * 0.008 +
    crystalW * 0.0 +
    frostedW * 0.028 +
    pearlW * 0.018 +
    weaveW * 0.008;
  rgb += float3(micro * grainAmp);

  float vignette = 1.0 - dot(centered, centered) * (0.058 + matteW * 0.012 + weaveW * 0.020 - crystalW * 0.018 - frostedW * 0.014);
  // Darkening a pastel toward its corners only makes it muddy.
  rgb *= mix(vignette, 1.0, uLightCard * 0.85);

  // Single analytic SDF silhouette (1px inset apron for clean filtering) + single interior machined rim (1..2px inside edge).
  float pxScale = max(uPxScale, 0.15);
  float inset = 1.0 / pxScale;
  float2 pEdge = fragCoord - res * 0.5;
  float rCorner = max(0.0, min(uCornerRadius, min(res.x, res.y) * 0.5) - inset);
  float2 qEdge = abs(pEdge) - (res * 0.5 - float2(inset)) + float2(rCorner);
  float dEdge = min(max(qEdge.x, qEdge.y), 0.0) + length(max(qEdge, float2(0.0))) - rCorner;
  float sEdge = -dEdge * pxScale;
  float cov = clamp(sEdge + 0.5, 0.0, 1.0);

  float2 edgeNormal = (qEdge.x > 0.0 && qEdge.y > 0.0)
    ? safeNormalize(qEdge, float2(0.7071, 0.7071))
    : (qEdge.x > qEdge.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
  edgeNormal *= float2(pEdge.x < 0.0 ? -1.0 : 1.0, pEdge.y < 0.0 ? -1.0 : 1.0);
  float2 lightDir2 = safeNormalize(lightCenter - float2(0.5), float2(-0.7071, -0.7071));
  float facing = clamp(dot(edgeNormal, lightDir2) * 0.5 + 0.5, 0.0, 1.0);
  float rimScale = 1.0 - matteW * 0.35 + crystalW * 0.28 + frostedW * 0.14 + pearlW * 0.12;
  float rimBand = smoothstep(0.45, 1.25, sEdge) * (1.0 - smoothstep(1.75, 2.85, sEdge));
  // A light card also catches light off the table along its lower edge. Without it the edge sinks into the card's own shade.
  float tableSheen = 0.055 * uLightCard * max(edgeNormal.y, 0.0);
  float rimGlow = rimBand * mix(0.015 + tableSheen, mix(0.13, 0.085, uLightCard), facing * facing) * rimScale;

  float3 linearSlab = applyDarkSlabShoulder(srgbToLinear(clamp(rgb, 0.0, 1.0)));

  SlabSample result;
  result.linearRgb = linearSlab;
  result.fieldLab = lab;
  result.beamCoord = beamCoord;
  result.dome = dome;
  result.brush = hair;
  result.grain = micro;
  result.rimGlow = rimGlow;
  result.coverage = cov;
  result.crystalCoat = crystalCoat;
  result.pearlWeight = pearlW;
  return result;
}

"""

@Language("AGSL")
private const val BASE = """
uniform float2 uSize;
uniform float2 uTilt;
uniform float uTime;
uniform float uSeed;
uniform float2 uMetalLight;
uniform float uGrain;
uniform float uCornerRadius;
uniform float uColorCount;
uniform float uPrevShader;
uniform float uShaderMode;
uniform float uShaderMorph;
uniform float uPrevFinish;
uniform float uFinishMode;
uniform float uFinishMorph;
uniform float uLightCard;
uniform float uPxScale;
uniform float uRecessAlpha;
uniform float3 uRecessColor;
uniform float uBackShade;
uniform float3 uColor0;
uniform float3 uColor1;
uniform float3 uColor2;
uniform float3 uColor3;

float3 srgbToLinear(float3 c) {
  return pow(max(c, float3(1e-6)), float3(2.2));
}

float3 linearToSrgb(float3 c) {
  return pow(max(c, float3(1e-6)), float3(1.0 / 2.2));
}

"""

@Language("AGSL")
private const val INK_LAB = """float3 linearToOklab(float3 c) {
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

"""

@Language("AGSL")
private const val COLOR_AND_NOISE = """float3 oklabToLinear(float3 lab) {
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

float hash21(float2 p) {
  p = fract(p * float2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float2 hash22(float2 p) {
  float h = hash21(p) * 6.2831853;
  return float2(cos(h), sin(h));
}

float gnoise(float2 p) {
  float2 i = floor(p);
  float2 f = fract(p);
  float2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);

  float a = dot(hash22(i + float2(0.0, 0.0)), f - float2(0.0, 0.0));
  float b = dot(hash22(i + float2(1.0, 0.0)), f - float2(1.0, 0.0));
  float c = dot(hash22(i + float2(0.0, 1.0)), f - float2(0.0, 1.0));
  float d = dot(hash22(i + float2(1.0, 1.0)), f - float2(1.0, 1.0));

  return mix(mix(a, b, u.x), mix(c, d, u.x), u.y) * 0.5 + 0.5;
}

"""

@Language("AGSL")
private const val BOX = """float sdRoundedBox(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + float2(r);
  return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}

"""

@Language("AGSL")
private const val FIELD = """uniform float3 uLabA;
uniform float3 uLabB;
uniform float3 uLabC;
uniform float3 uLabD;
uniform float3 uLabX;
uniform float3 uLabY;
uniform float3 uLabZ;
uniform float3 uLabH;
uniform float3 uLabO;
uniform float4 uArcAB;
uniform float uWeightAB;
uniform float4 uArcBC;
uniform float uWeightBC;
uniform float4 uArcCD;
uniform float uWeightCD;
uniform float4 uArcXC;
uniform float uWeightXC;
uniform float4 uArcYZ;
uniform float uWeightYZ;

float3 pairLab(float3 a, float3 b, float4 arc, float w, float t) {
  float3 v = mix(a,b,t);
  float h = arc.z + arc.w * t;
  v.yz = mix(v.yz, mix(arc.x,arc.y,t)*float2(cos(h),sin(h)), w);
  return v;
}

float liquidField(float2 q, float seed, float t) {
  float a = 0.62 * sin(q.x * 2.05 + q.y * 1.10 + seed * 1.35 + t * 0.45);
  float2 w1 = q + float2(
    0.34 * sin(q.y * 2.25 - seed * 0.90 + t * 0.34),
    0.34 * cos(q.x * 2.10 + seed * 1.15 - t * 0.28)
  );
  float b = 0.56 * sin(w1.x * 2.45 - w1.y * 1.85 + a * 1.05 + seed * 2.10);
  float2 w2 = w1 + float2(
    0.20 * cos(w1.y * 2.85 + b * 0.85 + seed * 0.75),
    0.20 * sin(w1.x * 2.65 - b * 0.85 - seed * 0.65)
  );
  float c = 0.30 * sin(w2.x * 3.10 + w2.y * 2.35 - t * 0.24);
  return a * 0.45 + b * 0.40 + c * 0.20;
}

float3 evalShader(float mode, float2 uv, float2 p, float3 o0, float3 o1, float3 o2, float3 o3, float2 tiltShift) {
  float t = uTime * 0.16;
  float seedPhase = uSeed * 6.283185;

  // All five modes start with fixed-endpoint blends. Kotlin supplies
  // the arc parameters, leaving only the spatial weights here.
  float3 first, second, third = float3(0.0);
  float3 weights;
  float bright = 0.0;
  bool fluid = mode > 2.5 && mode < 3.5;
  float w3 = clamp(uColorCount - 2.0, 0.0, 1.0);
  float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
  if (mode < 0.5) {
    // 0. Mesh: taut, silky 4-corner architectural color field (zero circular orb blobs, zero FBM).
    float ang = 0.26 * sin(seedPhase * 0.65);
    float ca = cos(ang);
    float sa = sin(ang);
    float2 centered = uv - 0.5;
    float2 rotUv = float2(ca * centered.x - sa * centered.y, sa * centered.x + ca * centered.y) + 0.5;
    float warpX = 0.080 * sin(rotUv.y * 3.14159265 + seedPhase * 0.5 + t * 0.32) + tiltShift.x * 0.65;
    float warpY = 0.080 * cos(rotUv.x * 3.14159265 - seedPhase * 0.4 - t * 0.28) + tiltShift.y * 0.65;
    float2 mUv = clamp(rotUv + float2(warpX, warpY), float2(0.0), float2(1.0));
    float sx = smoothstep(0.0, 1.0, mUv.x);
    float sy = smoothstep(0.0, 1.0, mUv.y);

    first = pairLab(uLabX,o2,uArcXC,uWeightXC,sx);
    second = pairLab(uLabY,uLabZ,uArcYZ,uWeightYZ,sx);
    weights = float3(sy,0,0);
  } else if (mode < 1.5) {
    // 1. Horizon: ultra-minimal, calm architectural horizon sweep with a barely-curved atmospheric band.

    float slope = 0.09 * sin(seedPhase * 0.7);
    float arc = (uv.x - 0.5) * (uv.x - 0.5) * mix(0.20, -0.14, 0.5 + 0.5 * cos(seedPhase));
    float horizonY = 0.54 + 0.06 * sin(seedPhase + t * 0.20) + tiltShift.y * 0.65;
    float dy = uv.y - (horizonY + (uv.x - 0.5) * slope + arc);

    float upperT = smoothstep(-0.56, 0.0, dy);
    float lowerT = smoothstep(0.0, 0.52, dy);
    first = pairLab(o0,o1,uArcAB,uWeightAB,upperT * 0.85);
    second = pairLab(o0,o1,uArcAB,uWeightAB,1.0-lowerT*0.72);
    weights = float3(smoothstep(-0.14, 0.14, dy),
                      exp(-dy*dy*7.5)*mix(0.84,0.72,uLightCard),
                      w4 > 0.001 ? exp(-dy*dy*22.0)*0.64*w4 : 0.0);
    third = uLabH;
  } else if (mode < 2.5) {
    // 2. Orbs: calm diffused atmospheric color clouds drifting gently (zero harsh specular cores).
    first = pairLab(o0,o1,uArcAB,uWeightAB,smoothstep(-0.90, 0.90, p.x * 0.48 - p.y * 0.40) * 0.36);
    float2 c1 = float2(-0.34 + 0.12 * sin(uSeed + t * 0.40), 0.16 + 0.10 * cos(uSeed * 1.3 - t * 0.32)) + tiltShift * 0.32;
    float2 c2 = float2(0.32 + 0.12 * cos(uSeed * 0.9 - t * 0.45), -0.10 + 0.10 * sin(uSeed * 1.1 + t * 0.35)) - tiltShift * 0.52;
    float2 c3 = float2(0.02 + 0.14 * sin(uSeed * 1.6 + t * 0.28), 0.20 * cos(uSeed * 0.7)) - tiltShift * 0.68;

    float d1 = length(p - c1);
    float d2 = length(p - c2);
    float d3 = length(p - c3);

    float orb1 = exp(-d1 * d1 * 2.8) * 0.64;
    float orb2 = exp(-d2 * d2 * 3.8) * 0.70;
    float orb3 = exp(-d3 * d3 * 5.2) * 0.66;

    second = o1;
    third = o2;
    weights = float3(orb1, w3 > 0.001 ? orb2*w3 : 0.0, orb3*max(w3,0.55));
  } else if (mode < 3.5) {
    // 3. Liquid (Fluid): calm, silky low-frequency laminar flow (02406ac baseline with AGSL pow guard).
    float2 q = p * 1.18 + tiltShift * 0.55;
    float eps = 0.018;
    float3 heights = float3(0);
    for (int k = 0; k < 3; ++k) {
      float2 off = k == 0 ? float2(0) : (k == 1 ? float2(eps,0) : float2(0,eps));
      heights = float3(heights.yz, liquidField(q + off,uSeed,t));
    }
    float h0 = heights.x;
    float hx = heights.y;
    float hy = heights.z;
    float3 n = normalize(float3(-(hx - h0) / eps * 0.30, -(hy - h0) / eps * 0.30, 1.0));
    float3 lightDir = normalize(float3(-0.36 + uTilt.x * 0.55, -0.32 + uTilt.y * 0.45, 1.0));
    float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));
    float crestSpec = pow(max(dot(n, halfVec), 1e-6), 16.0);
    float contour = dot(n, lightDir) * 0.5 + 0.5;

    float sweep = smoothstep(-0.96, 0.96, h0 * 0.88 + q.x * 0.26 - q.y * 0.18);
    first = pairLab(o0,o1,uArcAB,uWeightAB,sweep);
    second = pairLab(o1,o2,uArcBC,uWeightBC,sweep);
    third = pairLab(o2,o3,uArcCD,uWeightCD,sweep);
    weights = float3(sweep);
    bright = max(contour - 0.45, 0.0) * 0.032 + crestSpec * 0.048;
  } else {
    // Clean sculptural studio light sweep (directional brushed hairlines belong exclusively to Brushed finish).
    float2 c = uv - float2(0.5 + uTilt.x * 0.22, 0.5 + uTilt.y * 0.18);
    // Remix turns the light.
    float turn = uMetalLight.x;
    c = float2(c.x * cos(turn) - c.y * sin(turn), c.x * sin(turn) + c.y * cos(turn));
    float diagA = c.x * 0.86 + c.y * 0.51;
    float diagB = c.x * 0.42 - c.y * 0.90;

    // Sleek beam tightness on light cards keeps bold metallic punch without washing half the card in flat white.
    float beamTight = mix(22.0, 21.0, uLightCard);
    float primaryBeam = exp(-diagA * diagA * beamTight);
    float sharpCore = exp(-diagA * diagA * 68.0) * mix(0.32, 0.36, uLightCard);
    float counterSweep = exp(-(diagB + uMetalLight.y) * (diagB + uMetalLight.y) * 24.0) * mix(0.24, 0.26, uLightCard);
    float baseGrad = smoothstep(0.0, 1.0, uv.x * 0.55 + uv.y * 0.45);

    float highlightMix = clamp(primaryBeam * 0.66 + sharpCore + counterSweep, 0.0, mix(1.0, 0.92, uLightCard));
    first = pairLab(o0,o1,uArcAB,uWeightAB,baseGrad*0.82);
    second = o2;
    weights = float3(highlightMix,0,0);
  }
  // Mesh and Metallic finish after one dynamic blend. Horizon and
  // Orbs accumulate two more layers. Fluid needs the second row of
  // the Bezier triangle before its final interpolation.
  float3 d = mixOklab(first,second,weights.x);
  if (mode < 0.5 || mode > 3.5) return d;
  float3 e = mixOklab(fluid ? second : d,third,weights.y);
  float3 f = mixOklab(fluid ? d : e,fluid ? e : (mode < 1.5 ? o3 : uLabO),weights.z);
  if (!fluid) return f;
  float3 col = mix(mix(first,d,w3),f,w4);
  col.x = clamp(col.x + bright,0.04,0.96);
  return col;
}

"""

@Language("AGSL")
private const val MORPH = """float3 evalShaderMorphed(float2 uv, float aspect, float3 o0, float3 o1, float3 o2, float3 o3, float2 tiltShift) {
  float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
  // The second evaluation is needed only during a mode transition.
  float3 labCurr = float3(0.0);
  for (int j = 0; j < 2; ++j) {
    float3 v = evalShader(j == 0 ? uShaderMode : uPrevShader, uv, p, o0, o1, o2, o3, tiltShift);
    labCurr = j == 0 ? v : mix(v, labCurr, uShaderMorph);
    if (!(uShaderMorph < 0.995 && abs(uPrevShader - uShaderMode) > 0.5)) break;
  }
  return labCurr;
}

float finishWeight(float targetMode) {
  float wPrev = (abs(uPrevFinish - targetMode) < 0.5) ? (1.0 - uFinishMorph) : 0.0;
  float wCurr = (abs(uFinishMode - targetMode) < 0.5) ? uFinishMorph : 0.0;
  return clamp(wPrev + wCurr, 0.0, 1.0);
}

"""

@Language("AGSL")
private const val SHOULDER = """// Smooth C1 luminance shoulder for dark cards: preserves hue, beam shape, and motion
// while keeping slab highlights out of the luminance band needed by light markings.
float3 applyDarkSlabShoulder(float3 linearRgb) {
  float darkWeight = 1.0 - uLightCard;
  if (darkWeight <= 0.001) return linearRgb;

  float y = dot(linearRgb, float3(0.2126, 0.7152, 0.0722));
  float yKnee = 0.075;
  float yCap = 0.185;
  float yComp = y;
  if (y > yKnee) {
    float over = y - yKnee;
    float span = yCap - yKnee;
    yComp = yKnee + span * (over / (over + span));
  }
  float yTarget = mix(y, yComp, darkWeight);
  float scale = (y > 1e-5) ? (yTarget / y) : 1.0;
  return linearRgb * scale;
}

"""

@Language("AGSL")
private const val MARKINGS = """uniform shader content;
uniform float uDensity;
uniform float uShowStripe;
uniform float uPrintAmount;
uniform float uMarkOnly;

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
  float printAmt = clamp(uPrintAmount, 0.0, 1.0);
  half4 src = half4(0.0);
  float cov = 0.0;
  float eps = max(1.0, 0.45 * uDensity);
  float aL = 0.0;
  float aR = 0.0;
  float aU = 0.0;
  float aD = 0.0;

  if (printAmt > 0.001) {
    src = content.eval(fragCoord);
    cov = float(src.a);
    // Most of a mark's patch is empty, and working out the card under it is the slow part.
    // Reuse these four neighbor taps for groove normals below instead of sampling twice.
    if (uMarkOnly > 0.5) {
      aL = float(content.eval(fragCoord - float2(eps, 0.0)).a);
      aR = float(content.eval(fragCoord + float2(eps, 0.0)).a);
      aU = float(content.eval(fragCoord - float2(0.0, eps)).a);
      aD = float(content.eval(fragCoord + float2(0.0, eps)).a);
      float near = max(cov, max(max(aL, aR), max(aU, aD)));
      if (near <= 0.0) return half4(0.0);
    }
  } else if (uMarkOnly > 0.5) {
    return half4(0.0);
  }

  bool needsInkBrush = printAmt > 0.001 && uLightCard < 0.58 && cov > 0.002;
  SlabSample slab = evalCardSlab(fragCoord, needsInkBrush);
  float3 slabSrgb = linearToSrgb(slab.linearRgb);

  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;

  if (uShowStripe > 0.5) {
    slabSrgb = applyMagneticStripe(slabSrgb, slab, uv, res);
  }

  float3 combined = slabSrgb;
  float painted = 1.0;
  if (printAmt > 0.001) {
    // Premultiplied RGB selects marking mode: white (tone >= 0.5) = primary text/numerals,
    // black (tone < 0.5) = network mark sharing the text's engraved material at calibrated local contrast.
    float tone = (cov > 0.002) ? clamp(float(src.r) / cov, 0.0, 1.0) : 1.0;
    // Yellow (blue channel empty) = a preset name on a thumbnail. Its strokes are barely wider than the cut's own shading,
    // which would fill them with gray, so on dark cards it gets a flat bright floor instead.
    float fineName = (cov > 0.002) ? clamp(tone - float(src.b) / cov, 0.0, 1.0) : 0.0;
    // Missing green = how freshly a character was cut while it is typed: bare metal that catches the light, then settles.
    float fresh = (cov > 0.002) ? clamp(tone - float(src.g) / cov, 0.0, 1.0) * smoothstep(0.15, 0.45, cov) : 0.0;

    // Live light faces never use the dark groove central-difference taps.
    if (uMarkOnly <= 0.5 && uLightCard < 0.58) {
      aL = float(content.eval(fragCoord - float2(eps, 0.0)).a);
      aR = float(content.eval(fragCoord + float2(eps, 0.0)).a);
      aU = float(content.eval(fragCoord - float2(0.0, eps)).a);
      aD = float(content.eval(fragCoord + float2(0.0, eps)).a);
    }

    float gx = (aL - aR) * 0.5; // dH/dx since H = 1 - a
    float gy = (aU - aD) * 0.5; // dH/dy since H = 1 - a
    float gradMag = length(float2(gx, gy));
    if (uMarkOnly > 0.5) {
      // A mark drawn over a card that is already there fades in by being see-through, and only where it is cut.
      painted = (cov > 0.002 || gradMag > 0.0) ? printAmt : 0.0;
      printAmt = 1.0;
    }

    float3 darkResult = slabSrgb;
    if (uLightCard < 0.58 && (cov > 0.002 || gradMag > 0.05)) {
      // Real 3D studio light vector driven live by phone tilt
      float3 lightDir = normalize(float3(-0.22 + uTilt.x * 0.65, -0.52 + uTilt.y * 0.55, 0.82));
      float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));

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
        darkInk = mix(darkInk, float3(1.0), fresh * 0.85);
        darkResult = mix(mix(shadedDarkSlab, slabSrgb, fineName), darkInk, cov);
      } else {
        darkResult = shadedDarkSlab;
      }
    }

    float3 lightResult = slabSrgb;
    if (uLightCard > 0.42 && cov > 0.002) {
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

      float3 lightInk = clamp(mix(textCarved, inkLip, fresh * 0.70), 0.0, 1.0);
      if (tone < 0.5) {
        lightInk = networkFloor(slabSrgb, lightInk);
      }

      lightResult = mix(slabSrgb, lightInk, cov);
    }

    // Dark and light print meet at a mid grey that cannot be read, so they swap quickly, right as the card passes the middle.
    // Outside that range only one of them is worked out above.
    float3 engraved = mix(darkResult, lightResult, smoothstep(0.42, 0.58, uLightCard));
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
  float alpha = slab.coverage * painted;
  return half4(half3(finalSrgb * alpha), half(alpha));
}
"""

@Language("AGSL")
private const val SURFACE = """half4 main(float2 fragCoord) {
  SlabSample slab = evalCardSlab(fragCoord, false);
  float3 srgb = clamp(linearToSrgb(slab.linearRgb) + float3(slab.rimGlow), 0.0, 1.0);
  if (uRecessAlpha > 0.001) {
    srgb = mix(srgb, uRecessColor, clamp(uRecessAlpha, 0.0, 1.0));
  }
  if (uBackShade > 0.001) {
    srgb *= (1.0 - clamp(uBackShade, 0.0, 1.0));
  }
  return half4(half3(srgb * slab.coverage), half(slab.coverage));
}
"""

@Language("AGSL")
private const val SPECIMEN = """uniform float uMagnify;
uniform float uShowRim;

float3 evalSpecimenBaseLab(float2 uv, float aspect, float3 o0, float3 o1, float3 o2, float3 o3, float2 tiltShift) {
  float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
  return evalShader(uShaderMode, uv, p, o0, o1, o2, o3, tiltShift);
}

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;
  float aspect = res.x / res.y;

  float3 o0 = uLabA;
  float3 o1 = uLabB;
  float3 o2 = uLabC;
  float3 o3 = uLabD;

  float2 tiltShift = uTilt * 0.09;
  bool diffuse = abs(uFinishMode - 5.0) < 0.5;
  float r = mix(0.036, 0.056, uMagnify);
  float3 lab = float3(0.0);
  // One copy of the field even with four extra diffusion samples.
  float3 taps = float3(0.0);
  for (int i = 0; i < 5; ++i) {
    float2 offset = i < 3 ? float2(r, r * 0.65) : float2(-r * 0.85, r * 0.78);
    float2 pos = i == 0 ? uv : clamp(uv + ((i == 1 || i == 3) ? offset : -offset), float2(0.0), float2(1.0));
    float3 value = evalSpecimenBaseLab(pos, aspect, o0, o1, o2, o3, tiltShift);
    if (i == 0) lab = value; else taps += value;
    if (!diffuse) break;
  }
  if (diffuse) lab = lab * 0.20 + taps * 0.20;

  // 6. Pearl: mother-of-pearl iridescence across the specimen.
  if (abs(uFinishMode - 6.0) < 0.5) {
    float span = mix(1.45, 1.75, uMagnify);
    float theta = (uv.x - 0.5) * span + (uv.y - 0.5) * 1.05 + uTilt.x * 0.72 + uTilt.y * 0.48;
    float film = theta * 3.6 + uSeed * 1.4;
    float fresnelBand = 0.5 + 0.5 * cos(theta * 2.1);
    float2 iridShift = float2(cos(film), sin(film + 0.65)) * (0.032 * (0.55 + 0.45 * fresnelBand));
    lab.y += iridShift.x;
    lab.z += iridShift.y;
    lab.x = clamp(lab.x + fresnelBand * 0.040, 0.04, 0.96);
  }

  float3 rgb = linearToSrgb(max(oklabToLinear(lab), float3(0.0)));
  float maxRgb = max(rgb.r, max(rgb.g, rgb.b));
  float3 albedoTint = mix(float3(1.0), rgb / max(maxRgb, 0.08), 0.44);

  float2 lightCenter = float2(0.30 + uTilt.x * 0.34, 0.26 + uTilt.y * 0.28);
  float distToLight = length((uv - lightCenter) * float2(1.25, 1.0));
  float dome = exp(-distToLight * distToLight * 2.1);
  float softDiffuse = exp(-distToLight * distToLight * 0.55);
  float micro = hash21(fragCoord + float2(uSeed * 37.0, 11.0)) - 0.5;

  if (abs(uFinishMode - 0.0) < 0.5) {
    // 0. Anodized: sparse bead-blasted micro-sparkle catching upper-left light.
    rgb += float3(dome * 0.105);
    float sparkleScale = mix(0.75, 0.62, uMagnify);
    float sparkleCell = hash21(floor(fragCoord * sparkleScale) + float2(uSeed * 19.0, 5.0));
    float sparkle = smoothstep(0.92, 1.0, sparkleCell) * (0.35 + 0.65 * dome) * mix(0.11, 0.068, uLightCard);
    rgb += albedoTint * sparkle;
    rgb += float3(micro * (0.040 + 0.022 * uGrain));
  } else if (abs(uFinishMode - 1.0) < 0.5) {
    // 1. Satin Matte: broad velvety diffuse glow, near-zero grain or specular hotspot.
    rgb = mix(rgb, rgb * 0.94 + float3(0.04), 0.10 * uLightCard);
    rgb += float3(dome * 0.012 + softDiffuse * 0.076);
    rgb += float3(micro * 0.006);
  } else if (abs(uFinishMode - 2.0) < 0.5) {
    // 2. Brushed: pixel-calibrated horizontal striations + anisotropic sheen.
    rgb += float3(dome * 0.075);
    float hairA = gnoise(float2(fragCoord.x * 0.032 + uSeed * 5.0, fragCoord.y * 0.32 + uSeed * 17.0));
    float hairB = gnoise(float2(fragCoord.x * 0.072, fragCoord.y * 0.64));
    float hair = (hairA * 0.62 + hairB * 0.38 - 0.5);
    float2 bc = uv - float2(0.5 + uTilt.x * 0.24, 0.5 + uTilt.y * 0.17);
    float beamCoord = bc.x * 0.85 + bc.y * 0.53;
    float anisoBeam = exp(-beamCoord * beamCoord * 16.0) * mix(0.115, 0.082, uLightCard)
      + exp(-(beamCoord - 0.22) * (beamCoord - 0.22) * 34.0) * mix(0.045, 0.032, uLightCard);
    float hairBoost = mix(0.072, 0.115, uMagnify);
    rgb += albedoTint * (hair * hairBoost + anisoBeam * (0.85 + hair * 0.55));
    rgb += float3(micro * 0.006);
  } else if (abs(uFinishMode - 3.0) < 0.5) {
    // 3. Sunburst: centered radial watch-dial micro-brushing + butterfly sheen.
    rgb += float3(dome * 0.068);
    float2 sp = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
    float radius = length(sp);
    float centerSmooth = smoothstep(0.0, 0.11, radius);
    float angle = (radius > 1e-5) ? atan(sp.y, sp.x) : 0.0;
    float lightAngle = 0.64 + uTilt.x * 1.15 - uTilt.y * 0.72;
    float cos2 = cos(2.0 * (angle - lightAngle));
    float sunBeam = pow(max(0.5 + 0.5 * cos2, 1e-6), 2.4);
    float sunSub = pow(max(0.5 + 0.5 * cos(2.0 * (angle - lightAngle - 0.36)), 1e-6), 5.2);
    float sunShadow = pow(max(0.5 - 0.5 * cos2, 1e-6), 1.9);
    float2 unitDir = sp / max(radius, 0.012);
    float rayA = gnoise(unitDir * mix(64.0, 44.0, uMagnify) + float2(uSeed * 7.0, 3.0));
    float rayB = gnoise(unitDir * mix(140.0, 94.0, uMagnify) + float2(11.0, uSeed * 13.0));
    float radialHair = (rayA * 0.58 + rayB * 0.42 - 0.5) * centerSmooth;
    rgb *= (1.0 - sunShadow * mix(0.145, 0.075, uLightCard) * centerSmooth);
    float sunGlow = (sunBeam * mix(0.135, 0.078, uLightCard)
      + sunSub * mix(0.048, 0.028, uLightCard)
      + radialHair * (0.068 + sunBeam * 0.055)) * centerSmooth;
    rgb += mix(float3(1.0), albedoTint, 0.56) * sunGlow;
    rgb += float3(micro * 0.007);
  } else if (abs(uFinishMode - 4.0) < 0.5) {
    // 4. Crystal: deeper optical clarity + curved upper-left clearcoat arc distinct from Satin Matte.
    rgb *= (1.0 - mix(0.088, 0.045, uLightCard));
    rgb += float3(dome * 0.095);
    float2 cc = uv - float2(0.36 + uTilt.x * 0.34, 0.30 + uTilt.y * 0.26);
    float curve = (uv.x - 0.5) * (uv.x - 0.5) * 0.52 - (uv.y - 0.5) * (uv.y - 0.5) * 0.28;
    float d1 = cc.x * 0.52 + cc.y * 0.85 + curve;
    float broadGlare = exp(-d1 * d1 * 18.0) * mix(0.155, 0.115, uLightCard);
    float crispArc = exp(-(d1 - 0.14) * (d1 - 0.14) * 76.0) * mix(0.115, 0.085, uLightCard);
    float lowerEdgeGlow = smoothstep(0.62, 1.0, uv.y) * mix(0.052, 0.032, uLightCard);
    float3 glassRefl = mix(float3(0.95, 0.985, 1.0), albedoTint, 0.20);
    rgb += glassRefl * (broadGlare + crispArc) + albedoTint * lowerEdgeGlow;
  } else if (abs(uFinishMode - 5.0) < 0.5) {
    // 5. Frosted: fine uniform acid-etched silica veil (finer and more uniform than Anodized).
    rgb += float3(dome * 0.062);
    float frostCell = hash21(floor(fragCoord * mix(0.98, 0.92, uMagnify)) + float2(uSeed * 29.0, 17.0)) - 0.5;
    float frostSparkle = smoothstep(0.32, 0.50, frostCell) * (0.30 + 0.70 * dome) * mix(0.056, 0.040, uLightCard);
    float frostVeil = mix(0.048, 0.026, uLightCard);
    rgb = mix(rgb, mix(rgb, float3(0.95, 0.975, 1.0), 0.15), mix(0.48, 0.30, uLightCard));
    rgb += float3(0.94, 0.97, 1.0) * (frostVeil + frostSparkle + frostCell * 0.044);
    rgb += float3(micro * 0.022);
  } else if (abs(uFinishMode - 6.0) < 0.5) {
    // 6. Pearl: luminous mother-of-pearl sheen.
    rgb += float3(dome * 0.115);
    rgb += float3(micro * 0.016);
  } else {
    // 7. Weave: crisp diagonal twill facets catching tilt light per perpendicular thread.
    rgb += float3(dome * 0.075);
    float cellSize = mix(4.8, 5.6, uMagnify);
    float2 wp = fragCoord / cellSize;
    float2 rotWp = float2(wp.x * 0.7071 - wp.y * 0.7071, wp.x * 0.7071 + wp.y * 0.7071);
    float2 cell = floor(rotWp);
    float2 local = fract(rotWp);
    float checker = mod(cell.x + cell.y, 2.0);
    float warpCurve = sin(local.x * 3.14159265);
    float weftCurve = sin(local.y * 3.14159265);
    float strand = mix(warpCurve, weftCurve, checker);
    float tiltFacet = mix(0.5 + uTilt.x * 0.55, 0.5 - uTilt.x * 0.55, checker);
    float weaveAmp = mix(0.068, 0.092, uMagnify);
    float weaveShade = (strand - 0.56) * weaveAmp + (tiltFacet - 0.5) * strand * 0.068;
    rgb += albedoTint * weaveShade;
    rgb += float3(micro * 0.008);
  }

  float2 centered = (uv - 0.5) * 2.0;
  rgb = clamp(rgb, 0.0, 1.0) * (1.0 - dot(centered, centered) * mix(0.042, 0.010, uLightCard));

  float rimGlow = 0.0;
  if (uShowRim > 0.5) {
    float boxSdf = sdRoundedBox(fragCoord - res * 0.5, res * 0.5, min(uCornerRadius, min(res.x, res.y) * 0.5));
    float edgeDist = max(0.0, -boxSdf);
    float rimMask = 1.0 - smoothstep(0.0, 2.0, edgeDist);
    float2 rimDir = safeNormalize(uv - float2(0.5), float2(-0.7071, -0.7071));
    float2 lightDir2 = safeNormalize(lightCenter - float2(0.5), float2(-0.7071, -0.7071));
    float rimAlign = clamp(dot(rimDir, lightDir2) * 0.5 + 0.5, 0.0, 1.0);
    rimGlow = rimMask * (0.032 + pow(max(1e-6, rimAlign), 2.2) * 0.16);
  }

  float3 linearSlab = applyDarkSlabShoulder(srgbToLinear(clamp(rgb, 0.0, 1.0)));
  float3 srgb = clamp(linearToSrgb(linearSlab) + float3(rimGlow), 0.0, 1.0);
  return half4(half3(srgb), 1.0);
}
"""

internal const val CARD_UNIFIED_FACE_AGSL = BASE + INK_LAB + COLOR_AND_NOISE + NORMAL + HUE + FIELD + MORPH + SHOULDER + PRE_BRUSH + CONDITIONAL_BRUSH + POST_BRUSH + MARKINGS
internal const val CARD_SURFACE_ONLY_AGSL = BASE + COLOR_AND_NOISE + NORMAL + ROTATION + FIELD + MORPH + SHOULDER + PRE_BRUSH + CONDITIONAL_BRUSH + POST_BRUSH + SURFACE
internal const val FINISH_SPECIMEN_AGSL = BASE + COLOR_AND_NOISE + BOX + NORMAL + ROTATION + FIELD + SHOULDER + SPECIMEN
