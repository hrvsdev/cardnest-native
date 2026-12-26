package app.cardnest.ui.screens.showcase

import androidx.compose.animation.VectorConverter
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.cardnest.ui.components.card.CardAtmosphere
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val ROOM_STIFFNESS = 240f
private const val DRAG_STIFFNESS = 850f
private const val INK_HOLD_MS = 70f
private const val INK_SWAP_MS = 80f
private const val INSTANT_SECONDS = 10f

// A third of one step of an 8 bit color, so the snap at the end cannot be seen.
private const val SETTLED = 0.0013f

private val OKLAB_VECTOR = Color.VectorConverter(ColorSpaces.Srgb)

/**
 * The colors of the room around the card. Every token shares one spring, so the room, dock, buttons and text change as a single
 * light, not one after another. One loop moves them all and announces each frame once: as separate animations, starting
 * them was a large part of the slowest frame of every tap.
 *
 * Read these while drawing, never while composing.
 */
@Stable
internal class AnimatedAtmosphere(initial: CardAtmosphere, private val isRtl: Boolean) {
  private val roomFrame = mutableIntStateOf(0)
  private val inkFrame = mutableIntStateOf(0)
  private val mixFrame = mutableIntStateOf(0)
  private val tokens = ArrayList<Token>(17)

  private inner class Token(initial: Color, val isInk: Boolean, val pick: (CardAtmosphere) -> Color) : State<Color> {
    private val frame: MutableIntState = if (isInk) inkFrame else roomFrame
    var current = initial
      private set
    private var goalColor = initial
    private val goal = FloatArray(4).also { initial.writeTo(it) }
    private val from = goal.copyOf()
    private val now = goal.copyOf()
    private val velocity = FloatArray(4)
    private var isSwapping = false
    private var swapMs = 0f
    var isSettled = true
      private set

    override val value: Color
      get() {
        frame.intValue
        return current
      }

    init {
      tokens.add(this)
    }

    fun aim(target: CardAtmosphere, isFast: Boolean): Boolean {
      val next = pick(target)
      if (next == goalColor) return false
      goalColor = next
      next.writeTo(goal)
      // Text and icons hold, then swap while the room passes mid grey. Fading at the room's pace leaves them invisible halfway.
      isSwapping = isInk && !isFast
      swapMs = 0f
      now.copyInto(from)
      isSettled = false
      return true
    }

    fun step(seconds: Float, omega: Float) {
      if (isSettled) return
      if (isSwapping) {
        swapMs += seconds * 1000f
        val t = FastOutSlowInEasing.transform(((swapMs - INK_HOLD_MS) / INK_SWAP_MS).coerceIn(0f, 1f))
        for (i in now.indices) {
          now[i] = from[i] + (goal[i] - from[i]) * t
          velocity[i] = 0f
        }
        isSettled = t >= 1f
      } else {
        isSettled = springStep(now, velocity, goal, omega, seconds)
      }
      current = if (isSettled) goalColor else OKLAB_VECTOR.convertFromVector(AnimationVector4D(now[0], now[1], now[2], now[3]))
    }
  }

  private fun room(initial: CardAtmosphere, pick: (CardAtmosphere) -> Color): State<Color> = Token(pick(initial), isInk = false, pick)
  private fun ink(initial: CardAtmosphere, pick: (CardAtmosphere) -> Color): State<Color> = Token(pick(initial), isInk = true, pick)

  val stageTop = room(initial) { it.stageTop }
  val stageBottom = room(initial) { it.stageBottom }
  val stageGlow = room(initial) { it.stageGlow }
  val dockSurface = room(initial) { it.dockSurface }
  val tonalContainer = room(initial) { it.tonalContainer }
  val onTonalContainer = ink(initial) { it.onTonalContainer }
  val activeContainer = ink(initial) { it.activeContainer }
  val onActiveContainer = ink(initial) { it.onActiveContainer }
  val onStage = ink(initial) { it.onStage }
  val onStageMuted = ink(initial) { it.onStageMuted }
  val stageStart = room(initial) { it.stageStart }
  val stageEnd = room(initial) { it.stageEnd }
  val dockStart = room(initial) { it.dockStart }
  val dockEnd = room(initial) { it.dockEnd }
  val tonalStart = room(initial) { it.tonalStart }
  val tonalEnd = room(initial) { it.tonalEnd }

  private val mixGoal = floatArrayOf(initial.twoTone, if (initial.isLight) 1f else 0f)
  private val mix = mixGoal.copyOf()
  private val mixVelocity = FloatArray(2)
  private var isMixSettled = true

  val twoTone: State<Float> = Mix(0)

  // 0 = dark room, 1 = light room. Anything that differs between the two blends on this instead of switching.
  val lightMix: State<Float> = Mix(1)

  private inner class Mix(private val index: Int) : State<Float> {
    override val value: Float
      get() {
        mixFrame.intValue
        return mix[index]
      }
  }

  // The button color at a horizontal position, 0 = where the row starts and 1 = where it ends. Rows mirror in right-to-left
  // layouts but the room does not.
  fun tonalAt(position: Float): Color {
    val x = if (isRtl) 1f - position else position
    return if (x < 0.5f) lerp(tonalStart.value, tonalContainer.value, x * 2f) else lerp(tonalContainer.value, tonalEnd.value, x * 2f - 1f)
  }

  // Returns whether anything has somewhere new to go.
  private fun aim(target: CardAtmosphere, isFast: Boolean): Boolean {
    var hasChanged = false
    for (token in tokens) if (token.aim(target, isFast)) hasChanged = true
    val light = if (target.isLight) 1f else 0f
    if (mixGoal[0] != target.twoTone || mixGoal[1] != light) {
      mixGoal[0] = target.twoTone
      mixGoal[1] = light
      isMixSettled = false
      hasChanged = true
    }
    return hasChanged
  }

