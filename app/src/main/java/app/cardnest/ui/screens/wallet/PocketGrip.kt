package app.cardnest.ui.screens.wallet

import kotlin.math.exp
import kotlin.math.pow

/**
 * How tightly the pocket holds its card. The card follows the finger from the first moment, always by less than the finger moves,
 * and by least where the pocket's edge pinches it shortly before it comes loose. The faster the pull, the more the finger slips
 * over it, so one quick flick is not enough. Let go before it is out, the card falls back in.
 *
 * Lengths in dp, times in seconds.
 *
 * @param depth how much of the card is in the pocket, and so how far it has to come before it is loose
 */
internal class PocketGrip(private val depth: Float) {
  /** How far the card has come out. */
  var height = 0f
    private set

  /** The card's own speed upwards. */
  var speed = 0f
    private set

  /** From 0 to 1, how hard the pocket is being pulled. */
  var load = 0f
    private set

  /** How far the pocket's edge is stretched up. */
  var lip = 0f
    private set

  var isLoose = false
    private set

  val progress get() = (height / depth).coerceIn(0f, 1f)
  val rise get() = height + if (isLoose) 0f else 0.35f * lip

  /** False when nothing moves until it is touched again. */
  val isBusy get() = isPulled || speed != 0f || load > 0.004f || lip !in -0.05f..0.05f || lipSpeed !in -1f..1f || (!isLoose && height > 0f)

  private var fallSpeed = 0f
  private var lipSpeed = 0f
  private var pulled = 0f
  private var fingerSpeed = 0f
  var isPulled = false
    private set

  fun grab() {
    isPulled = true
    pulled = 0f
    fingerSpeed = 0f
  }

  fun pull(distance: Float) {
    pulled += distance
  }

  fun letGo() {
    isPulled = false
  }

  fun step(seconds: Float) {
    if (seconds <= 0f) return
    val moved = pulled
    pulled = 0f
    fingerSpeed += (moved / seconds - fingerSpeed) * (1f - exp(-seconds / 0.02f))

    var strain = 0f
    if (!isLoose) {
      if (isPulled) {
        val gained = if (moved >= 0f) moved * give(fingerSpeed.coerceAtLeast(0f)) else moved * 0.72f
        val before = height
        height = (height + gained).coerceAtLeast(0f)
        speed = (height - before) / seconds
        if (moved >= 0f) strain = (0.35f * progress + 0.65f * (fingerSpeed / FULL_EFFORT).coerceIn(0f, 1f)).coerceAtMost(1f)
      } else if (speed > 24f) {
        speed *= exp(-BRAKING * seconds)
        height += speed * seconds
      } else {
        speed = 0f
        fallSpeed = maxOf(fallSpeed, FALLS_FROM) + FALL * seconds
        height = (height - fallSpeed * seconds).coerceAtLeast(0f)
      }
      if (isPulled || height == 0f) fallSpeed = 0f
      // Let go with only its last edge inside, it slips out rather than stop a hair short.
      isLoose = height >= if (isPulled) depth else depth - LAST_EDGE
    } else {
      speed = 0f
    }

    load += (strain - load) * (1f - exp(-seconds / if (strain > load) 0.025f else 0.09f))
    // Held, the edge follows calmly. Once the card is loose it springs back.
    val friction = if (isLoose) 16.5f else 36f
    repeat(LIP_STEPS) {
      val part = seconds / LIP_STEPS
      lipSpeed += (LIP_STIFFNESS * ((if (isLoose) 0f else MOST_LIP * load) - lip) - friction * lipSpeed) * part
      lip += lipSpeed * part
    }
  }

  // How much of the finger's way the card goes along.
  private fun give(fingerSpeed: Float): Float {
    val fromPinch = (progress - 0.78f) / 0.25f
    return (0.66f - 0.24f * exp(-fromPinch * fromPinch)) / (1f + (fingerSpeed / SLIPS_AT).pow(2.6f))
  }

  companion object {
    private const val LAST_EDGE = 3f
    private const val SLIPS_AT = 920f
    private const val FULL_EFFORT = 280f
    private const val BRAKING = 18f
    private const val FALLS_FROM = 40f
    private const val FALL = 900f
    private const val MOST_LIP = 13f
    private const val LIP_STIFFNESS = 540f
    private const val LIP_STEPS = 4
  }
}
