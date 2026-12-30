package app.cardnest.ui.screens.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

/** What a dock does while its tabs change. Its height follows the same one, so it moves as one piece with them. */
internal fun <T> tabSpring(visibilityThreshold: T? = null) = spring(dampingRatio = 1f, stiffness = 260f, visibilityThreshold = visibilityThreshold)

// What slides past an edge has faded out completely before it gets there, so nothing is ever cut off by it. Text at rest lies no closer than 22 dp, and
// by the time it has come as close as CLEAR_EDGE the fading is there in full.
private val CLEAR_EDGE = 4.dp
private val SOFT_EDGE = 32.dp
private val EDGE_AFTER = 14.dp
private val SOFT_STOPS = List(9) { it / 8f }

// Under the top of a dock that closes over it.
private val TOP_EDGE = 24.dp

// In widths of the page.
private const val DISSOLVE_FROM = 0.04f
private const val DISSOLVE_TO = 0.86f
private const val FIRST_BUILD_DELAY_MS = 900L
private const val NEXT_BUILD_DELAY_MS = 160L
private const val CATCH_UP_DELAY_MS = 650L

private fun smooth(share: Float) = share.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** Fades what slides past one end of [axis], which is at [edge] now, after [travelled] pixels of it. [isAtEnd] is for the right or the lower one. */
internal fun DrawScope.fadeAtEdge(axis: Orientation, edge: Float, travelled: Float, isAtEnd: Boolean = false, reach: Dp = SOFT_EDGE) {
  val strength = smooth(travelled / EDGE_AFTER.toPx())
  if (strength == 0f) return
  val stops = SOFT_STOPS.map { Color.Black.copy(alpha = 1f - strength * (1f - smooth(it))) }
  val inwards = if (isAtEnd) -1f else 1f
  val clear = edge + inwards * CLEAR_EDGE.toPx()
  val full = clear + inwards * reach.toPx()
  val brush = if (axis == Orientation.Horizontal) Brush.linearGradient(stops, Offset(clear, 0f), Offset(full, 0f)) else Brush.linearGradient(stops, Offset(0f, clear), Offset(0f, full))
  drawRect(brush, blendMode = BlendMode.DstIn)
}

private class TabMotion(isShown: Boolean) {
  /** How far it is from its place, in its own widths. */
  val slide = Animatable(0f)
  var isPlaced by mutableStateOf(isShown)
}

/**
 * How a tab is left while its grid is open. The page is carried away sideways as it lies, in one move with the dock, which closes, and the card, which is
 * lifted out of it. Whoever comes back finds the strip, unless the page can still be seen: then all of it runs backwards, and [reopen] has to see to the
 * grid. [openness] is 1 with the grid all there. [restHeight] is how high another tab is at rest, or null if it knows that itself.
 */
@Stable
internal class TabDeparture<T>(val tab: T, val restHeight: () -> Int? = { null }, val reopen: () -> Unit, val openness: () -> Float) {
  var isUnderway by mutableStateOf(false)
    private set
  internal var fullHeight = 0
  private val held = Animatable(0f)

  /** How open the grid on the page looks. */
  val pageOpenness get() = if (!isUnderway) openness() else if (isComingBack) maxOf(openness(), held.value) else held.value
  private var isComingBack by mutableStateOf(false)

  internal suspend fun begin() {
    isComingBack = false
    if (isUnderway) return
    held.snapTo(openness().coerceIn(0f, 1f))
    isUnderway = true
  }

  /** Back on the tab, with its page [away] by so many widths. */
  internal suspend fun comeBack(away: Float, goneAt: Float) {
    if (away < goneAt) {
      isComingBack = true
      reopen()
    } else {
      // It is the strip that slides in, and a finger may already open that on its way.
      end()
    }
  }

  /** On its way back it is as open as it was left, until a finger closes the grid: then it goes along with that. */
  internal suspend fun followFinger() {
    if (!isComingBack) return
    // It still closes for a moment as it turns around. Only what falls after it has risen again is a finger.
    var least = 1f
    var most = 0f
    snapshotFlow { openness() }.first { now ->
      least = minOf(least, now)
      if (now > least + 0.01f) most = maxOf(most, now)
      now < most - 0.01f
    }
    held.animateTo(0f, spring(dampingRatio = 1f, stiffness = 900f))
  }

