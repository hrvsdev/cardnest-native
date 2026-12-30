package app.cardnest.ui.screens.wallet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import app.cardnest.ui.components.card.CARD_CAMERA_DISTANCE_FACTOR
import app.cardnest.ui.components.card.CARD_CORNER_RADIUS
import app.cardnest.ui.components.card.CARD_SLAB_THICKNESS
import app.cardnest.ui.components.card.CardRimLightLayer
import app.cardnest.ui.components.card.CardSlabEdgeLayer
import app.cardnest.ui.components.card.CardSlabProjection
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.SlabPose
import app.cardnest.ui.components.card.cardUnifiedFaceSurface
import app.cardnest.ui.components.card.rememberCardShaderState
import app.cardnest.ui.motion.rememberTiltOffset
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.PresetCardShadow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What the pocket's card looks like before it is anyone's, in a dark room and in a light one. */
internal const val DARK_BLANK_CARD = "obsidian"
internal const val LIGHT_BLANK_CARD = "rose_gold"

private const val SHEEN_ASIDE = 0.5f

/**
 * A card for the pocket: a real one in material, edge and light, but with its faces left to [front] and [back]. It leans with the
 * phone, less so as [liveAmount] goes to 0. [turn] turns it further, in degrees: x leans it back and y spins it around. [overlay]
 * lies on the front without becoming part of its material. [near] is how far it is held closer to be typed on, which moves the light
 * out of the way. While [isTurnedOutside], whoever shows the card also turns it, and here [turn] only moves the light. As [dock] goes to 1 it lies in
 * the grid of presets like any card there: still, and lit by [dockTilt]. [lying] is how much it lies over something with either side up, and so
 * casts its shadow with the back up too.
 */
@Composable
internal fun PocketCard(
  spec: CardSurfaceSpec,
  atmosphere: AnimatedAtmosphere,
  liveAmount: () -> Float,
  turn: () -> Offset,
  modifier: Modifier = Modifier,
  near: () -> Float = { 0f },
  lying: () -> Float = { 0f },
  isTurnedOutside: () -> Boolean = { false },
  snapToken: Int = 0,
  dock: () -> Float = { 0f },
  dockTilt: () -> Offset = { Offset.Zero },
  pxScale: () -> Float = { 1f },
  isCovered: () -> Boolean = { false },
  overlay: @Composable BoxScope.() -> Unit,
  back: @Composable BoxScope.() -> Unit,
  front: @Composable BoxScope.() -> Unit,
) {
  val phoneTilt = rememberTiltOffset()
  val density = LocalDensity.current
  val thickness = with(density) { CARD_SLAB_THICKNESS.toPx() }
  val shaderState = rememberCardShaderState(spec = spec, animateTime = { liveAmount() > 0f && dock() == 0f }, snapToken = snapToken)
  val spin = { Math.toRadians(turn().y.toDouble()).toFloat() }
  val lean = { (liveAmount() * (1f - dock())).let { if (it > 0f) phoneTilt.value * it else Offset.Zero } }
  val drift = { liveAmount() * (1f - dock()) }
  // The light runs across the card as it spins.
  val tilt = { lean() + Offset(sin(spin()) * 0.42f + SHEEN_ASIDE * near(), 0f) + dockTilt() * dock() }
  val pose = {
    val turned = if (isTurnedOutside()) Offset.Zero else turn()
    val leant = lean() * abs(cos(spin()))
    SlabPose(rotationXDeg = turned.x - leant.y * 4.8f, rotationYDeg = turned.y + leant.x * 5.2f, scale = 1f, cameraDistance = CARD_CAMERA_DISTANCE_FACTOR * density.density)
  }
  val currentTurn by rememberUpdatedState(turn)
  val isShowingBack by remember { derivedStateOf { currentTurn().y.mod(360f) in 90f..270f } }

  // The face turned away stays ready but is not drawn, so turning the card over never has to build one.
  fun side(isBack: Boolean) = Modifier.fillMaxSize().graphicsLayer {
    val isHidden = isShowingBack != isBack
    alpha = if (isHidden) 0f else 1f
    translationX = if (isHidden) -size.width * 20f else 0f
    rotationY = if (isBack) 180f else 0f
  }

  Box(modifier) {
    Box(Modifier.matchParentSize().graphicsLayer {
      // Lost as the card turns in the air, and back once it lies flat again.
      val facing = if (isTurnedOutside()) 1f else cos(spin())
      val flat = if (facing < 0f) -facing * lying() else facing
      alpha = flat * flat * flat
      // Fading it as a finished picture would cut off all that lies outside the card.
      compositingStrategy = CompositingStrategy.ModulateAlpha
      scaleX = 0.2f + 0.8f * flat
    }) {
      PresetCardShadow(RoundedCornerShape(CARD_CORNER_RADIUS), { atmosphere.lightMix.value }, sizeFactor = 2f)
    }
    CardSlabEdgeLayer(CARD_CORNER_RADIUS, CARD_SLAB_THICKNESS, spec, pose, tiltProvider = tilt, liveColorsProvider = { shaderState.currentColors() })
    Box(
      Modifier.fillMaxSize().graphicsLayer {
        val turned = pose()
        val face = CardSlabProjection.computeFaceTransform(if (isShowingBack) thickness * 0.5f else -thickness * 0.5f, turned)
        // Drawn flat first and then turned, as the face material is slow to draw at an angle.
        compositingStrategy = CompositingStrategy.Offscreen
        rotationX = turned.rotationXDeg
        rotationY = turned.rotationYDeg
        scaleX = face.scale
        scaleY = face.scale
        translationX = face.translationX
        translationY = face.translationY
        cameraDistance = turned.cameraDistance
      },
    ) {
      Box(side(isBack = false)) {
        Box(Modifier.fillMaxSize().cardUnifiedFaceSurface(shaderState, tilt, cornerRadius = CARD_CORNER_RADIUS, isVisibleProvider = { !isShowingBack && !isCovered() }, pxScaleProvider = pxScale, driftAmountProvider = drift), content = front)
        overlay()
      }
      Box(side(isBack = true)) {
        Box(Modifier.fillMaxSize().cardUnifiedFaceSurface(shaderState, tilt, showStripe = true, cornerRadius = CARD_CORNER_RADIUS, isVisibleProvider = { isShowingBack && !isCovered() }, pxScaleProvider = pxScale, driftAmountProvider = drift), content = back)
      }
    }
    CardRimLightLayer(CARD_CORNER_RADIUS, CARD_SLAB_THICKNESS, isShowingBack = { isShowingBack }, finish = spec.finish, poseProvider = pose)
  }
}
