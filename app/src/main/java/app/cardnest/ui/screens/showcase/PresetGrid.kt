package app.cardnest.ui.screens.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import app.cardnest.ui.motion.CardNestHaptics
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private const val FLICK = 1.25f

/** The grid of presets behind the strip, and how far it is open: 0 is the strip, 1 a whole page. */
@Stable
internal class PresetGrid(private val scope: CoroutineScope, private val haptics: CardNestHaptics, startFamily: Int, private val lastFamily: Int) {
  private val spec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = 0.0002f)
  private val way = Animatable(0f)
  private val drag = GridDrag()
  val page = Animatable(startFamily.toFloat())
  val bounds = PresetStageBoundsHolder()

  /** How far a finger pulls for all of it, in pixels. */
  var reach = 1f
  var isTouched by mutableStateOf(false)
  val progress get() = way.value
  val isMoving get() = way.isRunning || page.isRunning || bounds.isGliding() || isTouched

  /** Settled while everything is at rest and then kept, so nothing switches halfway. */
  var motion by mutableStateOf(OpenMotion.SEAT)
    private set

  suspend fun followMotion(isBackUp: () -> Boolean, family: () -> Int) = snapshotFlow {
    val p = progress
    when {
      p > 0.0005f && p < 0.9995f -> null
      p < 0.5f && isBackUp() -> OpenMotion.COVER
      p > 0.5f && page.value.roundToInt() != family() -> OpenMotion.COVER
      else -> OpenMotion.SEAT
    }
  }.collect { if (it != null) motion = it }

  private fun finishPageGlide() {
    val nearest = page.value.roundToInt().coerceIn(0, lastFamily).toFloat()
    scope.launch { page.animateTo(nearest, spec, initialVelocity = 0f) }
  }

  // [feltOpen] is what a drag has already ticked for, so the same step is not felt twice.
  private fun settle(isOpen: Boolean, speed: Float = 0f, feltOpen: Boolean = progress >= 0.5f) {
    if (isOpen != feltOpen) if (isOpen) haptics.toggleOn() else haptics.toggleOff()
    if (!isOpen) finishPageGlide()
    scope.launch { way.animateTo(if (isOpen) 1f else 0f, spec, speed.coerceIn(-12f, 12f)) }
  }

  fun dragBy(pixels: Float) {
    if (!drag.isRunning) drag.start(progress, isHeadingOpen = way.targetValue >= 0.5f)
    val willFlip = drag.moveBy(-pixels / reach)
    val next = drag.progress
    scope.launch { way.snapTo(next) }
    if (willFlip) if (drag.wouldOpen) haptics.toggleOn() else haptics.toggleOff()
  }

  fun letGo(pixelsPerSecond: Float) {
    val speed = -pixelsPerSecond / reach
    val isOpen = if (speed > FLICK) true else if (speed < -FLICK) false else drag.wouldOpen
    drag.end()
    settle(isOpen, speed, drag.wouldOpen)
  }

  /** Taken away halfway: on to wherever it was going before the finger caught it. */
  fun cancelDrag(wasOpen: Boolean) {
    val isOpen = if (drag.isRunning) drag.wasHeadingOpen else wasOpen
    val feltOpen = if (drag.isRunning) drag.wouldOpen else wasOpen
    drag.end()
    settle(isOpen, feltOpen = feltOpen)
  }

  fun close() = settle(isOpen = false)

  /** Closes along with the dock, as its page is left. */
  fun leave() {
    finishPageGlide()
    scope.launch { way.animateTo(0f, TabDeparture.SPRING) }
  }

  /** Opens again along with the dock, as its page comes back before it was gone. */
  fun comeBack() {
    scope.launch { way.animateTo(1f, TabDeparture.SPRING) }
  }

  /** Closes it, and returns once that is done. */
  suspend fun awaitClosed() {
    if (progress <= 0f) return
    finishPageGlide()
    way.animateTo(0f, spec)
  }

  suspend fun followBack(events: Flow<Float>) {
    val from = progress
    finishPageGlide()
    try {
      events.collect { way.snapTo((from * (1f - it * 0.85f)).coerceIn(0f, 1f)) }
      haptics.toggleOff()
      way.animateTo(0f, spec)
    } catch (_: CancellationException) {
      scope.launch { way.animateTo(1f, spec) }
    }
  }
}
