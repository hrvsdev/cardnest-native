package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import androidx.compose.animation.Animatable as ColorAnimatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language

private fun <T> fluidMorphSpring() = spring<T>(
  dampingRatio = Spring.DampingRatioNoBouncy,
  stiffness = 135f,
)

@Language("AGSL")
internal const val CARD_SLAB_COMMON_AGSL = """
uniform float2 uSize;
uniform float2 uTilt;
uniform float uTime;
uniform float uSeed;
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

float fbm(float2 p) {
  float v = 0.0;
  float a = 0.5;
  float2x2 rot = float2x2(0.80, -0.60, 0.60, 0.80);
  for (int i = 0; i < 3; i++) {
    v += a * gnoise(p);
    p = rot * p * 2.02 + float2(1.7, 9.2);
    a *= 0.5;
  }
  return v;
}

float sdRoundedBox(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + float2(r);
  return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}

float2 safeNormalize(float2 v, float2 fallback) {
  float len = length(v);
  return len > 1e-5 ? v / len : fallback;
}

float3 mixOklab(float3 a, float3 b, float t) {
  return mix(a, b, clamp(t, 0.0, 1.0));
}

float3 blendOklab3(float3 o0, float3 o1, float3 o2, float w1, float w2) {
  float3 base = mixOklab(o0, o1, w1);
  return mixOklab(base, o2, w2);
}

float3 paletteSample(float t, float3 o0, float3 o1, float3 o2, float3 o3) {
  t = clamp(t, 0.0, 1.0);
  float3 p2 = mixOklab(o0, o1, t);

  float s3 = t * 2.0;
  float3 p3 = s3 < 1.0 ? mixOklab(o0, o1, s3) : mixOklab(o1, o2, s3 - 1.0);

  float s4 = t * 3.0;
  float3 p4 = s4 < 1.0 ? mixOklab(o0, o1, s4) : (s4 < 2.0 ? mixOklab(o1, o2, s4 - 1.0) : mixOklab(o2, o3, s4 - 2.0));

  float w3 = clamp(uColorCount - 2.0, 0.0, 1.0);
  float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
  return mix(mix(p2, p3, w3), p4, w4);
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

  if (mode < 0.5) {
    float2 n1 = float2(0.20 + 0.12 * sin(seedPhase + t * 0.5), 0.24 + 0.12 * cos(seedPhase * 0.8 - t * 0.4)) + tiltShift * 0.65;
    float2 n2 = float2(0.56 + 0.12 * cos(seedPhase * 1.3 - t * 0.4), 0.34 + 0.12 * sin(seedPhase + t * 0.35)) - tiltShift * 0.75;
    float2 n3 = float2(0.80 + 0.10 * sin(seedPhase * 1.7 + t * 0.3), 0.80 + 0.10 * cos(seedPhase * 1.1)) + tiltShift * 0.5;

    float w1 = exp(-dot(uv - n1, uv - n1) * 2.5);
    float w2 = exp(-dot(uv - n2, uv - n2) * 3.0);
    float w3 = exp(-dot(uv - n3, uv - n3) * 2.8);
    float drift = fbm(uv * 1.9 + float2(uSeed * 3.2 + t * 0.25, uSeed * 1.7 - t * 0.18)) * 0.20;

    float3 col = blendOklab3(o0, o1, o2, clamp(w1 * 0.78 + w3 * 0.48 + drift, 0.0, 1.0), clamp(w2 * 0.92, 0.0, 1.0));
    float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
    if (w4 > 0.001) {
      col = mixOklab(col, o3, clamp(w3 * 0.62 * w4, 0.0, 1.0));
    }
    return col;
  }

  if (mode < 1.5) {
    float ang = 0.52 + 0.38 * sin(uSeed + t * 0.25);
    float ca = cos(ang);
    float sa = sin(ang);
    float2 r = float2(ca * p.x - sa * p.y, sa * p.x + ca * p.y) + tiltShift * 0.4;
    float wave1 = sin(r.x * 2.9 + uSeed * 1.7 + t * 0.55) * 0.22;
    float wave2 = sin(r.x * 5.2 - r.y * 2.0 + uSeed * 2.3 - t * 0.35) * 0.08;
    float f = fbm(r * 1.6 + float2(uSeed * 0.7, -uSeed * 0.5)) * 0.18;
    float band = smoothstep(-0.78, 0.78, r.y + wave1 + wave2 + (f - 0.09));
    float ribbon = 0.5 + 0.5 * sin(band * 4.6 + uSeed * 0.5);
    return paletteSample(mix(band, ribbon, 0.38), o0, o1, o2, o3);
  }

  if (mode < 2.5) {
    float3 lab = mixOklab(o0, o1, smoothstep(-0.65, 0.85, p.x * 0.7 - p.y * 0.6));
    float2 c1 = float2(-0.34 + 0.20 * sin(uSeed + t * 0.5), 0.14 + 0.16 * cos(uSeed * 1.3 - t * 0.4)) + tiltShift * 0.8;
    float2 c2 = float2(0.36 + 0.18 * cos(uSeed * 0.9 - t * 0.6), -0.14 + 0.16 * sin(uSeed * 1.1 + t * 0.4)) - tiltShift * 0.9;
    float2 c3 = float2(0.05 + 0.22 * sin(uSeed * 1.6 + t * 0.3), 0.22 * cos(uSeed * 0.7)) + tiltShift * 0.4;

    float g1 = exp(-dot(p - c1, p - c1) * 3.4);
    float g2 = exp(-dot(p - c2, p - c2) * 3.0);
    float g3 = exp(-dot(p - c3, p - c3) * 3.8);

    lab = mixOklab(lab, o1, g1 * 0.82);
    float w3 = clamp(uColorCount - 2.0, 0.0, 1.0);
    float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
    if (w3 > 0.001) lab = mixOklab(lab, o2, g2 * 0.86 * w3);
    if (w4 > 0.001) lab = mixOklab(lab, o3, g3 * 0.80 * w4);
    return lab;
  }

  if (mode < 3.5) {
    float2 q = p * 1.18 + tiltShift * 0.55;
    float eps = 0.018;
    float h0 = liquidField(q, uSeed, t);
    float hx = liquidField(q + float2(eps, 0.0), uSeed, t);
    float hy = liquidField(q + float2(0.0, eps), uSeed, t);

    float3 n = normalize(float3(-(hx - h0) / eps * 0.30, -(hy - h0) / eps * 0.30, 1.0));
    float3 lightDir = normalize(float3(-0.36 + uTilt.x * 0.55, -0.32 + uTilt.y * 0.45, 1.0));
    float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));
    float crestSpec = pow(max(dot(n, halfVec), 0.0), 16.0);
    float contour = dot(n, lightDir) * 0.5 + 0.5;

    float sweep = smoothstep(-0.88, 0.92, h0 * 0.88 + q.x * 0.26 - q.y * 0.18);
    float3 col = paletteSample(sweep, o0, o1, o2, o3);
    col.x = clamp(col.x + (contour - 0.52) * 0.045 + crestSpec * 0.055, 0.04, 0.96);
    return col;
  }

  float brushFine = gnoise(float2(uv.x * 16.0 + uSeed * 7.0, uv.y * 230.0 + uSeed * 19.0));
  float brushMicro = gnoise(float2(uv.x * 36.0, uv.y * 440.0));
  float brushed = (brushFine * 0.65 + brushMicro * 0.35 - 0.5) * 0.12;

  float2 c = uv - float2(0.5 + uTilt.x * 0.22, 0.5 + uTilt.y * 0.18);
  float diagA = c.x * 0.86 + c.y * 0.51;
  float diagB = c.x * 0.42 - c.y * 0.90;

  // Tighter dark-card coating beam so Obsidian retains crisp titanium shape without washing out to flat grey
  float beamTight = mix(22.0, 14.0, uLightCard);
  float primaryBeam = exp(-diagA * diagA * beamTight);
  float sharpCore = exp(-diagA * diagA * 56.0) * mix(0.32, 0.48, uLightCard);
  float counterSweep = exp(-(diagB + 0.14) * (diagB + 0.14) * 20.0) * mix(0.24, 0.36, uLightCard);
  float baseGrad = smoothstep(0.0, 1.0, uv.x * 0.55 + uv.y * 0.45);

  float3 col = blendOklab3(o0, o1, o2, clamp(baseGrad * 0.82 + brushed, 0.0, 1.0), clamp(primaryBeam * 0.66 + sharpCore + counterSweep, 0.0, 1.0));
  col.x = clamp(col.x + brushed * 0.14, 0.0, 1.0);
  return col;
}

float finishWeight(float targetMode) {
  float wPrev = (abs(uPrevFinish - targetMode) < 0.5) ? (1.0 - uFinishMorph) : 0.0;
  float wCurr = (abs(uFinishMode - targetMode) < 0.5) ? uFinishMorph : 0.0;
  return clamp(wPrev + wCurr, 0.0, 1.0);
}

// Smooth C1 luminance shoulder for dark cards: preserves hue, beam shape, and motion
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

struct SlabSample {
  float3 linearRgb;
  float3 fieldLab;
  float beamCoord;
  float dome;
  float brush;
  float grain;
  float rimGlow;
  float crystalCoat;
  float pearlWeight;
};

SlabSample evalCardSlab(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;
  float2 rawUv = uv;
  float aspect = res.x / res.y;

  float anodizedW = finishWeight(0.0);
  float matteW = finishWeight(1.0);
  float brushedW = finishWeight(2.0);
  float flutedW = finishWeight(3.0);
  float crystalW = finishWeight(4.0);
  float pearlW = finishWeight(5.0);
  float weaveW = finishWeight(6.0);

  float fluteSpec = 0.0;
  float fluteGroove = 0.0;
  if (flutedW > 0.005) {
    float flutes = 20.0;
    float phase = fract(rawUv.x * flutes);
    float s = phase * 2.0 - 1.0;
    float nz = sqrt(max(0.10, 1.0 - s * s * 0.86));
    float3 fluteN = normalize(float3(s, 0.0, nz));

    float refractX = (-s * 0.028 + uTilt.x * 0.010 * (1.0 - abs(s))) * flutedW;
    float refractY = (rawUv.y - 0.5) * (1.0 - nz) * 0.022 * flutedW;
    uv = clamp(float2(rawUv.x + refractX, rawUv.y + refractY), float2(0.0), float2(1.0));

    float3 fluteLight = normalize(float3(-0.38 + uTilt.x * 0.72, -0.18 + uTilt.y * 0.30, 0.90));
    float3 fluteHalf = normalize(fluteLight + float3(0.0, 0.0, 1.0));
    float ridgeCatch = pow(max(dot(fluteN, fluteHalf), 0.0), 10.0) * 0.115;
    float causticPos = -0.64 + uTilt.x * 0.22;
    float causticDelta = (s - causticPos) * 5.8;
    float internalCaustic = exp(-(causticDelta * causticDelta)) * 0.055;
    float seamShadow = smoothstep(0.76, 1.0, abs(s)) * 0.052;

    fluteSpec = (ridgeCatch + internalCaustic) * flutedW;
    fluteGroove = seamShadow * flutedW;
  }

  float3 o0 = linearToOklab(srgbToLinear(uColor0));
  float3 o1 = linearToOklab(srgbToLinear(uColor1));
  float3 o2 = linearToOklab(srgbToLinear(uColor2));
  float3 o3 = linearToOklab(srgbToLinear(uColor3));

  float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
  float2 tiltShift = uTilt * 0.09;

  float3 labCurr = evalShader(uShaderMode, uv, p, o0, o1, o2, o3, tiltShift);
  float3 lab = labCurr;
  if (uShaderMorph < 0.995 && abs(uPrevShader - uShaderMode) > 0.5) {
    float3 labPrev = evalShader(uPrevShader, uv, p, o0, o1, o2, o3, tiltShift);
    lab = mix(labPrev, labCurr, uShaderMorph);
  }

  if (pearlW > 0.005) {
    float theta = (rawUv.x - 0.5) * 1.45 + (rawUv.y - 0.5) * 0.95 + uTilt.x * 0.72 + uTilt.y * 0.48;
    float film = theta * 3.6 + uSeed * 1.4;
    float fresnelBand = 0.5 + 0.5 * cos(theta * 2.1);
    float2 iridShift = float2(cos(film), sin(film + 0.65)) * (0.030 * (0.55 + 0.45 * fresnelBand));
    lab.y += iridShift.x * pearlW;
    lab.z += iridShift.y * pearlW;
    lab.x = clamp(lab.x + fresnelBand * 0.038 * pearlW, 0.04, 0.96);
  }

  float3 rgb = linearToSrgb(oklabToLinear(lab));

  float2 lightCenter = float2(0.28 + uTilt.x * 0.34, 0.24 + uTilt.y * 0.28);
  float distToLight = length((rawUv - lightCenter) * float2(1.4, 1.0));
  float dome = exp(-distToLight * distToLight * 2.4);
  float specPower =
    anodizedW * 0.105 +
    matteW * 0.050 +
    brushedW * 0.085 +
    flutedW * 0.080 +
    crystalW * 0.100 +
    pearlW * 0.115 +
    weaveW * 0.075;
  rgb += float3(dome * specPower);

  if (flutedW > 0.005) {
    rgb += float3(fluteSpec);
    rgb *= (1.0 - fluteGroove);
  }

  // Card-anchored directional brushed grain (shared with exposed-metal markings!)
  float hairA = gnoise(float2(rawUv.x * 14.0 + uSeed * 5.0, rawUv.y * 260.0 + uSeed * 17.0));
  float hairB = gnoise(float2(rawUv.x * 32.0, rawUv.y * 520.0));
  float hair = (hairA * 0.62 + hairB * 0.38 - 0.5);

  float2 bc = rawUv - float2(0.5 + uTilt.x * 0.24, 0.5 + uTilt.y * 0.17);
  float beamCoord = bc.x * 0.85 + bc.y * 0.53;

  if (brushedW > 0.005) {
    float anisoBeam = exp(-beamCoord * beamCoord * 16.0) * 0.10 + exp(-(beamCoord - 0.22) * (beamCoord - 0.22) * 34.0) * 0.042;
    rgb += float3((hair * 0.055 + anisoBeam * (0.85 + hair * 0.45)) * brushedW);
  }

  float crystalCoat = 0.0;
  if (crystalW > 0.005) {
    float2 cc = rawUv - float2(0.46 + uTilt.x * 0.34, 0.42 + uTilt.y * 0.26);
    float d1 = cc.x * 0.72 + cc.y * 0.69;
    float broadGlare = exp(-d1 * d1 * 18.0) * 0.105;
    float razorGlint = exp(-(d1 + 0.16) * (d1 + 0.16) * 95.0) * 0.080;
    float lowerEdgeGlow = smoothstep(0.55, 1.0, rawUv.y) * 0.030;
    crystalCoat = (broadGlare + razorGlint) * crystalW;
    rgb += float3((broadGlare + razorGlint + lowerEdgeGlow) * crystalW);
  }

  if (weaveW > 0.005) {
    float2 wp = fragCoord / 4.8;
    float2 rotWp = float2(wp.x * 0.7071 - wp.y * 0.7071, wp.x * 0.7071 + wp.y * 0.7071);
    float2 cell = floor(rotWp);
    float2 local = fract(rotWp);
    float checker = mod(cell.x + cell.y, 2.0);

    float warpCurve = sin(local.x * 3.14159265);
    float weftCurve = sin(local.y * 3.14159265);
    float strand = mix(warpCurve, weftCurve, checker);
    float tiltFacet = mix(0.5 + uTilt.x * 0.42, 0.5 - uTilt.x * 0.42, checker);
    float weaveShade = ((strand - 0.58) * 0.058 + (tiltFacet - 0.5) * strand * 0.048) * weaveW;
    rgb += float3(weaveShade);
  }

  float micro = hash21(fragCoord + float2(uSeed * 37.0, 11.0)) - 0.5;
  float grainAmp =
    anodizedW * (0.032 + 0.020 * uGrain) +
    matteW * 0.015 +
    brushedW * 0.010 +
    flutedW * 0.012 +
    crystalW * 0.0 +
    pearlW * 0.018 +
    weaveW * 0.008;
  rgb += float3(micro * grainAmp);

  float2 centered = (rawUv - 0.5) * 2.0;
  float vignette = 1.0 - dot(centered, centered) * (0.058 + matteW * 0.035 + weaveW * 0.020 - crystalW * 0.018);
  rgb *= vignette;

  float boxSdf = sdRoundedBox(fragCoord - res * 0.5, res * 0.5, min(uCornerRadius, min(res.x, res.y) * 0.5));
  float edgeDist = max(0.0, -boxSdf);
  float rimMask = 1.0 - smoothstep(0.0, 2.2, edgeDist);
  float2 rimDir = safeNormalize(rawUv - float2(0.5), float2(-0.7071, -0.7071));
  float2 lightDir2 = safeNormalize(lightCenter - float2(0.5), float2(-0.7071, -0.7071));
  float rimAlign = clamp(dot(rimDir, lightDir2) * 0.5 + 0.5, 0.0, 1.0);
  float rimScale = 1.0 - matteW * 0.42 + crystalW * 0.35 + pearlW * 0.15;
  float rimGlow = rimMask * (0.045 + pow(max(1e-6, rimAlign), 2.2) * 0.25) * rimScale;
  if (crystalW > 0.005) {
    float innerBevel = smoothstep(2.0, 5.5, edgeDist) * (1.0 - smoothstep(5.5, 11.5, edgeDist));
    rimGlow += innerBevel * (0.05 + rimAlign * 0.09) * crystalW;
  }

  float3 linearSlab = applyDarkSlabShoulder(srgbToLinear(clamp(rgb, 0.0, 1.0)));

  SlabSample result;
  result.linearRgb = linearSlab;
  result.fieldLab = lab;
  result.beamCoord = beamCoord;
  result.dome = dome;
  result.brush = hair;
  result.grain = micro;
  result.rimGlow = rimGlow;
  result.crystalCoat = crystalCoat;
  result.pearlWeight = pearlW;
  return result;
}
"""

