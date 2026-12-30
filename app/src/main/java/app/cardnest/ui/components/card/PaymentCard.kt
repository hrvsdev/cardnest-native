package app.cardnest.ui.components.card

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp as lerpOffset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.cardnest.R
import app.cardnest.domain.card.CardFormatter
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.motion.tactilePress
import app.cardnest.ui.theme.CardFonts
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val CARD_ASPECT_RATIO = 1.586f
private const val SECRET_AUTO_HIDE_MS = 15_000L

/** Which security codes on the back are readable. They hide themselves again after a while and whenever the card turns to its front. */
@Stable
class CardSecrets {
  var isCvvShown by mutableStateOf(false)
  var isPinShown by mutableStateOf(false)
  val isAnyShown get() = isCvvShown || isPinShown

  fun showBoth(shown: Boolean) {
    isCvvShown = shown
    isPinShown = shown
  }
}
private const val BACK_FACE_BUILD_DELAY_MS = 450L

internal val CARD_CORNER_RADIUS = 22.dp

@Composable
fun PaymentCard(card: CardRecord, isMasked: Boolean, isFlipped: Boolean, modifier: Modifier = Modifier, secrets: CardSecrets = remember(card.id) { CardSecrets() }, surfaceSpec: CardSurfaceSpec = remember(card.appearance) { CardPresets.resolve(card.appearance) }, tiltProvider: () -> Offset = { Offset.Zero }, liveColorsProvider: (() -> List<Color>?)? = null, snapToken: Int = 0, animateSurface: () -> Boolean = { true }, pxScaleProvider: () -> Float = { 1f }, dockProgressProvider: () -> Float = { 0f }, dockTiltProvider: () -> Offset = { Offset.Zero }, isCoveredProvider: () -> Boolean = { false }, flipAngle: Animatable<Float, AnimationVector1D> = remember { Animatable(if (isFlipped) 180f else 0f) }, onFlipToggle: (() -> Unit)? = null) {
  val density = LocalDensity.current.density
  val cardHaptics = rememberCardNestHaptics()
  val scope = rememberCoroutineScope()
  val currentOnFlipToggle by rememberUpdatedState(onFlipToggle)
  val currentIsFlipped by rememberUpdatedState(isFlipped)

  val dragTiltX = remember { Animatable(0f) }
  val dragTiltY = remember { Animatable(0f) }
  var isDragging by remember { mutableStateOf(false) }

  // The half turn the card rests on, or is on its way to.
  val restHalfTurns = remember { mutableIntStateOf((flipAngle.value / 180f).roundToInt()) }

  LaunchedEffect(isFlipped) {
    // A drag settles the card itself, on whichever face it ends up asking for.
    if (isDragging || CardFlip.isBack(restHalfTurns.intValue) == isFlipped) return@LaunchedEffect
    restHalfTurns.intValue = CardFlip.restForFace(flipAngle.value, restHalfTurns.intValue, isFlipped)
    val target = restHalfTurns.intValue * 180f
    scope.launch { flipAngle.animateTo(target, CardNestMotion.cardFlipSpring()) }
  }

  val isShowingBack by remember {
    derivedStateOf {
      val normalized = ((flipAngle.value % 360f) + 360f) % 360f
      normalized in 90f..270f
    }
  }

  // The back is built shortly after the card appears and then kept, so turning the card never builds a face halfway round.
  var isBackBuilt by remember { mutableStateOf(isFlipped) }
  LaunchedEffect(isFlipped) {
    if (!isBackBuilt) {
      if (!isFlipped) delay(BACK_FACE_BUILD_DELAY_MS)
      isBackBuilt = true
    }
  }

  LaunchedEffect(isFlipped) {
    if (!isFlipped) {
      secrets.showBoth(false)
    }
  }

  LaunchedEffect(secrets.isCvvShown) {
    if (secrets.isCvvShown) {
      delay(SECRET_AUTO_HIDE_MS)
      secrets.isCvvShown = false
    }
  }

  LaunchedEffect(secrets.isPinShown) {
    if (secrets.isPinShown) {
      delay(SECRET_AUTO_HIDE_MS)
      secrets.isPinShown = false
    }
  }

  val combinedTiltProvider: () -> Offset = {
    val sensor = tiltProvider()
    val flipRad = (flipAngle.value / 180f) * PI.toFloat()
    val freeTilt = Offset(
      x = (sensor.x + dragTiltX.value + sin(flipRad) * 0.42f).coerceIn(-1.2f, 1.2f),
      y = (sensor.y + dragTiltY.value).coerceIn(-1.2f, 1.2f),
    )
    lerpOffset(freeTilt, dockTiltProvider(), dockProgressProvider())
  }

  val flipClickModifier = if (onFlipToggle != null) {
    Modifier.tactilePress(pressedScale = 0.978f, hapticEnabled = false) {
      cardHaptics.threshold()
      currentOnFlipToggle?.invoke()
    }
  } else {
    Modifier
  }

  val gestureModifier = if (onFlipToggle != null) {
    Modifier.pointerInput(Unit) {
      var dragStartAngle = 0f
      var dragAccumX = 0f
      var dragAccumY = 0f
      var hasTicked = false
      var lastMoveMs = 0L
      val velocityTracker = VelocityTracker()

      fun draggedDegrees() = ((dragAccumX / size.width.toFloat()) * CardFlip.DEGREES_PER_WIDTH).coerceIn(-135f, 135f)

      fun settle(halfTurns: Int, degreesPerSec: Float) {
        isDragging = false
        restHalfTurns.intValue = halfTurns
        if (CardFlip.isBack(halfTurns) != currentIsFlipped) {
          if (!hasTicked) cardHaptics.threshold()
          currentOnFlipToggle?.invoke()
        }
        scope.launch { dragTiltX.animateTo(0f, CardNestMotion.spatialBouncySpring()) }
        scope.launch { dragTiltY.animateTo(0f, CardNestMotion.spatialBouncySpring()) }
        scope.launch { flipAngle.animateTo(halfTurns * 180f, CardNestMotion.cardFlipSpring(), degreesPerSec) }
      }

      fun cancelDrag() = settle(CardFlip.restForFace(flipAngle.value, restHalfTurns.intValue, currentIsFlipped), 0f)

      try {
        detectDragGestures(
          onDragStart = {
            isDragging = true
            isBackBuilt = true
            dragStartAngle = flipAngle.value
            dragAccumX = 0f
            dragAccumY = 0f
            hasTicked = false
            velocityTracker.resetTracking()
          },
          onDragEnd = {
            val isHeldStill = SystemClock.uptimeMillis() - lastMoveMs > 80L
            val velocityX = if (isHeldStill) 0f else velocityTracker.calculateVelocity().x
            val degreesPerSec = (velocityX / size.width) * CardFlip.DEGREES_PER_WIDTH
            val rest = CardFlip.restAfterDrag(dragStartAngle, restHalfTurns.intValue, draggedDegrees(), degreesPerSec)
            settle(rest, degreesPerSec.coerceIn(-CardFlip.MAX_DEGREES_PER_SEC, CardFlip.MAX_DEGREES_PER_SEC))
          },
          onDragCancel = { cancelDrag() },
          onDrag = { change, dragAmount ->
            change.consume()
            velocityTracker.addPointerInputChange(change)
            lastMoveMs = change.uptimeMillis
            dragAccumX += dragAmount.x
            dragAccumY += dragAmount.y

            val normX = (dragAccumX / (size.width * 0.45f)).coerceIn(-1f, 1f)
            val normY = (dragAccumY / (size.height * 0.55f)).coerceIn(-1f, 1f)
            val turned = draggedDegrees()

            // Felt once, where letting go starts to turn the card over.
            if (!hasTicked && abs(turned) > CardFlip.COMMIT_DEGREES) {
              hasTicked = true
              cardHaptics.threshold()
            }

            scope.launch {
              dragTiltX.snapTo(normX)
              dragTiltY.snapTo(normY)
              flipAngle.snapTo(dragStartAngle + turned)
            }
          },
        )
      } finally {
        // The grid opening takes the gesture away without cancelling the drag.
        if (isDragging) cancelDrag()
      }
    }
  } else {
    Modifier
  }

  // New details fade in where the old ones were, instead of switching under the finger.
  var shownCard by remember(card.id) { mutableStateOf(card) }
  val printAmount = remember { Animatable(1f) }
  LaunchedEffect(card) {
    if (shownCard != card) {
      printAmount.animateTo(0f, tween(80))
      shownCard = card
      withFrameNanos {}
    }
    if (printAmount.value < 1f) printAmount.animateTo(1f, tween(180))
  }

  val thicknessPx = with(LocalDensity.current) { CARD_SLAB_THICKNESS.toPx() }

  val poseProvider: () -> SlabPose = {
    val tilt = tiltProvider()
    val flip = flipAngle.value
    val swingRad = (flip / 180f) * PI.toFloat()
    val midFlipDip = 1f - 0.05f * abs(sin(swingRad))
    val restWeight = (1f - abs(sin(swingRad))).coerceIn(0f, 1f)

    val free = 1f - dockProgressProvider()
    SlabPose(
      rotationXDeg = (-(tilt.y * 4.8f) - (dragTiltY.value * 11.5f)) * free,
      rotationYDeg = flip + (tilt.x * 5.2f * restWeight * free),
      scale = midFlipDip,
      cameraDistance = CARD_CAMERA_DISTANCE_FACTOR * density,
    )
  }

  val outerCardModifier = modifier
    .fillMaxWidth()
    .aspectRatio(CARD_ASPECT_RATIO)
    .then(gestureModifier)
    .then(flipClickModifier)

  val shaderState = rememberCardShaderState(
    spec = surfaceSpec,
    animateTime = animateSurface,
    morphTransitions = true,
    snapToken = snapToken,
  )

  val activeFaceModifier = Modifier
    .fillMaxSize()
    .graphicsLayer {
      val pose = poseProvider()
      // Draw the face flat into its own texture, then turn the texture. Run through a steep perspective, the face shader
      // needs a huge work area: the renderer stalls for up to 200ms and leaves the face out near edge-on.
      compositingStrategy = CompositingStrategy.Offscreen

      val activeFaceZ = if (isShowingBack) thicknessPx * 0.5f else -thicknessPx * 0.5f
      val faceTransform = CardSlabProjection.computeFaceTransform(activeFaceZ, pose)

      rotationX = pose.rotationXDeg
      rotationY = pose.rotationYDeg
      scaleX = faceTransform.scale
      scaleY = faceTransform.scale
      translationX = faceTransform.translationX
      translationY = faceTransform.translationY
      cameraDistance = pose.cameraDistance
    }

  // The hidden face stays recorded but is transparent and parked far away, so it costs no GPU time and takes no touches.
  fun faceShellModifier(isBack: Boolean) = Modifier
    .fillMaxSize()
    .graphicsLayer {
      val isHidden = isShowingBack != isBack
      alpha = if (isHidden) 0f else 1f
      translationX = if (isHidden) -size.width * 20f else 0f
      rotationY = if (isBack) 180f else 0f
    }

  val unifiedFrontModifier = Modifier
    .fillMaxSize()
    .cardUnifiedFaceSurface(
      state = shaderState,
      tiltProvider = combinedTiltProvider,
      showStripe = false,
      cornerRadius = CARD_CORNER_RADIUS,
      liveColorsProvider = liveColorsProvider,
      isVisibleProvider = { !isShowingBack && !isCoveredProvider() },
      pxScaleProvider = pxScaleProvider,
      printAmountProvider = { printAmount.value },
      driftAmountProvider = { 1f - dockProgressProvider() },
    )

  val unifiedBackModifier = Modifier
    .fillMaxSize()
    .cardUnifiedFaceSurface(
      state = shaderState,
      tiltProvider = combinedTiltProvider,
      showStripe = true,
      cornerRadius = CARD_CORNER_RADIUS,
      liveColorsProvider = liveColorsProvider,
      isVisibleProvider = { isShowingBack && !isCoveredProvider() },
      pxScaleProvider = pxScaleProvider,
      printAmountProvider = { printAmount.value },
      driftAmountProvider = { 1f - dockProgressProvider() },
    )

  Box(outerCardModifier) {
    // 1. True perspective-projected 3D machined edge wall connecting front and back perimeters.
    CardSlabEdgeLayer(
      cornerRadius = CARD_CORNER_RADIUS,
      thickness = CARD_SLAB_THICKNESS,
      surfaceSpec = surfaceSpec,
      poseProvider = poseProvider,
      tiltProvider = combinedTiltProvider,
      liveColorsProvider = { liveColorsProvider?.invoke() ?: shaderState.currentColors() },
    )

    // 2. Front and back faces locked seamlessly onto the active Z-offset plane.
    Box(activeFaceModifier) {
      Box(faceShellModifier(isBack = false)) {
        Box(unifiedFrontModifier) {
          CardFrontFace(
            card = shownCard,
            isMasked = isMasked,
          )
        }
      }

      if (isBackBuilt) {
        Box(faceShellModifier(isBack = true)) {
          Box(unifiedBackModifier) {
            key(card.id) {
              CardBackFace(
                card = shownCard,
                revealCvv = secrets.isCvvShown,
                revealPin = secrets.isPinShown,
                onToggleCvv = {
                  if (secrets.isCvvShown) cardHaptics.toggleOff() else cardHaptics.toggleOn()
                  secrets.isCvvShown = !secrets.isCvvShown
                },
                onTogglePin = {
                  if (secrets.isPinShown) cardHaptics.toggleOff() else cardHaptics.toggleOn()
                  secrets.isPinShown = !secrets.isPinShown
                },
              )
            }
          }
        }
      }
    }

    // 3. Lamp light on whichever bevelled edge turns toward it.
    CardRimLightLayer(
      cornerRadius = CARD_CORNER_RADIUS,
      thickness = CARD_SLAB_THICKNESS,
      isShowingBack = { isShowingBack },
      finish = surfaceSpec.finish,
      poseProvider = poseProvider,
    )
  }
}

