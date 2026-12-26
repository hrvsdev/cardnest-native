package app.cardnest.ui.screens.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import app.cardnest.ui.motion.CardNestMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// How far a tab slides as it comes or goes, as a share of its width.
private const val TAB_SLIDE = 0.06f

// The old tab clears before the new one shows, so two sets of controls are never read on top of each other.
private const val FADE_OUT_MS = 70
private const val FADE_IN_MS = 130
private const val FADE_IN_DELAY_MS = 45
private const val FIRST_BUILD_DELAY_MS = 900L
private const val NEXT_BUILD_DELAY_MS = 160L
private const val CATCH_UP_DELAY_MS = 650L

private class TabMotion(isShown: Boolean) {
  val alpha = Animatable(if (isShown) 1f else 0f)
  val slide = Animatable(0f)
  var isPlaced by mutableStateOf(isShown)

  // Where it is leaving to. Kept if another tab is picked meanwhile, so it never turns around.
  var exitSlide: Float? = null
}

/**
 * Shows one tab at a time, sliding and fading between them. Unlike AnimatedContent it keeps every tab it has built: throwing
 * one away and building the next took up to three frames, right as the slide started. Tabs that have not been opened yet are
 * built one by one while the screen is at rest. A tab out of sight is not measured, placed or drawn.
 *
 * [content] is told whether its tab is the open one, so a hidden tab can stop following things that change every frame.
 */
@Composable
internal fun <T : Enum<T>> StudioTabStage(tabs: List<T>, activeTab: T, fadesOnly: (leaving: T, entering: T) -> Boolean, isAtRest: () -> Boolean, modifier: Modifier = Modifier, content: @Composable (tab: T, isActive: Boolean) -> Unit) {
  val built = remember { mutableStateListOf(activeTab) }
  if (activeTab !in built) built.add(activeTab)

  val motions = remember { tabs.associateWith { TabMotion(it == activeTab) } }
  var shownTab by remember { mutableStateOf(activeTab) }

  LaunchedEffect(activeTab) {
    val previous = shownTab
    if (previous == activeTab) return@LaunchedEffect
    shownTab = activeTab

    val isFadeOnly = fadesOnly(previous, activeTab)
    val direction = if (activeTab.ordinal >= previous.ordinal) 1f else -1f
    val slideSpec = CardNestMotion.layoutSpring(0.0005f)

    for (tab in tabs) {
      val motion = motions.getValue(tab)
      if (tab == activeTab) {
        motion.exitSlide = null
        // Coming back before it was gone picks up from where it is.
        if (!motion.isPlaced) {
          motion.alpha.snapTo(0f)
          motion.slide.snapTo(if (isFadeOnly) 0f else direction * TAB_SLIDE)
          motion.isPlaced = true
        }
        launch { motion.alpha.animateTo(1f, tween(FADE_IN_MS, FADE_IN_DELAY_MS)) }
        launch { motion.slide.animateTo(0f, slideSpec) }
      } else if (motion.isPlaced) {
        val exit = motion.exitSlide ?: (if (isFadeOnly) 0f else -direction * TAB_SLIDE).also { motion.exitSlide = it }
        launch { motion.slide.animateTo(exit, slideSpec) }
        launch {
          motion.alpha.animateTo(0f, tween(FADE_OUT_MS))
          motion.isPlaced = false
          motion.exitSlide = null
        }
      }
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
  Box(modifier) {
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
                val placeable = measurable.measure(constraints)
                hasMeasured[0] = true
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
              } else if (!hasMeasured[0]) {
                // Measure each pre-built hidden tab once so text layout never spikes the first visible frame.
                measurable.measure(constraints)
                hasMeasured[0] = true
                layout(constraints.minWidth, constraints.minHeight) {}
              } else {
                layout(constraints.minWidth, constraints.minHeight) {}
              }
            }
            .graphicsLayer {
              alpha = motion.alpha.value
              translationX = motion.slide.value * size.width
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