@Language("AGSL")
private const val CARD_SURFACE_ONLY_AGSL = CARD_SLAB_COMMON_AGSL + """
half4 main(float2 fragCoord) {
  SlabSample slab = evalCardSlab(fragCoord);
  float3 srgb = clamp(linearToSrgb(slab.linearRgb) + float3(slab.rimGlow), 0.0, 1.0);
  return half4(half3(srgb), 1.0);
}
"""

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
) {
  fun applyCommonUniforms(shader: RuntimeShader, widthPx: Float, heightPx: Float, cornerRadiusPx: Float, tilt: Offset, liveColors: List<Color>?) {
    val live = liveColors?.takeIf { it.isNotEmpty() }
    val useImmediateSpec = live == null && snapToken != appliedSnapToken
    val c0 = live?.getOrNull(0) ?: if (useImmediateSpec) spec.color0 else color0Anim.value
    val c1 = live?.getOrElse(1) { live[0] } ?: if (useImmediateSpec) spec.color1 else color1Anim.value
    val c2 = live?.getOrElse(2) { live.getOrElse(1) { live[0] } } ?: if (useImmediateSpec) spec.color2 else color2Anim.value
    val c3 = live?.getOrElse(3) { live.getOrElse(2) { live.getOrElse(1) { live[0] } } } ?: if (useImmediateSpec) spec.color3 else color3Anim.value
    val count = live?.size?.coerceIn(1, 4)?.toFloat() ?: if (useImmediateSpec) spec.colorCount.toFloat() else colorCountState.value

    shader.setFloatUniform("uSize", widthPx, heightPx)
    shader.setFloatUniform("uTilt", tilt.x, tilt.y)
    shader.setFloatUniform("uTime", timeState.value)
    shader.setFloatUniform("uSeed", seedState.value)
    shader.setFloatUniform("uGrain", grainState.value)
    shader.setFloatUniform("uCornerRadius", cornerRadiusPx)
    shader.setFloatUniform("uColorCount", count)
    shader.setFloatUniform("uPrevShader", shaderModeIndex(prevShader))
    shader.setFloatUniform("uShaderMode", shaderModeIndex(currShader))
    shader.setFloatUniform("uShaderMorph", shaderMorph.value)
    shader.setFloatUniform("uPrevFinish", finishModeIndex(prevFinish))
    shader.setFloatUniform("uFinishMode", finishModeIndex(currFinish))
    shader.setFloatUniform("uFinishMorph", finishMorph.value)
    shader.setFloatUniform("uLightCard", lightCardState.value)
    shader.setFloatUniform("uColor0", c0.red, c0.green, c0.blue)
    shader.setFloatUniform("uColor1", c1.red, c1.green, c1.blue)
    shader.setFloatUniform("uColor2", c2.red, c2.green, c2.blue)
    shader.setFloatUniform("uColor3", c3.red, c3.green, c3.blue)
  }
}

