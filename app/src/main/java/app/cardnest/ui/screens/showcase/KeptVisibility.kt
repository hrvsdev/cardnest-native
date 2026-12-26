package app.cardnest.ui.screens.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import app.cardnest.ui.motion.CardNestMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REST_CHECK_MS = 100L
private const val FADE_OUT_MS = 90
private const val FADE_IN_MS = 140
private const val FADE_IN_DELAY_MS = 45

/**
 * Shows and hides controls, like AnimatedVisibility, but keeps them built while hidden. Buttons are slow to build, and building
 * them again held up the first frame of the animation that brings them back.
 *
 * With [opensSpace] the room they need opens and closes smoothly around them. Without it they only fade, and hold on to their
 * place until they are gone. They are never cut off on the way.
 *
 * Controls that start hidden are built after [buildDelayMs], the next time nothing on screen moves.
 */
@Composable
internal fun KeptVisibility(visible: Boolean, isAtRest: () -> Boolean, buildDelayMs: Long, modifier: Modifier = Modifier, opensSpace: Boolean = true, content: @Composable () -> Unit) {
  var isBuilt by remember { mutableStateOf(visible) }
  if (visible) isBuilt = true
  val open = remember { Animatable(if (visible) 1f else 0f) }
  val alpha = remember { Animatable(if (visible) 1f else 0f) }
  var isPlaced by remember { mutableStateOf(visible) }

  LaunchedEffect(visible) {
    if (visible) isPlaced = true
    if (opensSpace) launch { open.animateTo(if (visible) 1f else 0f, CardNestMotion.layoutSpring(0.001f)) }
    alpha.animateTo(if (visible) 1f else 0f, if (visible) tween(FADE_IN_MS, FADE_IN_DELAY_MS) else tween(FADE_OUT_MS))
    if (!visible) isPlaced = false
  }

  LaunchedEffect(Unit) {
    if (isBuilt) return@LaunchedEffect
    delay(buildDelayMs)
    while (!isAtRest()) delay(REST_CHECK_MS)
    withFrameNanos {}
    isBuilt = true
  }

  if (!isBuilt) return
  val hasMeasured = remember { booleanArrayOf(false) }
  Box(
    modifier
      .layout { measurable, constraints ->
        val share = if (opensSpace) open.value.coerceIn(0f, 1f) else if (isPlaced) 1f else 0f
        if (share == 0f && !isPlaced && hasMeasured[0]) return@layout layout(0, 0) {}
        // Measured once even while hidden, so that is done too by the time it shows.
        val placeable = measurable.measure(constraints)
        hasMeasured[0] = true
        layout(if (share == 0f) 0 else placeable.width, (placeable.height * share).roundToInt()) {
          if (isPlaced) placeable.place(0, 0)
        }
      }
      .graphicsLayer { this.alpha = alpha.value },
  ) {
    content()
  }
}
