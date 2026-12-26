package app.cardnest.ui.motion

import kotlin.math.E
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * How a row gives when it is pulled past its first or last item: half as fast as the finger at first, then less and less, never
 * more than [reachPx]. It is worked out from what the finger and the content travel on screen, so a rail that moves many cards for
 * a short drag gives no more at its ends than a row dragged directly.
 *
 * Positions count items. [fingerPx] is how far the finger moves per item, [contentPx] how far the content does.
 */
internal class EdgePull(private val last: Float, private val fingerPx: Float, private val contentPx: Float, reachPx: Float, private val tickPx: Float = 0f, private val onEdge: () -> Unit = {}) {
  private val reach = reachPx / contentPx
  private val follow = FOLLOW * fingerPx / contentPx
  private val rearm = tickPx / fingerPx
  private var tickedEnd: Float? = null
  private var beganEnd: Float? = null

  /** Where the row is drawn for a finger at [raw]. */
  fun shown(raw: Float): Float {
    val edge = raw.coerceIn(0f, last)
    val pulled = (raw - edge) * follow
    return edge + pulled * reach / (reach + abs(pulled))
  }

  /** The finger position that draws the row at [shown], so a row caught while it springs back does not jump. */
  fun raw(shown: Float): Float {
    val edge = shown.coerceIn(0f, last)
    val given = (shown - edge).coerceIn(-reach * 0.95f, reach * 0.95f)
    beganEnd = endAt(shown)
    tickedEnd = beganEnd.takeIf { given != 0f }
    return edge + given * reach / (reach - abs(given)) / follow
  }

  /** Same as [shown], and calls [onEdge] once per visit to an end: on reaching its item, or on pulling if the drag began there. */
  fun drag(raw: Float): Float {
    val pastPx = abs(raw - raw.coerceIn(0f, last)) * fingerPx
    // An end counts as left only once the finger is clearly away from it, or a trembling finger would knock again and again.
    if (tickedEnd.let { it != null && abs(raw - it) > 0.5f + rearm && isInside(raw, it) }) tickedEnd = null
    if (beganEnd.let { it != null && abs(raw - it) > 0.5f + rearm && isInside(raw, it) }) beganEnd = null
    val end = endAt(raw)
    if (end != null && end != tickedEnd && (end != beganEnd || pastPx > tickPx)) {
      tickedEnd = end
      onEdge()
    }
    return shown(raw)
  }

  /** For a flick that was let go before it got there. True if [target] is an end this drag has not ticked for. */
  fun isNewEnd(target: Int): Boolean = endAt(target.toFloat()).let { it != null && it != tickedEnd && it != beganEnd }

  /** True while the row rests in the end it has just knocked against. */
  fun isAtTickedEnd(raw: Float): Boolean = tickedEnd.let { it != null && it == endAt(raw) }

  private fun endAt(position: Float): Float? = when {
    position < 0.5f -> 0f
    position > last - 0.5f -> last
    else -> null
  }

  private fun isInside(raw: Float, end: Float) = if (end == 0f) raw > 0f && last > 0f else raw < last

  /** Keeps a flick that ends at the first or last item from shooting past it. */
  fun release(velocity: Float, from: Float, target: Float, stiffness: Float): Float {
    val isOutward = (target <= 0f && velocity < 0f) || (target >= last && velocity > 0f)
    if (!isOutward) return velocity
    val distance = (target - from) * sign(velocity)
    if (distance <= 0f) return 0f
    // The furthest a critically damped spring can pass its target is (v - w * distance) / (e * w).
    val w = sqrt(stiffness)
    val most = w * (distance + E.toFloat() * reach * FLICK_SHARE)
    return velocity.coerceIn(-most, most)
  }

  private companion object {
    const val FOLLOW = 0.5f
    const val FLICK_SHARE = 0.3f
  }
}
