package app.cardnest.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import app.cardnest.ui.components.rememberIcon

object CardNestMotion {
  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun <T> fastSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun <T> defaultSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun <T> slowSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun <T> fastEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastEffectsSpec()

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun <T> defaultEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

  fun <T> cardFlipSpring(): SpringSpec<T> = spring(
    dampingRatio = 0.72f,
    stiffness = 260f,
  )

  fun <T> tactilePressSpring(): SpringSpec<T> = spring(
    dampingRatio = 0.56f,
    stiffness = 580f,
  )

  fun <T> spatialBouncySpring(): SpringSpec<T> = spring(
    dampingRatio = 0.64f,
    stiffness = 340f,
  )

  // For anything that makes room for something else. It never overshoots, or everything next to it would bounce along.
  fun <T> layoutSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 440f,
    visibilityThreshold = visibilityThreshold,
  )

  fun <T> visualEffectSpring(): SpringSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 380f,
  )

  fun <T> surfaceMorphSpring(): SpringSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 220f,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MorphPolygonShape(private val morph: Morph, private val progress: Float, private val rotationDegrees: Float = 0f) : Shape {
  private val matrix = Matrix()

  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
    val path = morph.toPath(progress.coerceIn(0f, 1f), Path())
    matrix.reset()
    matrix.scale(size.width, size.height)
    if (rotationDegrees != 0f) {
      matrix.translate(0.5f, 0.5f)
      matrix.rotateZ(rotationDegrees)
      matrix.translate(-0.5f, -0.5f)
    }
    path.transform(matrix)
    return Outline.Generic(path)
  }
}

@Composable
fun Modifier.tactilePress(enabled: Boolean = true, pressedScale: Float = 0.96f, hapticEnabled: Boolean = true, interactionSource: MutableInteractionSource? = null, onClick: () -> Unit): Modifier {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val isPressed by source.collectIsPressedAsState()
  val haptics = rememberCardNestHaptics()

  val scaleState = animateFloatAsState(
    targetValue = if (isPressed && enabled) pressedScale else 1f,
    animationSpec = CardNestMotion.fastSpatial(),
    label = "tactilePressScale",
  )

  return this
    .graphicsLayer {
      val currentScale = scaleState.value
      scaleX = currentScale
      scaleY = currentScale
    }
    .clickable(
      interactionSource = source,
      indication = null,
      enabled = enabled,
      onClick = {
        if (hapticEnabled) {
          haptics.segmentTick()
        }

        onClick()
      },
    )
}

@Composable
fun AnimatedMorphIcon(active: Boolean, idleIconRes: Int, activeIconRes: Int, contentDescription: String?, tint: Color, modifier: Modifier = Modifier) {
  val enterScaleSpec = CardNestMotion.fastSpatial<Float>()
  val exitSpec = CardNestMotion.fastEffects<Float>()
  val transitionSpec: AnimatedContentTransitionScope<Boolean>.() -> ContentTransform = {
    (scaleIn(initialScale = 0.68f, animationSpec = enterScaleSpec) + fadeIn(exitSpec)) togetherWith
      (scaleOut(targetScale = 0.68f, animationSpec = exitSpec) + fadeOut(exitSpec))
  }

  AnimatedContent(active, transitionSpec = transitionSpec, label = "morphIcon") { isActive ->
    Icon(
      painter = rememberIcon(if (isActive) activeIconRes else idleIconRes),
      contentDescription = contentDescription,
      tint = tint,
      modifier = modifier,
    )
  }
}
