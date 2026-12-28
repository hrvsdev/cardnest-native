package app.cardnest.ui.screens.wallet

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import app.cardnest.ui.components.card.CARD_CORNER_RADIUS
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.PresetCardShadow

private val REVEAL_SOFTNESS = 150.dp

/**
 * The search pill on its way to being a card. It grows as it is, then unfolds upwards and downwards, while the surface of the card
 * spreads over it from its Add button. All of it follows [progress], from 0 for the pill, so it runs backwards just as well.
 */
@Stable
internal class PillMorph(private val cardWidth: Dp, private val cardHeight: Dp, private val progress: () -> Float) {
  private fun part(from: Float, to: Float) = ((progress() - from) / (to - from)).coerceIn(0f, 1f)

  val width: Dp get() = lerp(PILL_WIDTH, cardWidth, FastOutSlowInEasing.transform(part(0f, 0.46f)))
  val pillScale get() = width / PILL_WIDTH
  val height: Dp get() = lerp(PILL_HEIGHT * pillScale, cardHeight, FastOutSlowInEasing.transform(part(0.08f, DONE)))

  /** What is written on the pill. */
  val labelIn get() = 1f - part(0.06f, 0.26f)

  /** How far the surface of the card has spread. */
  val revealed get() = part(0.08f, 0.58f)

  /** How far the pill has taken on the color of the card, ahead of its surface. */
  val tinted get() = FastOutSlowInEasing.transform(part(0.04f, 0.4f))

  /** Round at the ends like the pill, then with the corners of a card. */
  fun cornerAt(height: Dp): Dp = lerp(height / 2, CARD_CORNER_RADIUS, FastOutSlowInEasing.transform(((height - PILL_HEIGHT) / (cardHeight - PILL_HEIGHT) * 1.2f).coerceIn(0f, 1f)))

  /** For what has just the size of it. */
  val shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = with(density) { Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(cornerAt(size.height.toDp()).toPx()))) }
  }

  companion object {
    /** From here on it is a card in shape. */
    const val DONE = 0.62f
  }
}

private class MiddleShape(val width: Dp, val height: Dp, val corner: Dp) : Shape {
  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = with(density) {
    val left = (size.width - width.toPx()) / 2f
    val top = (size.height - height.toPx()) / 2f
    Outline.Rounded(RoundRect(left, top, size.width - left, size.height - top, CornerRadius(corner.toPx())))
  }
}

/** Leaves of a card only what [morph] has unfolded so far. */
internal fun Modifier.cutTo(morph: PillMorph, isCut: () -> Boolean) = graphicsLayer {
  clip = isCut()
  shape = if (clip) MiddleShape(morph.width, morph.height, morph.cornerAt(morph.height)) else RectangleShape
}

@Composable
internal fun MorphShadow(morph: PillMorph, atmosphere: AnimatedAtmosphere, isShown: () -> Boolean) {
  Box(
    Modifier.graphicsLayer {
      alpha = if (isShown()) 1f else 0f
      compositingStrategy = CompositingStrategy.ModulateAlpha
    }.layout { measurable, _ ->
      val shadow = measurable.measure(Constraints.fixed(morph.width.roundToPx(), morph.height.roundToPx()))
      layout(shadow.width, shadow.height) { shadow.place(0, 0) }
    },
  ) {
    PresetCardShadow(morph.shape, { atmosphere.lightMix.value }, sizeFactor = 2f)
  }
}

/**
 * What is left of the pill's own surface, giving way around its Add button first. It turns from [pill] to [tone], a color of the card,
 * or a white pill would lie across a light card like a second band of light.
 */
internal fun DrawScope.drawPillSurface(morph: PillMorph, pill: Color, tone: Color) {
  val color = lerp(pill, tone, morph.tinted)
  val softness = REVEAL_SOFTNESS.toPx()
  val radius = morph.revealed * (size.width * 0.8f + softness)
  if (radius <= 0f) return drawRect(color)
  val add = Offset(size.width / 2f + ((PILL_WIDTH - PILL_HEIGHT) / 2 * morph.pillScale).toPx(), size.height / 2f)
  // Eased at both ends, so that no edge shows.
  val from = (radius - softness) / radius
  val stops = Array(7) { step ->
    val at = step / 6f
    (from + (1f - from) * at).coerceAtLeast(0f) to color.copy(alpha = color.alpha * at * at * (3f - 2f * at))
  }
  drawRect(Brush.radialGradient(*stops, center = add, radius = radius))
}
