package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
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
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language

// Drift eases back and forth inside a bounded range, so it can also be wound down to zero without a visible spin.
private const val SHADER_DRIFT_RANGE_SEC = 14f
private const val SHADER_DRIFT_MIN_STEP_NANOS = 14_000_000L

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

float3 blendOklab3(float3 o0, float3 o1, float3 o2, float w1, float w2) {
  float3 base = mixOklab(o0, o1, w1);
  return mixOklab(base, o2, w2);
}

float3 paletteSample(float t, float3 o0, float3 o1, float3 o2, float3 o3) {
  // Smooth C-infinity de Casteljau Bezier in OKLab (zero Mach-band seams at stop boundaries).
  t = clamp(t, 0.0, 1.0);
  float3 r01 = mixOklab(o0, o1, t);
  float3 r12 = mixOklab(o1, o2, t);
  float3 r23 = mixOklab(o2, o3, t);

  float3 p3 = mixOklab(r01, r12, t);
  float3 s123 = mixOklab(r12, r23, t);
  float3 p4 = mixOklab(p3, s123, t);

  float w3 = clamp(uColorCount - 2.0, 0.0, 1.0);
  float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
  return mix(mix(r01, p3, w3), p4, w4);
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

    float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
    float3 cTL = mixOklab(mixOklab(o0, o1, 0.16), o0, w4);
    float3 cTR = o2;
    float3 cBL = mixOklab(mixOklab(o1, o0, 0.22), o1, w4);
    float3 cBR = mixOklab(mixOklab(o0, o2, 0.42), o3, w4);
    float3 topRow = mixOklab(cTL, cTR, sx);
    float3 botRow = mixOklab(cBL, cBR, sx);
    return mixOklab(topRow, botRow, sy);
  }

  if (mode < 1.5) {
    // 1. Horizon: ultra-minimal, calm architectural horizon sweep with a barely-curved atmospheric band.
    float w3 = clamp(uColorCount - 2.0, 0.0, 1.0);
    float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
    float slope = 0.09 * sin(seedPhase * 0.7);
    float arc = (uv.x - 0.5) * (uv.x - 0.5) * mix(0.20, -0.14, 0.5 + 0.5 * cos(seedPhase));
    float horizonY = 0.54 + 0.06 * sin(seedPhase + t * 0.20) + tiltShift.y * 0.65;
    float dy = uv.y - (horizonY + (uv.x - 0.5) * slope + arc);

    float upperT = smoothstep(-0.56, 0.0, dy);
    float lowerT = smoothstep(0.0, 0.52, dy);
    float3 skyCol = mixOklab(o0, o1, upperT * 0.85);
    float3 groundCol = mixOklab(o1, o0, lowerT * 0.72);
    float3 baseCol = mixOklab(skyCol, groundCol, smoothstep(-0.14, 0.14, dy));

    float band = exp(-dy * dy * 7.5);
    float coreGlow = exp(-dy * dy * 22.0);
    float3 midBandCol = mixOklab(o1, o2, max(w3, 0.65));
    float3 col = mixOklab(baseCol, midBandCol, band * mix(0.84, 0.72, uLightCard));
    if (w4 > 0.001) {
      col = mixOklab(col, o3, coreGlow * 0.64 * w4);
    }
    return col;
  }

  if (mode < 2.5) {
    // 2. Orbs: calm diffused atmospheric color clouds drifting gently (zero harsh specular cores).
    float3 lab = mixOklab(o0, o1, smoothstep(-0.90, 0.90, p.x * 0.48 - p.y * 0.40) * 0.36);
    float2 c1 = float2(-0.34 + 0.12 * sin(uSeed + t * 0.40), 0.16 + 0.10 * cos(uSeed * 1.3 - t * 0.32)) + tiltShift * 0.32;
    float2 c2 = float2(0.32 + 0.12 * cos(uSeed * 0.9 - t * 0.45), -0.10 + 0.10 * sin(uSeed * 1.1 + t * 0.35)) - tiltShift * 0.52;
    float2 c3 = float2(0.02 + 0.14 * sin(uSeed * 1.6 + t * 0.28), 0.20 * cos(uSeed * 0.7)) - tiltShift * 0.68;

    float d1 = length(p - c1);
    float d2 = length(p - c2);
    float d3 = length(p - c3);

    float orb1 = exp(-d1 * d1 * 2.8) * 0.64;
    float orb2 = exp(-d2 * d2 * 3.8) * 0.70;
    float orb3 = exp(-d3 * d3 * 5.2) * 0.66;

    float w3 = clamp(uColorCount - 2.0, 0.0, 1.0);
    float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
    lab = mixOklab(lab, o1, orb1);
    if (w3 > 0.001) lab = mixOklab(lab, o2, orb2 * w3);
    float3 accentOrb = mixOklab(o2, o3, w4);
    lab = mixOklab(lab, accentOrb, orb3 * max(w3, 0.55));
    return lab;
  }

  if (mode < 3.5) {
    // 3. Liquid (Fluid): calm, silky low-frequency laminar flow (02406ac baseline with AGSL pow guard).
    float2 q = p * 1.18 + tiltShift * 0.55;
    float eps = 0.018;
    float h0 = liquidField(q, uSeed, t);
    float hx = liquidField(q + float2(eps, 0.0), uSeed, t);
    float hy = liquidField(q + float2(0.0, eps), uSeed, t);

    float3 n = normalize(float3(-(hx - h0) / eps * 0.30, -(hy - h0) / eps * 0.30, 1.0));
    float3 lightDir = normalize(float3(-0.36 + uTilt.x * 0.55, -0.32 + uTilt.y * 0.45, 1.0));
    float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));
    float crestSpec = pow(max(dot(n, halfVec), 1e-6), 16.0);
    float contour = dot(n, lightDir) * 0.5 + 0.5;

    float sweep = smoothstep(-0.96, 0.96, h0 * 0.88 + q.x * 0.26 - q.y * 0.18);
    float3 col = paletteSample(sweep, o0, o1, o2, o3);
    col.x = clamp(col.x + max(contour - 0.45, 0.0) * 0.032 + crestSpec * 0.048, 0.04, 0.96);
    return col;
  }

  // Clean sculptural studio light sweep (directional brushed hairlines belong exclusively to Brushed finish).
  float2 c = uv - float2(0.5 + uTilt.x * 0.22, 0.5 + uTilt.y * 0.18);
  float diagA = c.x * 0.86 + c.y * 0.51;
  float diagB = c.x * 0.42 - c.y * 0.90;

  // Sleek beam tightness on light cards keeps bold metallic punch without washing half the card in flat white.
  float beamTight = mix(22.0, 21.0, uLightCard);
  float primaryBeam = exp(-diagA * diagA * beamTight);
  float sharpCore = exp(-diagA * diagA * 68.0) * mix(0.32, 0.36, uLightCard);
  float counterSweep = exp(-(diagB + 0.14) * (diagB + 0.14) * 24.0) * mix(0.24, 0.26, uLightCard);
  float baseGrad = smoothstep(0.0, 1.0, uv.x * 0.55 + uv.y * 0.45);

  float highlightMix = clamp(primaryBeam * 0.66 + sharpCore + counterSweep, 0.0, mix(1.0, 0.92, uLightCard));
  return blendOklab3(o0, o1, o2, clamp(baseGrad * 0.82, 0.0, 1.0), highlightMix);
}

