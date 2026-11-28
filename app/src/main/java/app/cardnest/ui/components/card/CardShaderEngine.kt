package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import org.intellij.lang.annotations.Language

private fun <T> fluidMorphSpring() = spring<T>(
  dampingRatio = Spring.DampingRatioNoBouncy,
  stiffness = 135f,
)

@Language("AGSL")
private const val CARD_SURFACE_AGSL = """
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
  if (uColorCount <= 2.5) return mixOklab(o0, o1, t);
  if (uColorCount <= 3.5) {
    float s = t * 2.0;
    return s < 1.0 ? mixOklab(o0, o1, s) : mixOklab(o1, o2, s - 1.0);
  }
  float s = t * 3.0;
  if (s < 1.0) return mixOklab(o0, o1, s);
  if (s < 2.0) return mixOklab(o1, o2, s - 1.0);
  return mixOklab(o2, o3, s - 2.0);
}

float3 evalShader(float mode, float2 uv, float2 p, float3 o0, float3 o1, float3 o2, float3 o3, float2 tiltShift) {
  float t = uTime * 0.16;
  float seedPhase = uSeed * 6.283185;

  if (mode < 0.5) {
    // MESH: sculpted warm ceramic / luminous multi-pole OKLab field (preserves Sandstone Matte glow)
    float2 n1 = float2(0.20 + 0.12 * sin(seedPhase + t * 0.5), 0.24 + 0.12 * cos(seedPhase * 0.8 - t * 0.4)) + tiltShift * 0.65;
    float2 n2 = float2(0.56 + 0.12 * cos(seedPhase * 1.3 - t * 0.4), 0.34 + 0.12 * sin(seedPhase + t * 0.35)) - tiltShift * 0.75;
    float2 n3 = float2(0.80 + 0.10 * sin(seedPhase * 1.7 + t * 0.3), 0.80 + 0.10 * cos(seedPhase * 1.1)) + tiltShift * 0.5;

    float w1 = exp(-dot(uv - n1, uv - n1) * 2.5);
    float w2 = exp(-dot(uv - n2, uv - n2) * 3.0);
    float w3 = exp(-dot(uv - n3, uv - n3) * 2.8);
    float drift = fbm(uv * 1.9 + float2(uSeed * 3.2 + t * 0.25, uSeed * 1.7 - t * 0.18)) * 0.20;

    float3 col = blendOklab3(o0, o1, o2, clamp(w1 * 0.78 + w3 * 0.48 + drift, 0.0, 1.0), clamp(w2 * 0.92, 0.0, 1.0));
    if (uColorCount >= 3.5) {
      col = mixOklab(col, o3, clamp(w3 * 0.62, 0.0, 1.0));
    }
    return col;
  }

  if (mode < 1.5) {
    // SILK: smooth continuous sine drapery sampling the full OKLab palette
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
    // ORBS: soft glowing atmospheric pools over silky diagonal base
    float3 lab = mixOklab(o0, o1, smoothstep(-0.65, 0.85, p.x * 0.7 - p.y * 0.6));
    float2 c1 = float2(-0.34 + 0.20 * sin(uSeed + t * 0.5), 0.14 + 0.16 * cos(uSeed * 1.3 - t * 0.4)) + tiltShift * 0.8;
    float2 c2 = float2(0.36 + 0.18 * cos(uSeed * 0.9 - t * 0.6), -0.14 + 0.16 * sin(uSeed * 1.1 + t * 0.4)) - tiltShift * 0.9;
    float2 c3 = float2(0.05 + 0.22 * sin(uSeed * 1.6 + t * 0.3), 0.22 * cos(uSeed * 0.7)) + tiltShift * 0.4;

    float g1 = exp(-dot(p - c1, p - c1) * 3.4);
    float g2 = exp(-dot(p - c2, p - c2) * 3.0);
    float g3 = exp(-dot(p - c3, p - c3) * 3.8);

    lab = mixOklab(lab, o1, g1 * 0.82);
    if (uColorCount >= 2.5) lab = mixOklab(lab, o2, g2 * 0.86);
    if (uColorCount >= 3.5) lab = mixOklab(lab, o3, g3 * 0.80);
    return lab;
  }

  if (mode < 3.5) {
    // FLUID: silky continuous liquid marble flow
    float2 q = float2(
      fbm(p * 1.7 + float2(uSeed * 0.9 + t * 0.25, 1.3)),
      fbm(p * 1.7 + float2(5.2, uSeed * 1.1 - t * 0.2))
    );
    float2 r = float2(
      fbm(p * 1.85 + 1.8 * q + float2(1.7, 9.2) + tiltShift * 0.4),
      fbm(p * 1.85 + 1.8 * q + float2(8.3, 2.8) - tiltShift * 0.4)
    );
    float f = fbm(p * 1.6 + 1.5 * r);
    return paletteSample(smoothstep(0.18, 0.86, f), o0, o1, o2, o3);
  }

  // METALLIC: CNC brushed titanium / champagne with silky dual-band anisotropic highlight beam
  float brushFine = gnoise(float2(uv.x * 16.0 + uSeed * 7.0, uv.y * 230.0 + uSeed * 19.0));
  float brushMicro = gnoise(float2(uv.x * 36.0, uv.y * 440.0));
  float brushed = (brushFine * 0.65 + brushMicro * 0.35 - 0.5) * 0.12;

  float2 c = uv - float2(0.5 + uTilt.x * 0.22, 0.5 + uTilt.y * 0.18);
  float diagA = c.x * 0.86 + c.y * 0.51;
  float diagB = c.x * 0.42 - c.y * 0.90;

  float primaryBeam = exp(-diagA * diagA * 14.0);
  float sharpCore = exp(-diagA * diagA * 52.0) * 0.48;
  float counterSweep = exp(-(diagB + 0.14) * (diagB + 0.14) * 18.0) * 0.36;
  float baseGrad = smoothstep(0.0, 1.0, uv.x * 0.55 + uv.y * 0.45);

  float3 col = blendOklab3(o0, o1, o2, clamp(baseGrad * 0.82 + brushed, 0.0, 1.0), clamp(primaryBeam * 0.74 + sharpCore + counterSweep, 0.0, 1.0));
  col.x = clamp(col.x + brushed * 0.14, 0.0, 1.0);
  return col;
}

float finishWeight(float targetMode) {
  float wPrev = (abs(uPrevFinish - targetMode) < 0.5) ? (1.0 - uFinishMorph) : 0.0;
  float wCurr = (abs(uFinishMode - targetMode) < 0.5) ? uFinishMorph : 0.0;
  return clamp(wPrev + wCurr, 0.0, 1.0);
}

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;
  float aspect = res.x / res.y;

  float grainW = finishWeight(0.0);
  float flutedW = finishWeight(1.0);
  float matteW = finishWeight(2.0);

  // Whisper-soft optical fluted glass refraction
  float fluteSpec = 0.0;
  if (flutedW > 0.005) {
    float flutes = 28.0;
    float phase = fract(uv.x * flutes + uTilt.x * 0.35);
    float refractOffset = sin(phase * 6.2831853) * 0.013 * flutedW;
    uv.x = clamp(uv.x + refractOffset, 0.0, 1.0);

    float hi = max(1e-6, 1.0 - abs(phase - 0.24) * 4.2);
    float lo = max(1e-6, 1.0 - abs(phase - 0.84) * 4.0);
    fluteSpec = (pow(hi, 2.6) * 0.068 - pow(lo, 2.0) * 0.034) * flutedW;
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

  float3 rgb = linearToSrgb(oklabToLinear(lab));

  // Coherent top-left directional studio dome + smooth tilt sheen
  float2 lightCenter = float2(0.28 + uTilt.x * 0.34, 0.24 + uTilt.y * 0.28);
  float distToLight = length((uv - lightCenter) * float2(1.4, 1.0));
  float specPower = grainW * 0.12 + flutedW * 0.10 + matteW * 0.075;
  rgb += float3(exp(-distToLight * distToLight * 2.4) * specPower);
  rgb += float3(fluteSpec);

  // Fine tactile bead-blasted micro-grain
  float micro = hash21(fragCoord + float2(uSeed * 37.0, 11.0)) - 0.5;
  float grainAmp = grainW * (0.034 + 0.020 * uGrain) + flutedW * 0.008 + matteW * 0.018;
  rgb += float3(micro * grainAmp);

  // Subtle physical slab edge depth falloff
  float2 centered = (uv - 0.5) * 2.0;
  float vignette = 1.0 - dot(centered, centered) * (0.065 + matteW * 0.030);
  rgb *= vignette;

  // Clean rounded-box SDF specular edge chamfer
  float boxSdf = sdRoundedBox(fragCoord - res * 0.5, res * 0.5, min(uCornerRadius, min(res.x, res.y) * 0.5));
  float edgeDist = max(0.0, -boxSdf);
  float rimMask = 1.0 - smoothstep(0.0, 2.2, edgeDist);
  float2 rimDir = safeNormalize(uv - float2(0.5), float2(-0.7071, -0.7071));
  float2 lightDir = safeNormalize(lightCenter - float2(0.5), float2(-0.7071, -0.7071));
  float rimAlign = clamp(dot(rimDir, lightDir) * 0.5 + 0.5, 0.0, 1.0);
  rgb += float3(rimMask * (0.05 + pow(max(1e-6, rimAlign), 2.2) * 0.26));

  return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
}
"""

