package app.cardnest.ui.screens.wallet

import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Where every card sits, in pixels. One card is open and the others show as strips: newer ones below it, older ones above. Card 0
 * is the newest and lowest. The open card always rests in the same place, and the stack flows through it. The position counts
 * cards: dragging down raises it.
 *
 * Cards that reach the top recede: the last few peek out from behind the one before, smaller and fainter. Below, they run
 * on past the line the stack rests on, out of the screen.
 */
internal class WalletStackGeometry(val count: Int, val cardHeight: Float, top: Float, val restLine: Float, val screenBottom: Float, private val dp: Float) {
  private val gap = 14f * dp

  // The name is centered 31 dp from the card's top. The strip is a little under twice that, because the round corners of the card
  // below let more of it show at the sides, which makes a name in the exact middle look high.
  val strip = 58f * dp

  /** How much further than the others a card moves as it uncovers the next. */
  val opening = cardHeight + gap - strip

  private val front = restLine - gap - cardHeight
  private val stripsAbove = floor((front - top - peek(RECEDING)) / strip).coerceAtLeast(0f)

  /** Where the highest full strip rests. Cards above it recede. */
  val topLine = front - stripsAbove * strip

  private val stripsBelow = (stripsAbove * 0.3f).roundToInt().toFloat()

  /** The top of the open card at rest, whichever card that is. */
  val openPlace = front - stripsBelow * strip

  val last = count - 1f

  /** Where a card would be if nothing receded. [lift] is 1 for cards moved down by an open one above them and 0 for the rest. */
  fun freeTop(index: Int, scroll: Float, lift: Float): Float = front - index * strip + scroll + lift * opening

  /** The card at [topLine], counting in fractions as the next one slides over it. */
  inline fun cardAtTopLine(scroll: Float, lift: (Int) -> Float): Float {
    var newer = freeTop(0, scroll, lift(0))
    if (newer <= topLine) return 0f
    for (index in 1 until count) {
      val older = freeTop(index, scroll, lift(index))
      if (older <= topLine) return index - (topLine - older) / (newer - older).coerceAtLeast(0.001f)
      newer = older
    }
    return count.toFloat()
  }

  /** How far a card has receded: 0 on [topLine] and below it. */
  fun depth(index: Int, atTopLine: Float): Float = (index - atTopLine).coerceIn(0f, RECEDING)

  fun cardTop(index: Int, scroll: Float, lift: Float, atTopLine: Float): Float =
    if (index > atTopLine) recededTop(depth(index, atTopLine)) else freeTop(index, scroll, lift)

  /** Where a card that has receded by [depth] peeks out. */
  fun recededTop(depth: Float): Float = topLine - peek(depth)

  fun scale(depth: Float): Float = 1f - 0.055f * depth

  /** How far a card has faded into the room. */
  fun haze(depth: Float): Float = 0.2f * depth

  /** False for a card so many places above [topLine] that the others cover it. */
  fun isInSight(placesAbove: Float): Boolean = placesAbove < RECEDING + 1f

  /** False for cards that lie completely behind others or below the screen. */
  fun isVisible(index: Int, scroll: Float, lift: Float, atTopLine: Float): Boolean =
    isInSight(index - atTopLine) && cardTop(index, scroll, lift, atTopLine) < screenBottom

  /**
   * How much of the way [index] has moved down to uncover the card behind it, with the stack open at [position]. It eases in and
   * out, so at every whole card all cards move at the same speed. [spread] shares the move between neighbors: at 0 one card does
   * all of it, above that several are partly open at once and none has to rush.
   */
  fun lift(index: Int, position: Float, spread: Float = 0f): Float = eased(0.5f + (position - index - 0.5f) / (1f + spread))

  /** How far the stack has flowed past the open card's place. The same for every card and all the way past the ends. */
  fun scroll(position: Float): Float = (position - stripsBelow) * strip

  /** The position at which the stack has flowed by [scroll]. */
  fun positionAt(scroll: Float): Float = scroll / strip + stripsBelow

  // Steady in the middle, with a short start and stop.
  private fun eased(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    val steady = 1f / (1f - EASE)
    return when {
      x < EASE -> steady * x * x / (2f * EASE)
      x > 1f - EASE -> 1f - steady * (1f - x) * (1f - x) / (2f * EASE)
      else -> steady * (x - EASE / 2f)
    }
  }

  // Each one shows a little less than the one before.
  private fun peek(depth: Float): Float = (11f * depth - 0.9f * depth * depth) * dp

  private companion object {
    const val RECEDING = 3f
    const val EASE = 0.2f
  }
}
