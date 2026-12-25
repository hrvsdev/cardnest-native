package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t

private fun smooth(lo: Double, hi: Double, v: Double): Double {
  val t = ((v - lo) / (hi - lo)).coerceIn(0.0, 1.0)
  return t * t * (3 - 2 * t)
}

private class Lab(val l: Double, val a: Double, val b: Double) {
  val chroma = hypot(a, b)
  val hue = atan2(b, a)

  fun set(shader: RuntimeShader, name: String) {
    shader.setFloatUniform(name, l.toFloat(), a.toFloat(), b.toFloat())
  }
}

private fun lab(red: Double, green: Double, blue: Double): Lab {
  fun linear(x: Double) = x.coerceAtLeast(1e-6).pow(2.2)
  fun root(x: Double) = x.coerceAtLeast(1e-6).pow(1.0 / 3.0)
  val r = linear(red)
  val g = linear(green)
  val b = linear(blue)
  val l = root(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
  val m = root(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
  val s = root(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
  return Lab(
    0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
    1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
    0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
  )
}

private fun Color.toLab() = lab(red.toDouble(), green.toDouble(), blue.toDouble())

private class Arc(private val from: Lab, private val to: Lab) {
  private val delta = to.hue - from.hue
  private val dh = delta - 2 * PI * floor((delta + PI) / (2 * PI))
  private val gate = smooth(0.012, 0.045, minOf(from.chroma, to.chroma))
  private val weight = if (gate > 0.001) gate * (1 - smooth(2.65, 3.12, kotlin.math.abs(dh))) * 0.72 else 0.0

  fun at(t: Double): Lab {
    val c = mix(from.chroma, to.chroma, t)
    val h = from.hue + dh * t
    return Lab(
      mix(from.l, to.l, t),
      mix(mix(from.a, to.a, t), c * cos(h), weight),
      mix(mix(from.b, to.b, t), c * sin(h), weight),
    )
  }

  fun set(shader: RuntimeShader, arc: String, amount: String) {
    shader.setFloatUniform(arc, from.chroma.toFloat(), to.chroma.toFloat(), from.hue.toFloat(), dh.toFloat())
    shader.setFloatUniform(amount, weight.toFloat())
  }
}

// The colour maths every pixel of a card would otherwise repeat, done once per palette.
internal class CardPalette(c0: Color, c1: Color, c2: Color, c3: Color, count: Float) {
  private val w3 = (count.toDouble() - 2.0).coerceIn(0.0, 1.0)
  private val w4 = (count.toDouble() - 3.0).coerceIn(0.0, 1.0)
  private val a = c0.toLab()
  private val b = c1.toLab()
  private val c = c2.toLab()
  private val d = c3.toLab()
  private val ab = Arc(a, b)
  private val bc = Arc(b, c)
  private val cd = Arc(c, d)
  private val x = Arc(ab.at(0.16), a).at(w4)
  private val y = Arc(Arc(b, a).at(0.22), b).at(w4)
  private val z = Arc(Arc(a, c).at(0.42), d).at(w4)
  private val h = bc.at(maxOf(w3, 0.65))
  private val o = cd.at(w4)
  private val xc = Arc(x, c)
  private val yz = Arc(y, z)

  fun applyTo(shader: RuntimeShader) {
    a.set(shader, "uLabA")
    b.set(shader, "uLabB")
    c.set(shader, "uLabC")
    d.set(shader, "uLabD")
    x.set(shader, "uLabX")
    y.set(shader, "uLabY")
    z.set(shader, "uLabZ")
    h.set(shader, "uLabH")
    o.set(shader, "uLabO")
    ab.set(shader, "uArcAB", "uWeightAB")
    bc.set(shader, "uArcBC", "uWeightBC")
    cd.set(shader, "uArcCD", "uWeightCD")
    xc.set(shader, "uArcXC", "uWeightXC")
    yz.set(shader, "uArcYZ", "uWeightYZ")
  }

  companion object {
    fun of(spec: CardSurfaceSpec) = CardPalette(spec.color0, spec.color1, spec.color2, spec.color3, spec.colorCount.toFloat())
  }
}

// Holds the last palette, so a card whose colours are at rest does not redo the maths every frame.
internal class CardPaletteCache {
  private var c0 = Color.Unspecified
  private var c1 = Color.Unspecified
  private var c2 = Color.Unspecified
  private var c3 = Color.Unspecified
  private var count = 0f
  private var palette: CardPalette? = null

  fun get(c0: Color, c1: Color, c2: Color, c3: Color, count: Float): CardPalette {
    val cached = palette
    if (cached != null && c0 == this.c0 && c1 == this.c1 && c2 == this.c2 && c3 == this.c3 && count == this.count) return cached
    this.c0 = c0
    this.c1 = c1
    this.c2 = c2
    this.c3 = c3
    this.count = count
    return CardPalette(c0, c1, c2, c3, count).also { palette = it }
  }
}