@Composable
internal fun rememberCardShaderState(spec: CardSurfaceSpec, animateTime: Boolean = false, morphTransitions: Boolean = true, snapToken: Int = 0): CardShaderState {
  val color0Anim = remember { ColorAnimatable(spec.color0) }
  val color1Anim = remember { ColorAnimatable(spec.color1) }
  val color2Anim = remember { ColorAnimatable(spec.color2) }
  val color3Anim = remember { ColorAnimatable(spec.color3) }
  var appliedSnapToken by remember { mutableIntStateOf(snapToken) }

  LaunchedEffect(spec.color0, spec.color1, spec.color2, spec.color3, morphTransitions, snapToken) {
    if (!morphTransitions || snapToken != appliedSnapToken) {
      color0Anim.snapTo(spec.color0)
      color1Anim.snapTo(spec.color1)
      color2Anim.snapTo(spec.color2)
      color3Anim.snapTo(spec.color3)
      appliedSnapToken = snapToken
    } else {
      val springSpec = fluidMorphSpring<Color>()
      launch { color0Anim.animateTo(spec.color0, springSpec) }
      launch { color1Anim.animateTo(spec.color1, springSpec) }
      launch { color2Anim.animateTo(spec.color2, springSpec) }
      launch { color3Anim.animateTo(spec.color3, springSpec) }
    }
  }

  val seedState = if (morphTransitions) {
    animateFloatAsState(spec.seed, fluidMorphSpring(), label = "shaderSeed")
  } else {
    rememberUpdatedState(spec.seed)
  }

  val grainState = if (morphTransitions) {
    animateFloatAsState(spec.grain, fluidMorphSpring(), label = "shaderGrain")
  } else {
    rememberUpdatedState(spec.grain)
  }

  val colorCountState = if (morphTransitions) {
    animateFloatAsState(spec.colorCount.toFloat(), fluidMorphSpring(), label = "shaderCount")
  } else {
    rememberUpdatedState(spec.colorCount.toFloat())
  }

  val targetLight = if (spec.useDarkInk) 1f else 0f
  val lightCardState = if (morphTransitions) {
    animateFloatAsState(targetLight, fluidMorphSpring(), label = "shaderLightCard")
  } else {
    rememberUpdatedState(targetLight)
  }

  var prevShader by remember { mutableStateOf(spec.shader) }
  var currShader by remember { mutableStateOf(spec.shader) }
  val shaderMorph = remember { Animatable(1f) }

  LaunchedEffect(spec.shader, morphTransitions) {
    if (!morphTransitions) {
      prevShader = spec.shader
      currShader = spec.shader
      shaderMorph.snapTo(1f)
    } else if (spec.shader != currShader) {
      prevShader = currShader
      currShader = spec.shader
      shaderMorph.snapTo(0f)
      shaderMorph.animateTo(1f, fluidMorphSpring())
    }
  }

  var prevFinish by remember { mutableStateOf(spec.finish) }
  var currFinish by remember { mutableStateOf(spec.finish) }
  val finishMorph = remember { Animatable(1f) }

  LaunchedEffect(spec.finish, morphTransitions) {
    if (!morphTransitions) {
      prevFinish = spec.finish
      currFinish = spec.finish
      finishMorph.snapTo(1f)
    } else if (spec.finish != currFinish) {
      prevFinish = currFinish
      currFinish = spec.finish
      finishMorph.snapTo(0f)
      finishMorph.animateTo(1f, fluidMorphSpring())
    }
  }

  val timeState = remember { mutableFloatStateOf(0f) }

  LaunchedEffect(animateTime) {
    if (!animateTime) {
      timeState.floatValue = 0f
      return@LaunchedEffect
    }

    val startNanos = withFrameNanos { it }

    while (true) {
      withFrameNanos { frameNanos ->
        timeState.floatValue = (frameNanos - startNanos) / 1_000_000_000f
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
fun Modifier.cardShaderSurface(spec: CardSurfaceSpec, tiltProvider: () -> Offset, cornerRadius: Dp = 24.dp, animateTime: Boolean = false, morphTransitions: Boolean = true, liveColorsProvider: (() -> List<Color>?)? = null, snapToken: Int = 0): Modifier {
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

private fun shaderModeIndex(shader: CardShader): Float = when (shader) {
  CardShader.MESH -> 0f
  CardShader.SILK -> 1f
  CardShader.ORBS -> 2f
  CardShader.FLUID -> 3f
  CardShader.METALLIC -> 4f
}

private fun finishModeIndex(finish: CardFinish): Float = when (finish) {
  CardFinish.ANODIZED_GRAIN -> 0f
  CardFinish.SATIN_MATTE -> 1f
  CardFinish.BRUSHED_METAL -> 2f
  CardFinish.FLUTED_GLASS -> 3f
  CardFinish.LIQUID_GLASS -> 4f
  CardFinish.FROSTED_PEARL -> 5f
  CardFinish.MICRO_WEAVE -> 6f
}