/**
 * The front face at thumbnail size: laid out at the full card's width and scaled only when drawn. Type measured at a
 * smaller size rounds differently, which doubles the text while the hero crossfades into its gallery slot.
 */
@Composable
internal fun CardFrontFaceThumbnail(card: CardRecord, isMasked: Boolean, referenceWidth: Dp, face: (@Composable () -> Unit)? = null) {
  Box(
    Modifier.layout { measurable, constraints ->
      val refWidth = referenceWidth.roundToPx()
      val scale = constraints.maxWidth / refWidth.toFloat()
      val placeable = measurable.measure(Constraints.fixed(refWidth, (constraints.maxHeight / scale).roundToInt()))
      layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.placeWithLayer(0, 0) {
          scaleX = scale
          scaleY = scale
          transformOrigin = TransformOrigin(0f, 0f)
        }
      }
    },
  ) {
    if (face != null) face() else CardFrontFace(card = card, isMasked = isMasked)
  }
}

@Composable
internal fun CardFrontFace(card: CardRecord, isMasked: Boolean) {
  val markPrimary = Color.White
  val markContactless = Color.White.copy(alpha = 0.86f)
  val markSecondary = Color.White.copy(alpha = 0.80f)
  // Black RGB (tone = 0.0) with full alpha signals the AGSL shader to reuse the exact engraved text
  // material at calibrated local contrast (secondary to numerals, zero 2012 bevel, crisp contrast).
  val markNetwork = Color.Black
  val markDot = Color.White.copy(alpha = 0.58f)

  Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      CardBrandLockup(
        issuer = card.issuer,
        nickname = card.nickname,
        inkPrimary = markPrimary,
        inkSecondary = markSecondary,
        dotColor = markDot,
        modifier = Modifier.weight(1f, fill = false),
        // With nothing there, only an empty strip would show of it in the Wallet.
        unnamed = if (card.network != CardNetwork.OTHER) card.network.displayName else card.type?.let { "${it.displayName} card" } ?: "Unnamed",
      )

      Spacer(Modifier.width(12.dp))

      Icon(
        painter = rememberIcon(R.drawable.ic_contactless),
        contentDescription = null,
        tint = markContactless,
        modifier = Modifier.size(19.dp),
      )
    }

    Spacer(Modifier.weight(1.42f))

    FixedSlotCardNumber(
      rawNumber = card.number,
      network = card.network,
      isMasked = isMasked,
      inkPrimary = markPrimary,
    )

    Spacer(Modifier.weight(0.78f))

    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
      Row(Modifier.height(23.5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
          // A card still being added may not have one yet.
          text = if (card.expiryMonth == 0) "" else CardFormatter.formatExpiry(card.expiryMonth, card.expiryYear),
          style = TextStyle(
            fontFamily = CardFonts.cardFace,
            fontWeight = CardFonts.CARD_NUMERAL_WEIGHT,
            fontSize = 13.5.sp,
            letterSpacing = 0.01.em,
            fontFeatureSettings = CardFonts.TABULAR_FEATURES,
          ),
          color = markPrimary,
        )

        val typeLabel = card.type?.displayName

        if (!typeLabel.isNullOrBlank()) {
          Canvas(Modifier.padding(horizontal = 7.5.dp).size(2.6.dp)) {
            drawCircle(color = markDot)
          }

          Text(
            text = typeLabel,
            style = TextStyle(
              fontFamily = CardFonts.cardFace,
              fontWeight = CardFonts.CARD_TYPE_WEIGHT,
              fontSize = 12.sp,
              letterSpacing = 0.015.em,
            ),
            color = markSecondary,
          )
        }
      }

      NetworkMark(
        network = card.network,
        tint = markNetwork,
        slotHeight = 23.5.dp,
      )
    }
  }
}

