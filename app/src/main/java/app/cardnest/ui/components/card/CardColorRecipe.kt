package app.cardnest.ui.components.card

import androidx.compose.ui.graphics.Color
import app.cardnest.domain.model.CardShader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

data class Oklch(
  val l: Float,
  val c: Float,
  val h: Float,
)

data class ColorRecipeCoordinates(
  val hue: Float,
  val depth: Float,
  val pigment: Float,
  val separation: Float,
)

data class CardColorRecipe(
  val sourceColors: List<Long>,
  val shader: CardShader,
  val sourceStops: List<Oklch>,
  val sourceRanks: List<Float>,
  val sourceHueOffsets: List<Float>,
  val sourceGamutFill: List<Float>,
  val bodyIndex: Int,
  val glowIndex: Int,
  val origin: ColorRecipeCoordinates,
  val coordinates: ColorRecipeCoordinates,
  val clearResidualOffsets: Boolean = false,
) {
  val hasResidualOffsets: Boolean
    get() = !clearResidualOffsets && abs(origin.separation) < 1e-4f && sourceHueOffsets.any { abs(it) > 1.5f }

  val isAtOrigin: Boolean
    get() = !clearResidualOffsets &&
      abs(wrap180(coordinates.hue - origin.hue)) < 0.02f &&
      abs(coordinates.depth - origin.depth) < 1e-4f &&
      abs(coordinates.pigment - origin.pigment) < 1e-4f &&
      abs(coordinates.separation - origin.separation) < 1e-4f

  fun withCoordinates(hue: Float = coordinates.hue, depth: Float = coordinates.depth, pigment: Float = coordinates.pigment, separation: Float = coordinates.separation, clearResiduals: Boolean = clearResidualOffsets): CardColorRecipe = copy(
    coordinates = ColorRecipeCoordinates(
      hue = wrap360(hue),
      depth = depth.coerceIn(0f, 1f),
      pigment = pigment.coerceIn(0f, 1f),
      separation = separation.coerceIn(-1f, 1f),
    ),
    clearResidualOffsets = clearResiduals,
  )

  fun resetToOrigin(): CardColorRecipe = copy(
    coordinates = origin,
    clearResidualOffsets = false,
  )

  fun alignHues(): CardColorRecipe = copy(
    coordinates = coordinates.copy(separation = 0f),
    clearResidualOffsets = true,
  )

  fun withShader(newShader: CardShader): CardColorRecipe {
    if (newShader == shader) return this

    val n = sourceStops.size
    if (n == 0) return copy(shader = newShader)

    val newGlowIndex = computeGlowIndex(n, newShader, bodyIndex)
    val glowStop = sourceStops[newGlowIndex]
    val newS0 = if (glowStop.c < ACHROMATIC_ANCHOR_THRESHOLD || newGlowIndex == bodyIndex) {
      0f
    } else {
      (wrap180(glowStop.h - origin.hue) / 180f).coerceIn(-1f, 1f)
    }

    val updatedCoordinates = if (isAtOrigin) {
      coordinates.copy(separation = newS0)
    } else {
      coordinates
    }

    return copy(
      shader = newShader,
      glowIndex = newGlowIndex,
      origin = origin.copy(separation = newS0),
      coordinates = updatedCoordinates,
    )
  }

  fun evaluateOklchStops(): List<Oklch> {
    if (isAtOrigin) return sourceStops

    val n = sourceStops.size
    if (n == 0) return sourceStops

    val d = coordinates.depth
    val d0 = origin.depth
    val p = coordinates.pigment
    val p0 = origin.pigment
    val s = coordinates.separation
    val s0 = origin.separation
    val h = coordinates.hue

    val weights = separationWeights(n, shader, bodyIndex, glowIndex)

    return List(n) { i ->
      val stop = sourceStops[i]
      val r = sourceRanks[i]
      val li = when {
        abs(d - d0) < 1e-5f -> stop.l
        d < d0 -> {
          val t = if (d0 > 1e-5f) ((d0 - d) / d0).coerceIn(0f, 1f) else 0f
          val darkTarget = min(stop.l, 0.16f + 0.21f * r)
          lerpFloat(stop.l, darkTarget, t)
        }
        else -> {
          val t = if (1f - d0 > 1e-5f) ((d - d0) / (1f - d0)).coerceIn(0f, 1f) else 0f
          val lightTarget = max(stop.l, 0.78f + 0.17f * r)
          lerpFloat(stop.l, lightTarget, t)
        }
      }.coerceIn(0.02f, 0.98f)

      val ai = sourceHueOffsets[i]
      val wi = weights[i]
      val offset = if (n == 1) {
        0f
      } else if (clearResidualOffsets) {
        MAX_SEPARATION_DEG * s * wi
      } else if (abs(s0) < 1e-4f) {
        MAX_SEPARATION_DEG * s * wi + ai * (1f - abs(s)).coerceIn(0f, 1f)
      } else if (s * s0 >= 0f) {
        val absS = abs(s)
        val absS0 = abs(s0)
        if (absS <= absS0) {
          ai * (absS / absS0)
        } else if (absS0 >= 0.999f) {
          ai
        } else {
          val u = ((absS - absS0) / (1f - absS0)).coerceIn(0f, 1f)
          val outwardMag = max(abs(ai), MAX_SEPARATION_DEG * wi)
          val endpoint = sign(s0) * outwardMag
          lerpFloat(ai, endpoint, u)
        }
      } else {
        MAX_SEPARATION_DEG * s * wi
      }

      val hi = wrap360(h + offset)
      val qi = sourceGamutFill[i]
      val qTarget = when {
        abs(p - p0) < 1e-5f -> qi
        p < p0 -> if (p0 > 1e-5f) qi * (p / p0) else 0f
        else -> {
          val u = if (1f - p0 > 1e-5f) ((p - p0) / (1f - p0)).coerceIn(0f, 1f) else 0f
          val slotTarget = TARGET_PIGMENT_FRACTIONS[i.coerceAtMost(TARGET_PIGMENT_FRACTIONS.lastIndex)]
          lerpFloat(qi, max(qi, slotTarget), u)
        }
      }.coerceIn(0f, 1f)

      val ci = qTarget * maxChromaInSrgb(li, hi)
      Oklch(li, ci, hi)
    }
  }

  fun evaluateColors(): List<Long> {
    if (isAtOrigin) return sourceColors

    val stops = evaluateOklchStops()
    if (stops.isEmpty()) return sourceColors

    return stops.map { oklchToPackedArgb(it.l, it.c, it.h) }
  }

  fun evaluateComposeColors(): List<Color> = evaluateColors().map { Color(it) }

  companion object {
    const val MAX_SEPARATION_DEG = 78f
    private const val ACHROMATIC_ANCHOR_THRESHOLD = 0.015f
    private const val ACHROMATIC_STOP_THRESHOLD = 0.010f
    private val TARGET_PIGMENT_FRACTIONS = floatArrayOf(0.52f, 0.68f, 0.82f, 0.62f)

    fun fromColors(colors: List<Long>, shader: CardShader, fallbackHue: Float = 80f): CardColorRecipe {
      val safeColors = if (colors.isEmpty()) listOf(0xFF0B0D14, 0xFF242B3A, 0xFF7B8AA6) else colors.take(4)
      val n = safeColors.size
      val decoded = safeColors.map { packedArgbToOklch(it) }

      val bodyIndex = if (n >= 2 && decoded[1].c > decoded[0].c) 1 else 0
      val glowIndex = computeGlowIndex(n, shader, bodyIndex)

      val bodyStop = decoded[bodyIndex]
      val h0 = if (bodyStop.c >= ACHROMATIC_ANCHOR_THRESHOLD) {
        bodyStop.h
      } else {
        val mostChromatic = decoded.maxByOrNull { it.c }
        if (mostChromatic != null && mostChromatic.c >= ACHROMATIC_ANCHOR_THRESHOLD) {
          mostChromatic.h
        } else {
          wrap360(fallbackHue)
        }
      }

      val normalizedStops = decoded.map { stop ->
        if (stop.c < ACHROMATIC_STOP_THRESHOLD) stop.copy(h = h0) else stop
      }

      val d0 = (normalizedStops.sumOf { it.l.toDouble() } / n.toDouble()).toFloat().coerceIn(0f, 1f)
      val gamutFills = normalizedStops.map { stop ->
        val cMax = maxChromaInSrgb(stop.l, stop.h)
        if (cMax <= 1e-5f) 0f else (stop.c / cMax).coerceIn(0f, 1f)
      }

      val p0 = (gamutFills.maxOrNull() ?: 0f).coerceIn(0f, 1f)
      val glowStop = normalizedStops[glowIndex]
      val s0 = if (glowStop.c < ACHROMATIC_ANCHOR_THRESHOLD || glowIndex == bodyIndex) {
        0f
      } else {
        (wrap180(glowStop.h - h0) / 180f).coerceIn(-1f, 1f)
      }

      val hueOffsets = normalizedStops.map { stop ->
        if (stop.c < ACHROMATIC_STOP_THRESHOLD) 0f else wrap180(stop.h - h0)
      }

      val sortedIndices = (0 until n).sortedWith(compareBy<Int> { normalizedStops[it].l }.thenBy { it })
      val ranks = FloatArray(n)

      if (n == 1) {
        ranks[0] = 0.5f
      } else {
        sortedIndices.forEachIndexed { rankPos, stopIdx ->
          ranks[stopIdx] = rankPos.toFloat() / (n - 1).toFloat()
        }
      }

      val origin = ColorRecipeCoordinates(
        hue = wrap360(h0),
        depth = d0,
        pigment = p0,
        separation = s0,
      )

      return CardColorRecipe(
        sourceColors = safeColors,
        shader = shader,
        sourceStops = normalizedStops,
        sourceRanks = ranks.toList(),
        sourceHueOffsets = hueOffsets,
        sourceGamutFill = gamutFills,
        bodyIndex = bodyIndex,
        glowIndex = glowIndex,
        origin = origin,
        coordinates = origin,
      )
    }

    fun packedArgbToOklch(argb: Long): Oklch {
      val r = srgbToLinear(((argb shr 16) and 0xFF) / 255f)
      val g = srgbToLinear(((argb shr 8) and 0xFF) / 255f)
      val b = srgbToLinear((argb and 0xFF) / 255f)

      val l = 0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b
      val m = 0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b
      val s = 0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b

      val l_ = cbrtFloat(l)
      val m_ = cbrtFloat(m)
      val s_ = cbrtFloat(s)

      val okL = 0.2104542553f * l_ + 0.7936177850f * m_ - 0.0040720468f * s_
      val okA = 1.9779984951f * l_ - 2.4285922050f * m_ + 0.4505937099f * s_
      val okB = 0.0259040371f * l_ + 0.7827717662f * m_ - 0.8086757660f * s_

      val c = sqrt(okA * okA + okB * okB)
      val h = wrap360((atan2(okB.toDouble(), okA.toDouble()) * 180.0 / PI).toFloat())
      return Oklch(okL.coerceIn(0f, 1f), c, h)
    }

    fun oklchToPackedArgb(l: Float, c: Float, hDeg: Float): Long {
      val rad = hDeg * (PI / 180.0)
      val a = (c * cos(rad)).toFloat()
      val b = (c * sin(rad)).toFloat()

      val l_ = l + 0.3963377774f * a + 0.2158037573f * b
      val m_ = l - 0.1055613458f * a - 0.0638541728f * b
      val s_ = l - 0.0894841775f * a - 1.2914855480f * b

      val l3 = l_ * l_ * l_
      val m3 = m_ * m_ * m_
      val s3 = s_ * s_ * s_

      val rLin = +4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3
      val gLin = -1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3
      val bLin = -0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3

      val ri = (linearToSrgb(rLin).coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
      val gi = (linearToSrgb(gLin).coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
      val bi = (linearToSrgb(bLin).coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)

      return 0xFF000000L or (ri.toLong() shl 16) or (gi.toLong() shl 8) or bi.toLong()
    }

    fun maxChromaInSrgb(l: Float, hDeg: Float): Float {
      if (l <= 0.0005f || l >= 0.9995f) return 0f

      val rad = hDeg * (PI / 180.0)
      val cosH = cos(rad).toFloat()
      val sinH = sin(rad).toFloat()

      var lo = 0f
      var hi = 0.45f

      repeat(14) {
        val mid = (lo + hi) * 0.5f
        val a = mid * cosH
        val b = mid * sinH

        val l_ = l + 0.3963377774f * a + 0.2158037573f * b
        val m_ = l - 0.1055613458f * a - 0.0638541728f * b
        val s_ = l - 0.0894841775f * a - 1.2914855480f * b

        val l3 = l_ * l_ * l_
        val m3 = m_ * m_ * m_
        val s3 = s_ * s_ * s_

        val rLin = +4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3
        val gLin = -1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3
        val bLin = -0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3

        val inside = rLin in 0f..1f && gLin in 0f..1f && bLin in 0f..1f
        if (inside) lo = mid else hi = mid
      }

      return lo
    }

    fun wrap360(deg: Float): Float {
      val rem = deg % 360f
      val wrapped = if (rem < 0f) rem + 360f else rem
      return if (wrapped >= 360f) 0f else wrapped
    }

    fun wrap180(deg: Float): Float {
      var d = wrap360(deg)
      if (d > 180f) d -= 360f
      return if (abs(d + 180f) < 1e-4f) 180f else d
    }

    private fun computeGlowIndex(n: Int, shader: CardShader, bodyIndex: Int): Int = when {
      n <= 1 -> 0
      n == 2 -> 1 - bodyIndex
      shader == CardShader.METALLIC -> 2
      else -> n - 1
    }

    private fun separationWeights(n: Int, shader: CardShader, bodyIndex: Int, glowIndex: Int): FloatArray {
      val w = FloatArray(n)

      if (shader == CardShader.METALLIC) {
        val base = floatArrayOf(0f, 0.25f, 1f, 0.70f)
        for (i in 0 until n) w[i] = base[i.coerceAtMost(base.lastIndex)]
      } else {
        when (n) {
          1 -> w[0] = 0f
          2 -> {
            w[0] = 0f
            w[1] = 1f
          }
          3 -> {
            w[0] = 0f
            w[1] = 0.50f
            w[2] = 1f
          }
          else -> {
            w[0] = 0f
            w[1] = 0.25f
            w[2] = 0.75f
            w[3] = 1f
          }
        }
      }

      w[bodyIndex.coerceIn(0, n - 1)] = 0f
      if (glowIndex != bodyIndex && glowIndex in 0 until n) {
        w[glowIndex] = 1f
      }

      return w
    }

    private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun cbrtFloat(x: Float): Float = if (x <= 0f) 0f else x.toDouble().pow(1.0 / 3.0).toFloat()

    private fun srgbToLinear(c: Float): Float = if (c <= 0.04045f) {
      c / 12.92f
    } else {
      ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }

    private fun linearToSrgb(c: Float): Float {
      val v = max(0f, min(1f, c))
      return if (v <= 0.0031308f) {
        v * 12.92f
      } else {
        (1.055f * v.toDouble().pow(1.0 / 2.4) - 0.055f).toFloat()
      }
    }
  }
}
