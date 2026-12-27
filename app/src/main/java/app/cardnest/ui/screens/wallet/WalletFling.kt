package app.cardnest.ui.screens.wallet

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Where a swipe through the wallet lands, and how it gets there. Positions count cards and speeds are in cards per second. */
internal object WalletFling {
  // Vertical swipes run longer than the sideways ones in Presets, so a card takes more of the finger here than there.
  const val FINGER_PER_CARD_DP = 140f

  private const val FLICK_SPEED = 3.2f
  private const val HARD_FLICK_SPEED = 13.5f
  private const val CARDS_PER_EXTRA_SPEED = 0.42f
  private const val MOST_EXTRA_CARDS = 10

  // A little over one card still counts as one.
  private const val ONE_CARD_DRAG = 1.15f

  private const val SETTLE_RATE = 20.5f
  private const val ROLL_RATE = 10f
  private const val ROLL_DAMPING = 0.8f
  private const val ROLL_SECONDS = 0.24f

  // In cards, so 3 and 10 dp: enough to feel soft, never enough to look like a separate movement.
  private const val SETTLE_OVERSHOOT = 0.05f
  private const val ROLL_OVERSHOOT = 0.17f

  /**
   * A swipe of about a card or less opens exactly the next one after [start]. The harder a flick is beyond that, the more cards it
   * passes. [start] is the card the stack was open at or heading for, [grabbedAt] where it was caught.
   */
  fun landing(start: Int, grabbedAt: Float, position: Float, velocity: Float, last: Int): Int {
    if (abs(velocity) <= FLICK_SPEED) return position.roundToInt().coerceIn(0, last)

    val forward = velocity > 0f
    var next = if (forward) floor(position).toInt() + 1 else ceil(position).toInt() - 1
    if (abs(position - start) <= ONE_CARD_DRAG) {
      // Caught before it got there, a stack swiped on goes one further than it was heading. Dragged out and flicked back, it stays.
      val isOnward = (position - grabbedAt) * velocity > 0f
      next = if (isOnward) (if (forward) start + 1 else start - 1) else next.coerceIn(start - 1, start + 1)
    }
    val extra = ((abs(velocity) - HARD_FLICK_SPEED) * CARDS_PER_EXTRA_SPEED).roundToInt().coerceIn(0, MOST_EXTRA_CARDS)
    return (if (forward) next + extra else next - extra).coerceIn(0, last)
  }

  /** Where flicked search results come to rest: on a whole strip, and never past [last]. Counts strips. */
  fun rollLanding(position: Float, velocity: Float, last: Float): Float = (position + velocity * ROLL_SECONDS).roundToInt().toFloat().coerceIn(0f, last)

  class Spring(val damping: Float, val rate: Float, val velocity: Float) {
    val stiffness get() = rate * rate
  }

  /**
   * One card settles smoothly. Several roll in on a softer spring matched to the speed of the flick, and the stack gives a little
   * as it stops. [distance] is what is left to go.
   */
  fun spring(distance: Float, velocity: Float): Spring {
    val goal = abs(distance)
    val direction = if (distance < 0f) -1f else 1f
    // Speed away from the goal only comes from letting go past an end, or pulling one way and landing the other. It is dropped.
    val speed = (velocity * direction).coerceAtLeast(0f)

    if (!isRoll(distance) || speed <= FLICK_SPEED) return Spring(1f, SETTLE_RATE, speed.coerceAtMost(SETTLE_RATE * (goal + SETTLE_OVERSHOOT * E)) * direction)

    val rate = (2f * ROLL_DAMPING * speed / goal).coerceIn(ROLL_RATE, SETTLE_RATE)
    return Spring(ROLL_DAMPING, rate, limited(goal, speed, rate) * direction)
  }

  fun isRoll(distance: Float) = abs(distance) > 1.2f

  // The most of [speed] that does not swing further past the goal than [ROLL_OVERSHOOT].
  private fun limited(goal: Float, speed: Float, rate: Float): Float {
    if (overshoot(goal, speed, rate) <= ROLL_OVERSHOOT) return speed
    var good = 0f
    var bad = speed
    repeat(14) {
      val middle = (good + bad) / 2f
      if (overshoot(goal, middle, rate) <= ROLL_OVERSHOOT) good = middle else bad = middle
    }
    return good
  }

  private fun overshoot(goal: Float, speed: Float, rate: Float): Float {
    val swing = rate * sqrt(1f - ROLL_DAMPING * ROLL_DAMPING)
    val b = (speed - ROLL_DAMPING * rate * goal) / swing
    // The offset is e^(-damping rate t) (-goal cos(swing t) + b sin(swing t)). It peaks where its speed first comes back to zero.
    var angle = atan2(-speed, goal * swing - ROLL_DAMPING * rate * b)
    while (angle <= 0f) angle += PI
    return exp(-ROLL_DAMPING * rate * angle / swing) * (-goal * cos(angle) + b * sin(angle))
  }

  private const val E = kotlin.math.E.toFloat()
  private const val PI = kotlin.math.PI.toFloat()
}