  // Returns true once everything has arrived.
  private fun step(seconds: Float, omega: Float): Boolean {
    val hasMixMoved = !isMixSettled
    var hasRoomMoved = hasMixMoved
    var hasInkMoved = false
    var isDone = true
    if (hasMixMoved) isMixSettled = springStep(mix, mixVelocity, mixGoal, omega, seconds)
    for (token in tokens) {
      if (token.isSettled) continue
      val before = token.current
      token.step(seconds, omega)
      // Text and icons hold still at first. Nothing needs drawing again for that.
      if (token.current != before) if (token.isInk) hasInkMoved = true else hasRoomMoved = true
      if (!token.isSettled) isDone = false
    }
    if (hasRoomMoved) roomFrame.intValue++
    if (hasInkMoved) inkFrame.intValue++
    if (hasMixMoved) mixFrame.intValue++
    return isDone && isMixSettled
  }

  val isSettled: Boolean
    get() = isMixSettled && tokens.all { it.isSettled }

  suspend fun follow(target: () -> CardAtmosphere, isFast: () -> Boolean): Unit = coroutineScope {
    val changed = Channel<Unit>(Channel.CONFLATED)
    val durationScale = coroutineContext[MotionDurationScale]
    var omega = sqrt(ROOM_STIFFNESS)
    launch {
      snapshotFlow { target() to isFast() }.collect { (atmosphere, fast) ->
        // Letting go of a color changes nothing about where the room is heading, so it also keeps its pace.
        if (aim(atmosphere, fast)) {
          omega = sqrt(if (fast) DRAG_STIFFNESS else ROOM_STIFFNESS)
          changed.trySend(Unit)
        }
      }
    }
    for (change in changed) {
      if (isSettled) continue
      var last = withFrameNanos { it }
      var isDone = false
      while (!isDone) {
        withFrameNanos { now ->
          isDone = Snapshot.withoutReadObservation { step(motionSeconds(now - last, durationScale?.scaleFactor ?: 1f), omega) }
          last = now
        }
      }
    }
  }
}

// Follows the phone's animation speed setting. With animations off everything arrives at once.
internal fun motionSeconds(elapsedNanos: Long, durationScale: Float): Float =
  if (durationScale <= 0f) INSTANT_SECONDS else (elapsedNanos / 1_000_000_000f / durationScale).coerceAtMost(INSTANT_SECONDS)

private fun Color.writeTo(out: FloatArray) {
  val v = OKLAB_VECTOR.convertToVector(this)
  out[0] = v.v1
  out[1] = v.v2
  out[2] = v.v3
  out[3] = v.v4
}

// A spring that never overshoots, solved exactly, so its path does not depend on how the frames fall. Returns true at rest.
internal fun springStep(now: FloatArray, velocity: FloatArray, goal: FloatArray, omega: Float, seconds: Float): Boolean {
  val decay = exp(-omega * seconds)
  var isAtRest = true
  for (i in now.indices) {
    val offset = now[i] - goal[i]
    val slope = velocity[i] + omega * offset
    val nextOffset = (offset + slope * seconds) * decay
    velocity[i] = (slope - omega * (offset + slope * seconds)) * decay
    now[i] = goal[i] + nextOffset
    if (abs(nextOffset) > SETTLED || abs(velocity[i]) > SETTLED * omega) isAtRest = false
  }
  if (isAtRest) {
    goal.copyInto(now)
    velocity.fill(0f)
  }
  return isAtRest
}

@Composable
internal fun rememberAnimatedAtmosphere(target: () -> CardAtmosphere, isFast: () -> Boolean): AnimatedAtmosphere {
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  val atmosphere = remember(isRtl) { Snapshot.withoutReadObservation { AnimatedAtmosphere(target(), isRtl) } }
  LaunchedEffect(atmosphere) { atmosphere.follow(target, isFast) }
  return atmosphere
}

// Black, red, green and blue each map to one room colour, and blends between them (soft edges, ripples) map to the same blend.
// Each control stays one flat color. On a two-tone card, separate buttons pick it by where they sit on screen, while the
// dock tabs are one control and share the middle color.
internal fun Modifier.roomControlColors(atmosphere: AnimatedAtmosphere, x: Float = 0.5f, backdropProvider: () -> Color): Modifier = graphicsLayer {
  // The layer keeps each pixel's own alpha, so a translucent container is flattened onto what sits behind it.
  val tonal = atmosphere.tonalAt(x).compositeOver(backdropProvider())
  colorFilter = ColorFilter.colorMatrix(
    controlColorMatrix(tonal, atmosphere.onTonalContainer.value, atmosphere.activeContainer.value, atmosphere.onActiveContainer.value),
  )
}

internal fun controlColorMatrix(tonal: Color, onTonal: Color, active: Color, onActive: Color): ColorMatrix = ColorMatrix(
  floatArrayOf(
    onTonal.red - tonal.red, active.red - tonal.red, onActive.red - tonal.red, 0f, tonal.red * 255f,
    onTonal.green - tonal.green, active.green - tonal.green, onActive.green - tonal.green, 0f, tonal.green * 255f,
    onTonal.blue - tonal.blue, active.blue - tonal.blue, onActive.blue - tonal.blue, 0f, tonal.blue * 255f,
    0f, 0f, 0f, 1f, 0f,
  ),
)

internal fun Modifier.roomInk(colorProvider: () -> Color): Modifier = graphicsLayer { colorFilter = ColorFilter.tint(colorProvider()) }

internal fun heroBackdrop(atmosphere: AnimatedAtmosphere): Color = lerp(atmosphere.stageTop.value, atmosphere.stageBottom.value, 0.56f)