float3 evalShaderMorphed(float2 uv, float aspect, float3 o0, float3 o1, float3 o2, float3 o3, float2 tiltShift) {
  float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
  float3 labCurr = evalShader(uShaderMode, uv, p, o0, o1, o2, o3, tiltShift);
  if (uShaderMorph < 0.995 && abs(uPrevShader - uShaderMode) > 0.5) {
    float3 labPrev = evalShader(uPrevShader, uv, p, o0, o1, o2, o3, tiltShift);
    return mix(labPrev, labCurr, uShaderMorph);
  }
  return labCurr;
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
  float coverage;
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
  float sunburstW = finishWeight(3.0);
  float crystalW = finishWeight(4.0);
  float frostedW = finishWeight(5.0);
  float pearlW = finishWeight(6.0);
  float weaveW = finishWeight(7.0);

  float3 o0 = linearToOklab(srgbToLinear(uColor0));
  float3 o1 = linearToOklab(srgbToLinear(uColor1));
  float3 o2 = linearToOklab(srgbToLinear(uColor2));
  float3 o3 = linearToOklab(srgbToLinear(uColor3));

  float2 tiltShift = uTilt * 0.09;
  float3 lab = evalShaderMorphed(uv, aspect, o0, o1, o2, o3, tiltShift);

  // 5. Frosted Glass: multi-tap optical diffusion softening the color field behind etched glass.
  if (frostedW > 0.04) {
    float r = 0.036 * frostedW;
    float2 oA = float2(r, r * 0.65);
    float2 oB = float2(-r * 0.85, r * 0.78);
    float3 b0 = evalShaderMorphed(clamp(uv + oA, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    float3 b1 = evalShaderMorphed(clamp(uv - oA, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    float3 b2 = evalShaderMorphed(clamp(uv + oB, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    float3 b3 = evalShaderMorphed(clamp(uv - oB, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    float3 diffused = lab * 0.24 + (b0 + b1 + b2 + b3) * 0.19;
    lab = mix(lab, diffused, frostedW);
  }

  // 6. Pearl: untouched 02406ac mother-of-pearl iridescence.
  if (pearlW > 0.005) {
    float theta = (rawUv.x - 0.5) * 1.45 + (rawUv.y - 0.5) * 0.95 + uTilt.x * 0.72 + uTilt.y * 0.48;
    float film = theta * 3.6 + uSeed * 1.4;
    float fresnelBand = 0.5 + 0.5 * cos(theta * 2.1);
    float2 iridShift = float2(cos(film), sin(film + 0.65)) * (0.030 * (0.55 + 0.45 * fresnelBand));
    lab.y += iridShift.x * pearlW;
    lab.z += iridShift.y * pearlW;
    lab.x = clamp(lab.x + fresnelBand * 0.038 * pearlW, 0.04, 0.96);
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
  float hairA = gnoise(float2(rawUv.x * 14.0 + uSeed * 5.0, rawUv.y * 260.0 + uSeed * 17.0));
  float hairB = gnoise(float2(rawUv.x * 32.0, rawUv.y * 520.0));
  float hair = (hairA * 0.62 + hairB * 0.38 - 0.5);

  float2 bc = rawUv - float2(0.5 + uTilt.x * 0.24, 0.5 + uTilt.y * 0.17);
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
private const val CARD_SURFACE_ONLY_AGSL = CARD_SLAB_COMMON_AGSL + """
half4 main(float2 fragCoord) {
  SlabSample slab = evalCardSlab(fragCoord);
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
private const val FINISH_SPECIMEN_AGSL = CARD_SLAB_COMMON_AGSL + """
uniform float uMagnify;
uniform float uShowRim;

float3 evalSpecimenBaseLab(float2 uv, float aspect, float3 o0, float3 o1, float3 o2, float3 o3, float2 tiltShift) {
  float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
  return evalShader(uShaderMode, uv, p, o0, o1, o2, o3, tiltShift);
}

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;
  float aspect = res.x / res.y;

  float3 o0 = linearToOklab(srgbToLinear(uColor0));
  float3 o1 = linearToOklab(srgbToLinear(uColor1));
  float3 o2 = linearToOklab(srgbToLinear(uColor2));
  float3 o3 = linearToOklab(srgbToLinear(uColor3));

  float2 tiltShift = uTilt * 0.09;
  float3 lab = evalSpecimenBaseLab(uv, aspect, o0, o1, o2, o3, tiltShift);

  // 5. Frosted Glass: multi-tap optical diffusion softening the underlying field.
  if (abs(uFinishMode - 5.0) < 0.5) {
    float r = mix(0.036, 0.056, uMagnify);
    float2 oA = float2(r, r * 0.65);
    float2 oB = float2(-r * 0.85, r * 0.78);
    float3 b0 = evalSpecimenBaseLab(clamp(uv + oA, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    float3 b1 = evalSpecimenBaseLab(clamp(uv - oA, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    float3 b2 = evalSpecimenBaseLab(clamp(uv + oB, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    float3 b3 = evalSpecimenBaseLab(clamp(uv - oB, float2(0.0), float2(1.0)), aspect, o0, o1, o2, o3, tiltShift);
    lab = lab * 0.20 + (b0 + b1 + b2 + b3) * 0.20;
  }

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
  }
}

@Composable
internal fun rememberCardShaderState(spec: CardSurfaceSpec, animateTime: Boolean = false, morphTransitions: Boolean = true, snapToken: Int = 0): CardShaderState {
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

  val timeState = remember { mutableFloatStateOf(0f) }
  val elapsedSeconds = remember { mutableFloatStateOf(0f) }

  LaunchedEffect(animateTime) {
    // Pausing holds the current pattern in place. Resetting it to zero made the card jump on every touch.
    if (!animateTime) return@LaunchedEffect

    var lastNanos = withFrameNanos { it }

    while (true) {
      withFrameNanos { frameNanos ->
        // The drift is too slow to need 120 steps a second, and each one redraws the whole card.
        if (frameNanos - lastNanos < SHADER_DRIFT_MIN_STEP_NANOS) return@withFrameNanos
        elapsedSeconds.floatValue += (frameNanos - lastNanos) / 1_000_000_000f
        lastNanos = frameNanos
        timeState.floatValue = SHADER_DRIFT_RANGE_SEC * sin(elapsedSeconds.floatValue / SHADER_DRIFT_RANGE_SEC)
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

internal fun applyStaticCardSlabUniforms(
  shader: RuntimeShader,
  spec: CardSurfaceSpec,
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
}

// Drawing copies the uniforms, so every still card can share one compiled shader. Compiling one per card costs several
// milliseconds each and shows up as a hitch when a card appears or is selected. Main thread only.
private val staticSurfaceShader by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(CARD_SURFACE_ONLY_AGSL) }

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
  val shader = staticSurfaceShader
  val brush = remember(shader) { ShaderBrush(shader) }

  return drawBehind {
    if (size.width <= 0f || size.height <= 0f || !isVisibleProvider()) return@drawBehind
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
      // Only a recessed card follows the dock colour. Reading it always would redraw every card on each frame of a room change.
      recessColor = if (recessAlpha > 0f) recessColorProvider() else Color.Black,
      backShade = backShadeProvider(),
    )
    drawRect(brush = brush)
  }
}

private val specimenShader by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(FINISH_SPECIMEN_AGSL) }

@Composable
fun Modifier.finishSpecimenSurface(spec: CardSurfaceSpec, tiltProvider: () -> Offset, cornerRadius: Dp = 16.dp, magnify: Float = 1f, showRim: Boolean = false): Modifier {
  val shader = specimenShader
  val brush = remember(shader) { ShaderBrush(shader) }

  return drawBehind {
    if (size.width <= 0f || size.height <= 0f) return@drawBehind
    val tilt = tiltProvider()
    applyStaticSpecimenUniforms(shader, spec, size.width, size.height, cornerRadius.toPx(), tilt)
    shader.setFloatUniform("uMagnify", magnify)
    shader.setFloatUniform("uShowRim", if (showRim) 1f else 0f)
    drawRect(brush = brush)
  }
}

private fun applyStaticSpecimenUniforms(shader: RuntimeShader, spec: CardSurfaceSpec, widthPx: Float, heightPx: Float, cornerRadiusPx: Float, tilt: Offset) {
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