@Composable
private fun FixedSlotCardNumber(rawNumber: String, network: CardNetwork, isMasked: Boolean, inkPrimary: Color) {
  val groups = remember(rawNumber, network) {
    CardFormatter.formatNumber(rawNumber, network).split(" ").filter { it.isNotEmpty() }
  }

  val totalDigits = remember(groups) { groups.sumOf { it.length } }
  val visibleTailCount = if (network == CardNetwork.AMEX && totalDigits == 15) 5 else 4
  val maskCutoff = (totalDigits - visibleTailCount).coerceAtLeast(0)
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current

  BoxWithConstraints(Modifier.fillMaxWidth()) {
    val maxWidthPx = constraints.maxWidth.toFloat()
    val groupGapDp = 11.dp
    val groupGapPx = with(density) { groupGapDp.toPx() }
    val totalGapPx = groupGapPx * (groups.size - 1).coerceAtLeast(0)

    val fontSize = remember(totalDigits, maxWidthPx) {
      val candidates = listOf(21f, 19.5f, 18f, 16.5f, 15f).map { it.sp }
      candidates.firstOrNull { size ->
        val sampleWidth = textMeasurer.measure(
          text = "8",
          style = TextStyle(
            fontFamily = CardFonts.cardFace,
            fontWeight = CardFonts.CARD_NUMERAL_WEIGHT,
            fontSize = size,
            fontFeatureSettings = CardFonts.TABULAR_FEATURES,
          ),
        ).size.width.toFloat()

        val slotPx = sampleWidth + with(density) { 0.2.dp.toPx() }
        (slotPx * totalDigits) + totalGapPx <= maxWidthPx
      } ?: 13.5.sp
    }

    val digitStyle = remember(fontSize) {
      TextStyle(
        fontFamily = CardFonts.cardFace,
        fontWeight = CardFonts.CARD_NUMERAL_WEIGHT,
        fontSize = fontSize,
        fontFeatureSettings = CardFonts.TABULAR_FEATURES,
      )
    }

    val slotWidthDp = remember(fontSize, density) {
      val px = textMeasurer.measure(text = "8", style = digitStyle).size.width
      with(density) { px.toDp() + 0.2.dp }
    }

    val dotRadiusDp = with(density) { (fontSize.toPx() * 0.118f).toDp() }
    val semanticsText = if (isMasked) CardFormatter.formatMaskedNumber(rawNumber, network) else CardFormatter.formatNumber(rawNumber, network)

    Row(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = semanticsText }, Arrangement.spacedBy(groupGapDp), Alignment.CenterVertically) {
      var globalIndex = 0

      groups.forEach { group ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          group.forEach { ch ->
            val charIndex = globalIndex++
            val canMask = charIndex < maskCutoff

            if (canMask) {
              FixedWidthSecretChar(
                char = ch,
                revealed = !isMasked,
                staggerIndex = charIndex,
                slotWidth = slotWidthDp,
                dotRadius = dotRadiusDp,
                style = digitStyle,
                color = inkPrimary,
              )
            } else {
              Box(Modifier.width(slotWidthDp), Alignment.Center) {
                Text(
                  text = ch.toString(),
                  style = digitStyle,
                  color = inkPrimary,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      }
    }
  }
}

/** Of a digit's slot and how far its dot sits above the middle, as shares of the font size. */
internal const val SECRET_SLOT_HEIGHT = 1.42f
internal const val SECRET_DOT_RISE = 0.045f

private val DIGIT_ROLL_EASING = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
private fun FixedWidthSecretChar(char: Char, revealed: Boolean, staggerIndex: Int, slotWidth: Dp, dotRadius: Dp, style: TextStyle, color: Color) {
  val revealProgress = remember { Animatable(if (revealed) 1f else 0f) }

  LaunchedEffect(revealed) {
    val target = if (revealed) 1f else 0f
    if (revealProgress.value == target) return@LaunchedEffect
    // Digits roll one after another. One caught halfway turns around at once instead of hanging there until its turn.
    val isResting = revealProgress.value == 0f || revealProgress.value == 1f
    val stagger = if (!isResting) 0 else if (revealed) (staggerIndex * 22).coerceAtMost(220) else (staggerIndex * 10).coerceAtMost(100)
    revealProgress.animateTo(target, tween(durationMillis = if (revealed) 420 else 300, delayMillis = stagger, easing = DIGIT_ROLL_EASING))
  }

  val slotHeight = with(LocalDensity.current) { (style.fontSize.toPx() * SECRET_SLOT_HEIGHT).toDp() }
  val edgeFadeBrush = remember {
    Brush.verticalGradient(
      0.0f to Color.Transparent,
      0.18f to Color.Black,
      0.82f to Color.Black,
      1.0f to Color.Transparent,
    )
  }

  fun isRolling(): Boolean = revealProgress.value.let { it > 0f && it < 1f }

  val slotModifier = Modifier
    .width(slotWidth)
    .height(slotHeight)
    .clipToBounds()
    .graphicsLayer {
      // Only a rolling digit reaches the faded edges. Twelve resting ones would each cost a layer on every frame.
      compositingStrategy = if (isRolling()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
      drawContent()
      if (isRolling()) drawRect(brush = edgeFadeBrush, blendMode = BlendMode.DstIn)
    }

  val dotVerticalOffsetPx = with(LocalDensity.current) { -style.fontSize.toPx() * SECRET_DOT_RISE }

  Box(slotModifier, Alignment.Center) {
    Canvas(Modifier.fillMaxSize().graphicsLayer {
      val p = revealProgress.value
      translationY = -size.height * p
      alpha = (1f - p * 1.25f).coerceIn(0f, 1f)
    }) {
      drawCircle(
        color = color,
        radius = dotRadius.toPx(),
        center = Offset(center.x, center.y + dotVerticalOffsetPx),
      )
    }

    Text(
      text = char.toString(),
      style = style,
      color = color,
      textAlign = TextAlign.Center,
      maxLines = 1,
      softWrap = false,
      modifier = Modifier.graphicsLayer {
        val p = revealProgress.value
        translationY = size.height * (1f - p)
        alpha = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
      },
    )
  }
}

/** The back while it is typed on, and where on it that is right now. [holderLine] is the line the name is written along. */
internal class BackTyping(val holderLine: CutLine, val isHolderBlankShown: Boolean, val isCvvActive: Boolean, val isPinActive: Boolean, val isHolderActive: Boolean)

@Composable
internal fun CardBackFace(card: CardRecord, revealCvv: Boolean, revealPin: Boolean, onToggleCvv: () -> Unit, onTogglePin: () -> Unit, typing: BackTyping? = null) {
  val markPrimary = Color.White
  val markHolder = Color.White.copy(alpha = 0.94f)
  val markIssuer = Color.White.copy(alpha = 0.80f)
  val markNickname = Color.White.copy(alpha = 0.66f)
  val markLabel = Color.White.copy(alpha = 0.64f)
  val markDot = Color.White.copy(alpha = 0.54f)

  BoxWithConstraints(Modifier.fillMaxSize()) {
    // Top 29.2% is occupied by the AGSL laminated magnetic stripe (0.098..0.292).
    val stripeEndDp = maxHeight * 0.292f

    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = stripeEndDp, bottom = 22.dp)) {
      Spacer(Modifier.weight(1f))

      val cvvValue = card.cvv
      val pinValue = card.pin

      if (!cvvValue.isNullOrBlank() || !pinValue.isNullOrBlank()) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(30.dp), Alignment.CenterVertically) {
          if (!cvvValue.isNullOrBlank()) {
            InlineSecretField(
              label = card.network.cvvLabel,
              value = cvvValue,
              revealed = revealCvv,
              inkPrimary = markPrimary,
              inkLabel = markLabel,
              onToggle = onToggleCvv,
              isTyped = typing != null,
              isActive = typing?.isCvvActive == true,
            )
          }

          if (!pinValue.isNullOrBlank()) {
            InlineSecretField(
              label = "PIN",
              value = pinValue,
              revealed = revealPin,
              inkPrimary = markPrimary,
              inkLabel = markLabel,
              onToggle = onTogglePin,
              isTyped = typing != null,
              isActive = typing?.isPinActive == true,
            )
          }
        }
      }

      Spacer(Modifier.weight(1f))

      CardBackFooter(
        cardholderName = card.cardholderName,
        issuer = card.issuer,
        nickname = card.nickname,
        inkHolder = markHolder,
        inkIssuer = markIssuer,
        inkNickname = markNickname,
        dotColor = markDot,
        typing = typing,
      )
    }
  }
}

