package app.cardnest.ui.screens.wallet

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * What the Wallet and the screen for adding a card have to know of each other. The cards
 * of the Wallet close up into a deck, and the new one flies up in front of them and covers it. Once it is saved they rise in from below, and it comes down on top of them.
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

  fun leave(light: DrawScope.() -> Unit, headerIn: () -> Float, veilIn: () -> Float) {
    this.light = light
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

  fun land(veilIn: () -> Float) {
    this.veilIn = veilIn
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
  }

  /** How far the cards have closed up into one deck at the top, from 0 to 1, where the new card comes to lie on them. */
  val gathered: Float
    get() = when (phase) {
      Phase.LEAVING -> FastOutSlowInEasing.transform((clock / GATHER_MS).coerceIn(0f, 1f))
      Phase.RETURNING -> 1f - FastOutSlowInEasing.transform((clock / RETURN_MS).coerceIn(0f, 1f))
      else -> 0f
    }

  /** The new card lies on all of them. They are left out then, or they would show as soon as it turns over. */
  val isCovered get() = phase == Phase.LEAVING && clock >= COVERED_MS

  /** How far a card is below its place, as a share of the screen. The oldest are back first. */
  fun below(fromOldest: Int): Float =
    if (phase == Phase.LANDING) 1f - RISE.transform(((clock - 200f - (34f * fromOldest).coerceAtMost(290f)) / 620f).coerceIn(0f, 1f)) else 0f

  /** How near the new card is to the one it comes to lie on. */
  val contact get() = ((clock / FLIGHT_MS - 0.8f) / 0.2f).coerceIn(0f, 1f)

  companion object {
    const val RETURN_MS = 640
    private const val GATHER_MS = 520f
    private const val COVERED_MS = 760f
    private val RISE = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)
  }
}
