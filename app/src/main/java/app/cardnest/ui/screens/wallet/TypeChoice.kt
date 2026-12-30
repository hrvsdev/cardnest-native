package app.cardnest.ui.screens.wallet

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.cardnest.domain.model.CardType
import app.cardnest.ui.motion.CardNestHaptics
import kotlin.math.roundToInt

private val SLASH_ROOM = 28.dp
private const val SLASH_STRENGTH = 0.36f

private const val GLIDE_MS = 240
private val GLIDE = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * The value of the type. Before one is chosen there are the three to choose from, as strong as labels, while the other rows only show duller examples.
 * The chosen one goes to the beginning and stays alone, like any value. A tap on it brings the others back, and with them None, which is chosen like the
 * rest.
 */
@Composable
internal fun TypeChoice(chosen: CardType?, hasChosen: Boolean, onChoose: (CardType?) -> Unit, isReady: Boolean, textScale: Float, haptics: CardNestHaptics) {
  var isOpenAgain by remember { mutableStateOf(false) }
  LaunchedEffect(isReady) { if (!isReady) isOpenAgain = false }
  val isOpen = !hasChosen || isOpenAgain
  val measurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val options = remember { CardType.entries + null }
  val widths = remember(measurer, density) { options.map { measurer.measure(it.label, BLANK_PRINT).size.width.toFloat() } }

  BoxWithConstraints(Modifier.fillMaxSize().then(if (isOpen) Modifier.selectableGroup() else Modifier)) {
    // Large text takes some of the room between them.
    val gap = with(density) { minOf(SLASH_ROOM.toPx(), (constraints.maxWidth - widths.sum()) / (options.size - 1)).coerceAtLeast(10.dp.toPx()) }
    val places = options.indices.map { index -> widths.take(index).sum() + index * gap }
    val chosenIndex = if (hasChosen) options.indexOf(chosen) else -1
    val glides = options.mapIndexed { index, _ -> animateFloatAsState(if (index == chosenIndex && !isOpen) 0f else places[index], tween(GLIDE_MS, easing = GLIDE), label = "typePlace") }
    // What the chosen word glides over is only there as far as that word is away from it, so they never run into each other and nothing has to wait.
    fun clearOf(end: Float, room: Float) = if (chosenIndex < 0 || end > places[chosenIndex]) 1f else ((glides[chosenIndex].value - end) / room).coerceIn(0f, 1f)
    val slashes = options.indices.drop(1).map { index ->
      val isShown = isOpen && (index < options.lastIndex || hasChosen)
      animateFloatAsState(if (isShown) 1f else 0f, comeAndGo(isShown), label = "typeSlash")
    }
    Box(
      Modifier.fillMaxSize().padding(top = VALUE_TOP * textScale).drawBehind {
        val middle = PRINT.lineHeight.toPx() / 2f
        val half = 6.dp.toPx() * textScale
        val lean = 2.2.dp.toPx() * textScale
        slashes.forEachIndexed { index, shown ->
          val x = places[index + 1] - gap / 2f
          val strength = shown.value * clearOf(x + lean, gap / 2f - lean)
          if (strength > 0f) drawLine(INK.copy(alpha = SLASH_STRENGTH * strength), Offset(x - lean, middle + half), Offset(x + lean, middle - half), 1.1.dp.toPx(), StrokeCap.Round)
        }
      },
    )
    options.forEachIndexed { index, option ->
      key(option) {
        val isChosen = hasChosen && option == chosen
        val isShown = isChosen || (isOpen && (option != null || hasChosen))
        val source = remember { MutableInteractionSource() }
        val shown = animateFloatAsState(if (isShown) 1f else 0f, comeAndGo(isShown), label = "typeShown")
        val strength = animateFloatAsState(if (isChosen) 1f else QUIET, tween(120), label = "typeStrength")
        Box(Modifier.padding(top = VALUE_TOP * textScale).graphicsLayer { translationX = glides[index].value }.pressedIn(source).clearAndSetSemantics {}) {
          // In one weight or the other. Both at once would be seen side by side as it moves.
          val style = if (isChosen) BOLD_PRINT else BLANK_PRINT
          Text(option.label, Modifier.flushLeft(option.label, style).graphicsLayer { alpha = shown.value * strength.value * if (isChosen) 1f else clearOf(places[index] + widths[index], gap) }, style = style, color = INK, maxLines = 1, softWrap = false)
        }
        if (isShown) Box(
          Modifier
            // Halfway to the next one, or all of the row for the only one.
            .layout { measurable, constraints ->
              val from = if (isOpen) (places[index] - gap / 2f).coerceAtLeast(0f) else 0f
              val to = if (isOpen) (places[index] + widths[index] + gap / 2f).coerceAtMost(constraints.maxWidth.toFloat()) else constraints.maxWidth.toFloat()
              val placeable = measurable.measure(Constraints.fixed((to - from).roundToInt().coerceAtLeast(0), constraints.maxHeight))
              layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(from.roundToInt(), 0) }
            }
            .then(
              if (!isOpen) Modifier.clickable(source, indication = null, enabled = isReady, onClickLabel = "Change", role = Role.Button) {
                haptics.segmentTick()
                isOpenAgain = true
              }
              else Modifier.selectable(isChosen, source, indication = null, enabled = isReady, role = Role.RadioButton) {
                haptics.segmentTick()
                isOpenAgain = false
                onChoose(option)
              },
            )
            .semantics { contentDescription = option.label },
        )
      }
    }
  }
}

private val CardType?.label get() = this?.displayName ?: "None"

private fun comeAndGo(isShown: Boolean) = tween<Float>(if (isShown) 160 else 80)
