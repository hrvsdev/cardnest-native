package app.cardnest.ui.components.card

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Where a turning card comes to rest, counted in half turns: even ones show the front, odd ones the back. The card always knows
 * which half turn it belongs to, so catching it halfway cannot leave it on a face nobody asked for.
 */
internal object CardFlip {
  const val DEGREES_PER_WIDTH = 145f
  const val COMMIT_DEGREES = 35f
  const val FLICK_DEGREES_PER_SEC = 300f
  const val MAX_DEGREES_PER_SEC = 900f

  // A quick jab with no travel is a tap that slipped, not a flick.
  private const val MIN_FLICK_DEGREES = 7f

  // Closer than this the card counts as lying on that face, even while it still settles.
  private const val LYING_DEGREES = 45f

  fun isBack(halfTurns: Int): Boolean = halfTurns.mod(2) == 1

  /** Turns to a face asked for with a button or a tap. A card at rest always turns forward, a turning one takes the shorter way. */
  fun restForFace(angle: Float, home: Int, wantsBack: Boolean): Int {
    if (isBack(home) == wantsBack) return home
    if (abs(angle - home * 180f) < LYING_DEGREES) return home + 1
    val nearest = (angle / 180f).roundToInt()
    if (isBack(nearest) == wantsBack) return nearest
    return if (angle >= nearest * 180f) nearest + 1 else nearest - 1
  }

  /** Where the card goes when a finger lets go of it. */
  fun restAfterDrag(startAngle: Float, home: Int, draggedDegrees: Float, degreesPerSec: Float): Int {
    val isFlick = abs(degreesPerSec) > FLICK_DEGREES_PER_SEC && abs(draggedDegrees) > MIN_FLICK_DEGREES
    if (!isFlick && abs(draggedDegrees) < COMMIT_DEGREES) return home

    val direction = sign(if (isFlick) degreesPerSec else draggedDegrees)
    if (abs(startAngle - home * 180f) < LYING_DEGREES) {
      // Thrown back the way it came.
      if (direction != sign(draggedDegrees)) return home
      return home + direction.toInt()
    }

    // Caught while turning: on to the next flat face that way. Dragging a little past flat still means that face, not another turn.
    val end = startAngle + draggedDegrees
    return if (direction > 0f) {
      maxOf(ceil((end - COMMIT_DEGREES) / 180f).toInt(), floor(startAngle / 180f).toInt() + 1)
    } else {
      minOf(floor((end + COMMIT_DEGREES) / 180f).toInt(), ceil(startAngle / 180f).toInt() - 1)
    }
  }
}