@Composable
private fun CardBackFooter(cardholderName: String, issuer: String?, nickname: String?, inkHolder: Color, inkIssuer: Color, inkNickname: Color, dotColor: Color, typing: BackTyping?) {
  val cleanHolder = cardholderName.trim()
  val cleanIssuer = issuer?.trim().orEmpty()
  val cleanNickname = nickname?.trim().orEmpty()

  Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    val holderStyle = TextStyle(
      fontFamily = CardFonts.cardFace,
      fontWeight = CardFonts.CARD_LABEL_WEIGHT,
      fontSize = 12.5.sp,
      letterSpacing = 0.005.em,
    )
    if (typing != null) {
      CutName(cardholderName, typing.holderLine, blank = if (typing.isHolderBlankShown) "Name on card" else "", holderStyle, typing.isHolderActive, caretHeight = 14.dp, modifier = Modifier.weight(1f, fill = false))
    } else if (cleanHolder.isNotEmpty()) {
      Text(
        text = cleanHolder,
        style = holderStyle,
        color = inkHolder,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
    } else {
      Spacer(Modifier.width(1.dp))
    }

    if (cleanIssuer.isNotEmpty() || cleanNickname.isNotEmpty()) {
      Spacer(Modifier.width(14.dp))

      val brandGroupModifier = if (cleanHolder.isNotEmpty()) Modifier.widthIn(max = 152.dp) else Modifier

      Row(brandGroupModifier, verticalAlignment = Alignment.CenterVertically) {
        if (cleanIssuer.isNotEmpty()) {
          val issuerModifier = if (cleanNickname.isNotEmpty()) Modifier.widthIn(max = 76.dp) else Modifier

          Text(
            text = cleanIssuer,
            style = TextStyle(
              fontFamily = CardFonts.cardFace,
              fontWeight = CardFonts.CARD_ISSUER_WEIGHT,
              fontSize = 11.5.sp,
              letterSpacing = 0.01.em,
            ),
            color = inkIssuer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = issuerModifier,
          )
        }

        if (cleanIssuer.isNotEmpty() && cleanNickname.isNotEmpty()) {
          Canvas(Modifier.padding(horizontal = 5.5.dp).size(2.2.dp)) {
            drawCircle(color = dotColor)
          }
        }

        if (cleanNickname.isNotEmpty()) {
          Text(
            text = cleanNickname,
            style = TextStyle(
              fontFamily = CardFonts.cardFace,
              fontWeight = FontWeight.Normal,
              fontSize = 11.5.sp,
              letterSpacing = 0.005.em,
            ),
            color = inkNickname,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
        }
      }
    }
  }
}

@Composable
private fun InlineSecretField(label: String, value: String, revealed: Boolean, inkPrimary: Color, inkLabel: Color, onToggle: () -> Unit, isTyped: Boolean = false, isActive: Boolean = false) {
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val fontSize: TextUnit = 16.5.sp

  val secretStyle = remember(fontSize) {
    TextStyle(
      fontFamily = CardFonts.cardFace,
      fontWeight = CardFonts.CARD_NUMERAL_WEIGHT,
      fontSize = fontSize,
      fontFeatureSettings = CardFonts.TABULAR_FEATURES,
    )
  }

  val slotWidthDp = remember(fontSize, density) {
    val px = textMeasurer.measure(text = "8", style = secretStyle).size.width
    with(density) { px.toDp() + 0.35.dp }
  }

  val dotRadiusDp = with(density) { (fontSize.toPx() * 0.122f).toDp() }
  val fieldSemantics = if (revealed) "$label $value" else "$label hidden"
  val actionLabel = if (revealed) "Hide $label" else "Reveal $label"
  // Typed on, the whole card takes the touches, and says where they go.
  val fieldModifier = if (isTyped) Modifier.padding(vertical = 5.dp).clearAndSetSemantics { contentDescription = fieldSemantics } else Modifier
    .tactilePress(pressedScale = 0.96f, hapticEnabled = false, onClick = onToggle)
    .padding(vertical = 5.dp)
    .clearAndSetSemantics {
      contentDescription = fieldSemantics
      onClick(label = actionLabel) {
        onToggle()
        true
      }
    }

  Row(fieldModifier, verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = label,
      style = TextStyle(
        fontFamily = CardFonts.cardFace,
        fontWeight = CardFonts.CARD_LABEL_WEIGHT,
        fontSize = 11.sp,
        letterSpacing = 0.08.em,
      ),
      color = inkLabel,
    )

    Spacer(Modifier.width(9.dp))

    if (isTyped) {
      CutDigits(
        // The dots are still to be typed.
        text = if (revealed) value.trimEnd('•') else "",
        starts = value.indices.map { slotWidthDp * it },
        slotWidth = slotWidthDp,
        style = secretStyle,
        isActive = isActive,
        caretHeight = 18.dp,
        blankAlpha = 1f,
        dotShare = 0.122f,
      )
      return@Row
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      value.forEachIndexed { index, ch ->
        FixedWidthSecretChar(
          char = ch,
          revealed = revealed,
          staggerIndex = index,
          slotWidth = slotWidthDp,
          dotRadius = dotRadiusDp,
          style = secretStyle,
          color = inkPrimary,
        )
      }
    }
  }
}