@Composable
fun Modifier.cardShaderSurface(spec: CardSurfaceSpec, tiltProvider: () -> Offset, cornerRadius: Dp = 24.dp, animateTime: Boolean = false, morphTransitions: Boolean = true): Modifier {
  val shader = remember { RuntimeShader(CARD_SURFACE_AGSL) }
  val brush = remember(shader) { ShaderBrush(shader) }

  val color0State = if (morphTransitions) {
    animateColorAsState(spec.color0, fluidMorphSpring(), label = "shaderC0")
  } else {
    rememberUpdatedState(spec.color0)
  }

  val color1State = if (morphTransitions) {
    animateColorAsState(spec.color1, fluidMorphSpring(), label = "shaderC1")
  } else {
    rememberUpdatedState(spec.color1)
  }

  val color2State = if (morphTransitions) {
    animateColorAsState(spec.color2, fluidMorphSpring(), label = "shaderC2")
  } else {
    rememberUpdatedState(spec.color2)
  }

  val color3State = if (morphTransitions) {
    animateColorAsState(spec.color3, fluidMorphSpring(), label = "shaderC3")
  } else {
    rememberUpdatedState(spec.color3)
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

  return drawBehind {
    if (size.width <= 0f || size.height <= 0f) return@drawBehind

    val tilt = tiltProvider()
    val c0 = color0State.value
    val c1 = color1State.value
    val c2 = color2State.value
    val c3 = color3State.value

    shader.setFloatUniform("uSize", size.width, size.height)
    shader.setFloatUniform("uTilt", tilt.x, tilt.y)
    shader.setFloatUniform("uTime", timeState.floatValue)
    shader.setFloatUniform("uSeed", seedState.value)
    shader.setFloatUniform("uGrain", grainState.value)
    shader.setFloatUniform("uCornerRadius", cornerRadius.toPx())
    shader.setFloatUniform("uColorCount", colorCountState.value)
    shader.setFloatUniform("uPrevShader", shaderModeIndex(prevShader))
    shader.setFloatUniform("uShaderMode", shaderModeIndex(currShader))
    shader.setFloatUniform("uShaderMorph", shaderMorph.value)
    shader.setFloatUniform("uPrevFinish", finishModeIndex(prevFinish))
    shader.setFloatUniform("uFinishMode", finishModeIndex(currFinish))
    shader.setFloatUniform("uFinishMorph", finishMorph.value)
    shader.setFloatUniform("uColor0", c0.red, c0.green, c0.blue)
    shader.setFloatUniform("uColor1", c1.red, c1.green, c1.blue)
    shader.setFloatUniform("uColor2", c2.red, c2.green, c2.blue)
    shader.setFloatUniform("uColor3", c3.red, c3.green, c3.blue)
    drawRect(brush = brush)
  }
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
  CardFinish.FLUTED_GLASS -> 1f
  CardFinish.SATIN_MATTE -> 2f
}
