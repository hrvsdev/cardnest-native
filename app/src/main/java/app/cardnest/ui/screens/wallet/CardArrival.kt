package app.cardnest.ui.screens.wallet

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * What the Wallet and the screen for adding a card have to know of each other. The cards of the Wallet close up behind the new one on
 * its way up, and it covers them. Once it is saved they rise in from below, and it comes down on top of them.
 */
@Stable
internal class CardArrival {
  private enum class Phase { HOME, LEAVING, RETURNING, LANDING }

  private var phase by mutableStateOf(Phase.HOME)

  /** The search pill of the Wallet is hidden, as a stand-in for it is in its place. */
  var isPillTaken by mutableStateOf(false)

  /** The Wallet takes on the room of the new card. */
  var hasNewRoom by mutableStateOf(false)
    private set

  /** The new card is on its way, and the Wallet already has it without showing it. */
  val isLanding get() = phase == Phase.LANDING

  /** The light of the new card, which shines from behind the cards of the Wallet. */
  var light by mutableStateOf<(DrawScope.() -> Unit)?>(null)
    private set

  /** How much of the Wallet's header, and of the blur under its search pill, is there. */
  var headerIn by mutableStateOf({ 1f })
    private set
  var veilIn by mutableStateOf({ 1f })
    private set

  /** How long the cards have been moving, in ms. */
  var clock by mutableFloatStateOf(0f)

  fun leave(light: DrawScope.() -> Unit, edge: () -> Float, hold: () -> Float, headerIn: () -> Float, veilIn: () -> Float) {
    this.light = light
    this.edge = edge
    this.hold = hold
    this.headerIn = headerIn
    this.veilIn = veilIn
    clock = 0f
    hasNewRoom = true
    phase = Phase.LEAVING
  }

  fun comeBack() {
    clock = 0f
    hasNewRoom = false
    phase = Phase.RETURNING
  }

  fun land(veilIn: () -> Float, give: () -> Float, sinceTouch: () -> Float) {
    this.veilIn = veilIn
    this.give = give
    this.sinceTouch = sinceTouch
    clock = 0f
    phase = Phase.LANDING
  }

  fun end() {
    phase = Phase.HOME
    isPillTaken = false
    hasNewRoom = false
    light = null
    headerIn = { 1f }
    veilIn = { 1f }
    give = { 1f }
    sinceTouch = { 0f }
  }

  /** How high the new card holds the others behind it, by their tops. */
  private var edge by mutableStateOf({ 0f })

  /** Where the cards are while the new one is on its way up, by their usual places [rest], or null. */
  fun gatheredTops(rest: FloatArray, softness: Float): FloatArray? = if (phase == Phase.LEAVING) gatheredTops(rest, edge(), softness, hold(), gathered) else null

  /** How far the cards have closed up behind the new card, from 0 to 1. */
  val gathered: Float
    get() = when (phase) {
      Phase.LEAVING -> GATHER.transform(((clock - GATHER_FROM_MS) / GATHER_MS).coerceIn(0f, 1f))
      Phase.RETURNING -> 1f - FastOutSlowInEasing.transform((clock / RETURN_MS).coerceIn(0f, 1f))
      else -> 0f
    }

  /** The cards fan out again from the deck at [deckTop] to their places [rest], or null. All at once, in step with the new card. */
  fun fannedTops(rest: FloatArray, deckTop: Float): FloatArray? {
    if (phase != Phase.RETURNING) return null
    val way = 1f - gathered
    return FloatArray(rest.size) { index ->
      val top = deckTop + (rest[index] - deckTop) * way
      // With an older card open some lie further down than the new card goes. They stay behind it until it is nearly there.
      top + (minOf(top, edge()) - top) * hold()
    }
  }

  /** How much narrower the cards are while the new one gives as it lands on them, as a scale, or their sides would show. */
  var give by mutableStateOf({ 1f })
    private set
  private var sinceTouch by mutableStateOf({ 0f })

  /** How far a card is knocked down by the new one, in dp. The knock goes through the stack from card to card and wears off on the way. */
  fun knock(index: Int): Float {
    if (phase != Phase.LANDING || index == 0) return 0f
    val time = sinceTouch() - KNOCK_STEP_MS * (index - 1)
    if (time <= 0f) return 0f
    val start = (time / 90f).coerceAtMost(1f)
    val end = 1f - ((time - KNOCK_LENGTH_MS + 150f) / 150f).coerceIn(0f, 1f)
    return KNOCK * 0.88f.pow(index - 1) * start * start * (3f - 2f * start) * exp(-time / 150f) * sin(time / 105f) * end
  }

  /** How firmly it holds what it carries, from 0 where it sets out. */
  var hold by mutableStateOf({ 1f })
    private set

  /** The new card lies on all of them. They are left out then, or they would show as soon as it turns over. */
  val isCovered get() = phase == Phase.LEAVING && clock >= COVERED_MS

  /** How far a card is below its place, as a share of the screen. The oldest are back first. */
  fun below(fromOldest: Int): Float =
    if (phase == Phase.LANDING) 1f - RISE.transform(((clock - 200f - (34f * fromOldest).coerceAtMost(290f)) / 620f).coerceIn(0f, 1f)) else 0f

  /** How near the new card is to the one it comes to lie on. */
  val contact get() = ((clock / FLIGHT_MS - 0.8f) / 0.2f).coerceIn(0f, 1f)

  companion object {
    const val RETURN_MS = 640

    /** Until the last card in sight is still again. */
    const val KNOCK_MS = 1050f
    private const val KNOCK_LENGTH_MS = 600f
    private const val KNOCK_STEP_MS = 48f
    private const val KNOCK = 16f
    private const val GATHER_FROM_MS = 30f
    private const val GATHER_MS = 560f
    private const val COVERED_MS = 640f
    private val GATHER = CubicBezierEasing(0.4f, 0f, 0.4f, 1f)
    private val RISE = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)
  }
}

/**
 * Where the cards are while they close up behind a new one on its way up, by their usual places [rest]. Those it meets are lifted
 * with it, the others come down to it as [gathered] goes to 1, and from then on it covers all of them. [edge] is how high it holds
 * them. Cards that lie below it from the start, as with an older card open, are taken along as [hold] goes to 1.
 */
internal fun gatheredTops(rest: FloatArray, edge: Float, softness: Float, hold: Float, gathered: Float) = FloatArray(rest.size) { index ->
  val top = rest[index]
  val lifted = top + (softMin(top, edge, softness) - top) * hold
  lifted + (edge - lifted) * gathered
}

/** The smaller of the two, without a kink where they meet. */
private fun softMin(a: Float, b: Float, softness: Float): Float {
  val near = if (softness > 0f) (1f - abs(a - b) / softness).coerceAtLeast(0f) else 0f
  return minOf(a, b) - near * near * softness / 4f
}