@Composable
internal fun CardBrandLockup(issuer: String?, nickname: String?, inkPrimary: Color, inkSecondary: Color, dotColor: Color, modifier: Modifier = Modifier, unnamed: String = "") {
  val cleanIssuer = issuer?.trim().orEmpty()
  val cleanNickname = nickname?.trim().orEmpty()

  Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    if (cleanIssuer.isNotEmpty()) {
      val issuerModifier = if (cleanNickname.isNotEmpty()) Modifier.widthIn(max = 132.dp) else Modifier

      Text(
        text = cleanIssuer,
        style = TextStyle(
          fontFamily = CardFonts.cardFace,
          fontWeight = CardFonts.CARD_ISSUER_WEIGHT,
          fontSize = 15.sp,
          letterSpacing = 0.sp,
        ),
        color = inkPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = issuerModifier,
      )
    }

    if (cleanIssuer.isNotEmpty() && cleanNickname.isNotEmpty()) {
      Canvas(Modifier.padding(horizontal = 7.5.dp).size(2.6.dp)) {
        drawCircle(color = dotColor)
      }
    }

    if (cleanNickname.isNotEmpty()) {
      Text(
        text = cleanNickname,
        style = TextStyle(
          fontFamily = CardFonts.cardFace,
          fontWeight = FontWeight.Normal,
          fontSize = 14.sp,
          letterSpacing = 0.sp,
        ),
        color = if (cleanIssuer.isEmpty()) inkPrimary else inkSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
    }

    if (cleanIssuer.isEmpty() && cleanNickname.isEmpty()) {
      Text(
        text = unnamed,
        style = TextStyle(
          fontFamily = CardFonts.cardFace,
          fontWeight = FontWeight.Normal,
          fontSize = 15.sp,
          letterSpacing = 0.sp,
        ),
        color = inkSecondary,
      )
    }
  }
}

