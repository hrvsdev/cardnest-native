package app.cardnest.ui.screens.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import app.cardnest.ui.motion.CardNestMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Springs stop 0.01 short of their target. Counted in thousandths of the full size, that is far below a pixel.
private const val FULL = 1000f
private const val REST_CHECK_MS = 100L

/**
 * Shows and hides controls by opening up their space, like AnimatedVisibility, but keeps them built while hidden. Buttons are
 * slow to build, and building them again held up the first frame of the animation that brings them back.
 *
 * Controls that start hidden are built after [buildDelayMs], the next time nothing on screen moves.
 */
@Composable
internal fun KeptVisibility(visible: Boolean, isAtRest: () -> Boolean, buildDelayMs: Long, modifier: Modifier = Modifier, isHorizontal: Boolean = false, content: @Composable () -> Unit) {
  var isBuilt by remember { mutableStateOf(visible) }
  if (visible) isBuilt = true
  val open = remember { Animatable(if (visible) FULL else 0f) }
  val alpha = remember { Animatable(if (visible) 1f else 0f) }
  val sizeSpec = CardNestMotion.defaultSpatial<Float>()
  val fadeSpec = CardNestMotion.fastEffects<Float>()

  LaunchedEffect(visible) {
    launch { open.animateTo(if (visible) FULL else 0f, sizeSpec) }
    launch { alpha.animateTo(if (visible) 1f else 0f, fadeSpec) }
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
      .clipToBounds()
      .layout { measurable, constraints ->
        val share = (open.value / FULL).coerceAtLeast(0f)
        if (share == 0f && hasMeasured[0]) return@layout layout(0, 0) {}
        // Measured once even while hidden, so that is done too by the time it shows.
        val placeable = measurable.measure(constraints)
        hasMeasured[0] = true
        if (share == 0f) return@layout layout(0, 0) {}
        val width = if (isHorizontal) (placeable.width * share).roundToInt() else placeable.width
        val height = if (isHorizontal) placeable.height else (placeable.height * share).roundToInt()
        layout(width, height) { placeable.place(width - placeable.width, height - placeable.height) }
      }
      .graphicsLayer { this.alpha = alpha.value },
  ) {
    content()
  }
}
