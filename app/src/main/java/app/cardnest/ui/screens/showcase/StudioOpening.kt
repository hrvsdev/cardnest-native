package app.cardnest.ui.screens.showcase

import androidx.compose.ui.graphics.Color
import app.cardnest.ui.components.card.CardSurfaceSpec
import kotlin.math.abs
import kotlin.math.pow

// What the hero and its own thumbnail do while the preset grid opens. Both run on the same finger-driven progress and end in the
// same grid.
internal enum class OpenMotion {
  // The dock slides over the hero, and the thumbnail deals into the grid like its neighbours. Used when the hero shows its
  // back or belongs to another family's page, because then it has no slot to land in.
  COVER,

  // The thumbnail pales to a trace at once, travels to the grid like that, and the hero lands on it.
  SEAT,
}

// Root pixels. Height follows from the card's fixed proportions.
internal data class HandoverPose(val centerX: Float, val centerY: Float, val width: Float)

// When the grid's cards move while it deals, as spans of the opening progress.
internal data class DealTiming(val xFrom: Float, val xTo: Float, val growFrom: Float, val growTo: Float)

internal object OpeningMath {
  const val SEAT_AT = 0.92f

  private val plainDeal = DealTiming(xFrom = 0.25f, xTo = 0.95f, growFrom = 0.40f, growTo = 1f)

  // Rows part before their cards cross, so no card passes over another.
  private val partedDeal = DealTiming(xFrom = 0.40f, xTo = 0.875f, growFrom = 0.43f, growTo = 0.98f)

  fun deal(motion: OpenMotion): DealTiming = if (motion == OpenMotion.COVER) plainDeal else partedDeal

  fun ramp(from: Float, to: Float, p: Float): Float {
    val t = ((p - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
  }

  private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

  fun mix(a: HandoverPose, b: HandoverPose, t: Float): HandoverPose = HandoverPose(mix(a.centerX, b.centerX, t), mix(a.centerY, b.centerY, t), mix(a.width, b.width, t))

  // The tray deals like its neighbours but finishes a little early, so it lies still when the hero arrives.
  fun seatTray(stripCenterX: Float, stripCenterY: Float, slot: HandoverPose, p: Float): HandoverPose = HandoverPose(
    centerX = mix(stripCenterX, slot.centerX, ramp(partedDeal.xFrom, partedDeal.xTo, p)),
    centerY = mix(stripCenterY, slot.centerY, p),
    width = slot.width,
  )

  // Grows with its neighbours, and stays slightly smaller than the hero until that covers it, or its edge would show around it.
  fun seatTrayWidth(stripWidth: Float, slotWidth: Float, p: Float): Float = if (p >= SEAT_AT) slotWidth else mix(stripWidth, slotWidth * 0.94f, ramp(partedDeal.growFrom, SEAT_AT, p))

  // How far the thumbnail has faded into the dock. A trace stays, in the card's own colour, to show where the hero will land. It is whole again the moment the hero covers it.
  // While its page [isHeld], carried away from under the hero, the two never lie on each other.
  fun thumbnailFade(motion: OpenMotion, p: Float, isHeld: Boolean = false): Float = when {
    motion != OpenMotion.SEAT || (p >= SEAT_AT && !isHeld) -> 0f
    else -> ramp(0f, 0.20f, p)
  }

  // How much of the card is left in its trace. A card close to the dock's own colour keeps more, or it would vanish into it.
  fun traceShare(spec: CardSurfaceSpec, dock: Color): Float {
    val colors = arrayOf(spec.color0, spec.color1, spec.color2, spec.color3)
    val count = spec.colorCount.coerceIn(1, 4)
    var contrast = 0f
    for (i in 0 until count) {
      val c = colors[i]
      contrast += maxOf(abs(c.red - dock.red), abs(c.green - dock.green), abs(c.blue - dock.blue)) / count
    }
    return (0.09f / contrast.coerceAtLeast(0.01f)).coerceIn(0.20f, 0.45f)
  }

  // A fading card stops casting a shadow, and takes over the hero's the moment that lies on it.
  fun thumbnailShadow(p: Float, isHeld: Boolean = false): Float = if (p >= SEAT_AT && !isHeld) 1f else 1f - ramp(0f, 0.20f, p)

  fun seatHero(rest: HandoverPose, tray: HandoverPose, p: Float): HandoverPose = mix(rest, tray, ramp(0f, 1f, (p / SEAT_AT).coerceIn(0f, 1f).pow(1.45f)))

  // Over the dock the hero casts the same shadow as a grid card. It keeps it until it lands: faded out before that, the grid
  // card's own shadow appeared all at once.
  fun heroDockShadow(motion: OpenMotion, p: Float, isHeld: Boolean = false): Float = if (motion == OpenMotion.COVER || (p >= SEAT_AT && !isHeld)) 0f else ramp(0.10f, 0.35f, p)

  // How far the hero has given up its own tilt, thickness and drift to match a card lying in the grid.
  fun dockAmount(motion: OpenMotion, p: Float): Float = when (motion) {
    OpenMotion.COVER -> 0f
    OpenMotion.SEAT -> ramp(0.55f, SEAT_AT, p)
  }

  // Past the landing the grid card lies exactly under the hero, already printed, so the hero can go without anything changing.
  fun heroAlpha(motion: OpenMotion, p: Float, isHeld: Boolean = false): Float = when (motion) {
    OpenMotion.COVER -> 1f - ramp(0.62f, 0.98f, p)
    OpenMotion.SEAT -> if (isHeld) 1f else 1f - ramp(SEAT_AT, 0.96f, p)
  }

  // How much of the hero's print the selected grid card carries. It changes only while the card is out of sight.
  fun thumbnailPrint(motion: OpenMotion, p: Float, isHeld: Boolean = false): Float = when (motion) {
    OpenMotion.COVER -> 0f
    OpenMotion.SEAT -> if (p >= SEAT_AT && !isHeld) 1f else 0f
  }
}