private data class NetworkMarkSpec(val iconRes: Int, val opticalHeight: Dp, val offsetY: Dp = 0.dp)

/** Nothing for a network that is not known, as on a plain card. */
@Composable
internal fun NetworkMark(network: CardNetwork, tint: Color, slotHeight: Dp) {
  // Optical heights calibrated against Mastercard (21.dp) and Visa (14.5.dp), with per-mark vertical
  // offsets so wordmark baselines align optically with the bottom-left expiry numeral line.
  val markSpec: NetworkMarkSpec? = when (network) {
    CardNetwork.VISA -> NetworkMarkSpec(R.drawable.ic_network_visa, 14.5.dp, offsetY = (-0.5).dp)
    CardNetwork.MASTERCARD -> NetworkMarkSpec(R.drawable.ic_network_mastercard, 21.dp, offsetY = 0.dp)
    CardNetwork.RUPAY -> NetworkMarkSpec(R.drawable.ic_network_rupay, 16.5.dp, offsetY = 1.dp)
    CardNetwork.AMEX -> NetworkMarkSpec(R.drawable.ic_network_amex, 12.dp, offsetY = (-0.5).dp)
    CardNetwork.DINERS -> NetworkMarkSpec(R.drawable.ic_network_diners, 23.5.dp, offsetY = 0.dp)
    CardNetwork.DISCOVER -> NetworkMarkSpec(R.drawable.ic_network_discover, 12.dp, offsetY = (-0.5).dp)
    CardNetwork.JCB -> NetworkMarkSpec(R.drawable.ic_network_jcb, 11.5.dp, offsetY = (-0.5).dp)
    CardNetwork.UNIONPAY -> NetworkMarkSpec(R.drawable.ic_network_unionpay, 19.5.dp, offsetY = 1.5.dp)
    CardNetwork.OTHER -> null
  }

  Box(Modifier.height(slotHeight), Alignment.CenterEnd) {
    if (markSpec != null) {
      val painter = rememberIcon(markSpec.iconRes)
      val ratio = (painter.intrinsicSize.width / painter.intrinsicSize.height).takeIf { it.isFinite() && it > 0f } ?: 1f

      Icon(
        painter = painter,
        contentDescription = network.displayName,
        tint = tint,
        modifier = Modifier
          .offset(y = markSpec.offsetY)
          .height(markSpec.opticalHeight)
          .aspectRatio(ratio, matchHeightConstraintsFirst = true),
      )
    }
  }
}