  /** It is back in its place. A finger may have caught the grid before that. */
  internal suspend fun land() {
    if (isComingBack && openness() < 0.99f) held.animateTo(0f, SPRING)
  }

  internal fun end() {
    isUnderway = false
    isComingBack = false
  }

  companion object {
    /** Below this there is nothing to carry away, and the tab just changes. */
    const val LEAST = 0.05f
    val SPRING = spring<Float>(dampingRatio = 1f, stiffness = 150f, visibilityThreshold = 0.0004f)
  }
}

/**
 * Shows one tab at a time. They lie side by side in their order and slide past, dissolving and fading out towards the edges of the screen. Unlike AnimatedContent it keeps every tab it has built: throwing
 * one away and building the next took up to three frames, right as the slide started. Tabs that have not been opened yet are
 * built one by one while the screen is at rest. A tab out of sight is not measured, placed or drawn.
 *
 * [content] is told whether its tab is the open one, so a hidden tab can stop following things that change every frame.
 */
@Composable
internal fun <T : Enum<T>> StudioTabStage(tabs: List<T>, activeTab: T, isAtRest: () -> Boolean, departure: TabDeparture<T>? = null, modifier: Modifier = Modifier, content: @Composable (tab: T, isActive: Boolean) -> Unit) {
  val built = remember { mutableStateListOf(activeTab) }
  if (activeTab !in built) built.add(activeTab)

  val motions = remember { tabs.associateWith { TabMotion(it == activeTab) } }
  var shownTab by remember { mutableStateOf(activeTab) }

  LaunchedEffect(activeTab) {
    val previous = shownTab
    if (previous == activeTab) return@LaunchedEffect
    shownTab = activeTab

    if (departure != null && previous == departure.tab && departure.openness() > TabDeparture.LEAST) departure.begin()
    val isDeparting = departure?.isUnderway == true
    if (departure != null && isDeparting && activeTab == departure.tab) departure.comeBack(motions.getValue(activeTab).let { if (it.isPlaced) abs(it.slide.value) else 1f }, goneAt = DISSOLVE_TO)
    val spec = if (isDeparting) TabDeparture.SPRING else tabSpring(0.0005f)
    val moves = mutableListOf<Job>()

    val placed = tabs.map(motions::getValue).filter { it.isPlaced }
    val entering = motions.getValue(activeTab)
    // Coming back before it was gone picks up from where it is. Otherwise it follows the ones on their way out, edge to edge.
    if (!entering.isPlaced) {
      val isAhead = activeTab.ordinal > previous.ordinal
      val speed = placed.firstOrNull()?.slide?.velocity ?: 0f
      entering.slide.snapTo(if (isAhead) (placed.maxOfOrNull { it.slide.value } ?: 0f) + 1f else (placed.minOfOrNull { it.slide.value } ?: 0f) - 1f)
      entering.isPlaced = true
      moves += launch { entering.slide.animateTo(0f, spec, speed) }
    } else {
      moves += launch { entering.slide.animateTo(0f, spec) }
    }
    // All of them move by as much, as if they were one strip.
    val way = -entering.slide.value
    for (motion in placed) {
      if (motion === entering) continue
      val exit = motion.slide.value + way
      moves += launch {
        motion.slide.animateTo(exit, spec)
        motion.isPlaced = false
      }
    }
    if (departure != null && isDeparting) {
      if (activeTab != departure.tab) snapshotFlow { departure.openness() }.first { it < 0.0005f }
      val following = launch { if (activeTab == departure.tab) departure.followFinger() }
      moves.joinAll()
      following.cancel()
      if (activeTab == departure.tab) departure.land()
      departure.end()
    }
  }

  LaunchedEffect(Unit) {
    delay(FIRST_BUILD_DELAY_MS)
    for (tab in tabs) {
      if (tab in built) continue
      while (!isAtRest()) delay(NEXT_BUILD_DELAY_MS)
      withFrameNanos {}
      if (tab !in built) built.add(tab)
      delay(NEXT_BUILD_DELAY_MS)
    }
  }

  val openTab by rememberUpdatedState(activeTab)
  val topFade = { if (departure?.isUnderway == true) departure.openness().coerceIn(0f, 1f).let { (it * (1f - it) * 20f).coerceAtMost(1f) } else 0f }
  Box(
    modifier
      .graphicsLayer { compositingStrategy = if (topFade() > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
      .drawWithContent {
        drawContent()
        val top = topFade()
        if (top > 0f) drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 1f - top), Color.Black), endY = TOP_EDGE.toPx()), blendMode = BlendMode.DstIn)
      },
  ) {
    for (tab in tabs) {
      if (tab !in built) continue
      key(tab) {
        val motion = motions.getValue(tab)
        val hasMeasured = remember { booleanArrayOf(false) }
        Box(
          Modifier
            // The open tab is on top, or the one fading out over it would swallow its first touches.
            .zIndex(if (tab == activeTab) 1f else 0f)
            .layout { measurable, constraints ->
              if (motion.isPlaced) {
                val isLeft = tab == departure?.tab
                val height = when {
                  departure == null -> constraints.maxHeight
                  !departure.isUnderway -> constraints.maxHeight.also { if (isLeft) departure.fullHeight = it }
                  isLeft -> maxOf(departure.fullHeight, constraints.maxHeight)
                  else -> departure.restHeight()?.coerceAtMost(constraints.maxHeight) ?: constraints.maxHeight
                }
                val placeable = measurable.measure(if (height == constraints.maxHeight) constraints else constraints.copy(minHeight = height, maxHeight = height))
                hasMeasured[0] = true
                // All stand on the same ground, so only the top of the dock moves up or down.
                layout(placeable.width, constraints.maxHeight) { placeable.place((motion.slide.value.coerceIn(-1f, 1f) * placeable.width).roundToInt(), constraints.maxHeight - height) }
              } else if (!hasMeasured[0]) {
                // Measure each pre-built hidden tab once so text layout never spikes the first visible frame.
                measurable.measure(constraints)
                hasMeasured[0] = true
                layout(constraints.minWidth, constraints.minHeight) {}
              } else {
                layout(constraints.minWidth, constraints.minHeight) {}
              }
            }
            // The next page of an open grid waits just past this one's edge, where another tab is now.
            .graphicsLayer {
              val slide = motion.slide.value
              val away = abs(slide)
              clip = away != 0f
              compositingStrategy = if (away == 0f) CompositingStrategy.Auto else CompositingStrategy.Offscreen
              // It dissolves on its way as well, so the two never stand side by side at full strength.
              alpha = 1f - smooth((away - DISSOLVE_FROM) / (DISSOLVE_TO - DISSOLVE_FROM))
            }
            .drawWithContent {
              drawContent()
              val slide = motion.slide.value
              if (slide == 0f || abs(slide) >= 1f) return@drawWithContent
              // Only at the edge of the screen it leaves or comes in by.
              fadeAtEdge(Orientation.Horizontal, edge = if (slide < 0f) -slide * size.width else (1f - slide) * size.width, travelled = abs(slide) * size.width, isAtEnd = slide > 0f)
            }
            // A finger still down on a tab as it is left would go on changing the card, because the tab is kept.
            .pointerInput(tab) {
              awaitPointerEventScope {
                while (true) {
                  val event = awaitPointerEvent(PointerEventPass.Initial)
                  if (tab != openTab) event.changes.forEach { it.consume() }
                }
              }
            },
        ) {
          content(tab, tab == activeTab)
        }
      }
    }
  }
}

// Follows a value while its tab is open. A hidden tab catches up a little after the last change, when nothing is moving, so it is
// ready when opened but adds nothing to the frame that made the change.
@Composable
internal fun <T> heldWhileHidden(isActive: Boolean, catchUpDelayMs: Long = CATCH_UP_DELAY_MS, value: () -> T): T {
  val latest = value()
  val held = remember { mutableStateOf(latest) }
  if (isActive) held.value = latest
  LaunchedEffect(latest, isActive) {
    if (isActive || held.value == latest) return@LaunchedEffect
    delay(catchUpDelayMs)
    held.value = latest
  }
  return held.value
}
