package app.cardnest.ui.screens.showcase

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

// How far each deck has opened while a finger moves over them. A deck opens by how close the finger is, so it moves with the
// finger instead of playing an animation once a border is crossed. Every layer hangs on its own spring, looser toward the back,
// so the front card answers at once and the cards behind it swing after it.
internal class DeckLights(private val count: Int) {
  private val levels = Array(count * LAYERS) { mutableFloatStateOf(0f) }
  private val speeds = FloatArray(count * LAYERS)
  private val pointedState = mutableIntStateOf(-1)
  private var finger = Offset.Zero
  private var railPos: Float? = null
  private var restingSec = 0f

  val pointed: Int get() = pointedState.intValue

  fun level(deck: Int, layer: Int = 0): Float = levels[deck * LAYERS + layer].floatValue

  fun reset() {
    for (i in levels.indices) {
      levels[i].floatValue = 0f
      speeds[i] = 0f
    }
    pointedState.intValue = -1
  }

  fun pointAt(deck: Int) {
    pointedState.intValue = deck
    restingSec = REST_SEC
  }

  // The finger on the rail, which runs through the decks one after another.
  fun slideTo(pos: Float) {
    railPos = pos
    val current = pointedState.intValue
    if (current < 0 || abs(pos - current) >= 0.58f) pointedState.intValue = pos.roundToInt().coerceIn(0, count - 1)
    restingSec = 0f
  }

  // The finger in columns and rows, see StackedDeckMath.overviewPointAt.
  fun moveTo(point: Offset) {
    finger = point
    railPos = null
    pointedState.intValue = StackedDeckMath.familyAtPoint(point, count, pointedState.intValue)
    restingSec = 0f
  }

  // A finger that stops between decks lets the one it points at open fully.
  private fun target(deck: Int): Float = if (restingSec >= REST_SEC) {
    if (deck == pointedState.intValue) 1f else 0f
  } else {
    railPos?.let { nearness(it - deck) } ?: (nearness(finger.x - deck % 2) * nearness(finger.y - deck / 2))
  }

  fun step(seconds: Float) {
    restingSec += seconds
    val steps = ceil(seconds / MAX_STEP_SEC).toInt().coerceAtLeast(1)
    val dt = seconds / steps
    for (deck in 0 until count) {
      val goal = target(deck)
      for (layer in 0 until LAYERS) {
        val i = deck * LAYERS + layer
        var level = levels[i].floatValue
        var speed = speeds[i]
        if (level == goal && speed == 0f) continue

        val rate = RATES[layer]
        repeat(steps) {
          speed += (rate * rate * (goal - level) - 2f * DAMPING[layer] * rate * speed) * dt
          level += speed * dt
        }
        val isDone = abs(level - goal) < 0.001f && abs(speed) < 0.02f
        speeds[i] = if (isDone) 0f else speed
        levels[i].floatValue = if (isDone) goal else level
      }
    }
  }

  suspend fun run() {
    var last = 0L
    while (true) {
      withFrameNanos { now ->
        if (last != 0L) step(((now - last) / 1e9f).coerceIn(0f, 0.05f))
        last = now
      }
    }
  }

  companion object {
    const val LAYERS = 3
    private const val REST_SEC = 0.10f
    private const val MAX_STEP_SEC = 0.004f
    private val RATES = floatArrayOf(60f, 42f, 32f)
    private val DAMPING = floatArrayOf(0.85f, 0.68f, 0.62f)

    // 1 over the middle of a deck, 0.5 on the border, 0 over the middle of the next one. Two neighbours always add up to 1.
    private fun nearness(distance: Float): Float {
      val t = ((0.80f - abs(distance)) / 0.60f).coerceIn(0f, 1f)
      return t * t * (3f - 2f * t)
    }
  }
}
