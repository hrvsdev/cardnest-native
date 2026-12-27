package app.cardnest.ui.screens.wallet

import kotlin.math.floor
import kotlin.math.min

/**
 * Where every card sits while searching, in pixels. The [found] cards, newest first, close up into strips below the highest resting
 * place of the stack, and the newest of them lies on top with as much of its face showing as fits. The rest hide behind the next
 * newer card that was found, or sink to [exit], out of sight, if there is none.
 *
 * With more strips than fit above [bottom], the newest show first. The scroll counts strips, and the oldest recede at the top as
 * they do in the stack.
 */
internal class WalletSearchLayout(private val geometry: WalletStackGeometry, val found: List<Int>, val bottom: Float, private val exit: Float) {
  private val fitting = floor((bottom - geometry.topLine) / geometry.strip).toInt().coerceAtLeast(1)

  /** The furthest it scrolls, in strips. */
  val last = (found.size - fitting).coerceAtLeast(0).toFloat()

  // Which found card each card is, or hides behind. -1 for none.
  private val places = IntArray(geometry.count)
  private val isFound = BooleanArray(geometry.count)

  init {
    var place = -1
    for (index in places.indices) {
      if (place + 1 < found.size && found[place + 1] == index) {
        place++
        isFound[index] = true
      }
      places[index] = place
    }
  }

  private fun atTopLine(scroll: Float) = min(found.size, fitting) - 1 + scroll

  fun depth(index: Int, scroll: Float): Float = if (places[index] < 0) 0f else geometry.depth(places[index], atTopLine(scroll))

  fun top(index: Int, scroll: Float): Float {
    val place = places[index]
    if (place < 0) return exit
    val below = atTopLine(scroll) - place
    return if (below < 0f) geometry.recededTop(geometry.depth(place, atTopLine(scroll))) else geometry.topLine + below * geometry.strip
  }

  /** True for a card with no newer one to hide behind. */
  fun isSunken(index: Int): Boolean = places[index] < 0

  fun isVisible(index: Int, scroll: Float): Boolean =
    isFound[index] && geometry.isInSight(places[index] - atTopLine(scroll)) && top(index, scroll) < geometry.screenBottom
}
