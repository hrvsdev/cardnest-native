package app.cardnest.ui.components.card

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.cardnest.R
import app.cardnest.domain.card.CardFormatter
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.tactilePress
import app.cardnest.ui.theme.CardFonts
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CARD_ASPECT_RATIO = 1.586f
private const val SECRET_AUTO_HIDE_MS = 15_000L
private val CARD_CORNER_RADIUS = 22.dp

@Composable
fun PaymentCard(card: CardRecord, isMasked: Boolean, isFlipped: Boolean, modifier: Modifier = Modifier, surfaceSpec: CardSurfaceSpec = remember(card.appearance) { CardPresets.resolve(card.appearance) }, tiltProvider: () -> Offset = { Offset.Zero }, liveColorsProvider: (() -> List<Color>?)? = null, snapToken: Int = 0, animateSurface: Boolean = true, onFlipToggle: (() -> Unit)? = null) {
  val density = LocalDensity.current.density
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val currentOnFlipToggle by rememberUpdatedState(onFlipToggle)
  val currentIsFlipped by rememberUpdatedState(isFlipped)

  val flipAngle = remember { Animatable(if (isFlipped) 180f else 0f) }
  val dragTiltX = remember { Animatable(0f) }
  val dragTiltY = remember { Animatable(0f) }
  var isDragging by remember { mutableStateOf(false) }

  LaunchedEffect(isFlipped) {
    if (isDragging) return@LaunchedEffect

    val currentHalfTurns = (flipAngle.value / 180f).roundToInt()
    val currentlyBack = ((currentHalfTurns % 2) + 2) % 2 == 1

    if (currentlyBack != isFlipped) {
      val direction = if (flipAngle.value >= currentHalfTurns * 180f) 1 else -1
      val targetHalfTurns = currentHalfTurns + direction
      flipAngle.animateTo(targetHalfTurns * 180f, CardNestMotion.cardFlipSpring())
    } else {
      flipAngle.animateTo(currentHalfTurns * 180f, CardNestMotion.cardFlipSpring())
    }
  }

  val isShowingBack by remember {
    derivedStateOf {
      val normalized = ((flipAngle.value % 360f) + 360f) % 360f
      normalized in 90f..270f
    }
  }

  var revealCvv by remember(card.id) { mutableStateOf(false) }
  var revealPin by remember(card.id) { mutableStateOf(false) }
  var cvvRevealStartMs by remember(card.id) { mutableLongStateOf(0L) }
  var pinRevealStartMs by remember(card.id) { mutableLongStateOf(0L) }

  LaunchedEffect(isFlipped) {
    if (!isFlipped) {
      revealCvv = false
      revealPin = false
    }
  }

  LaunchedEffect(revealCvv) {
    if (revealCvv) {
      cvvRevealStartMs = SystemClock.elapsedRealtime()
      delay(SECRET_AUTO_HIDE_MS)
      revealCvv = false
    }
  }

  LaunchedEffect(revealPin) {
    if (revealPin) {
      pinRevealStartMs = SystemClock.elapsedRealtime()
      delay(SECRET_AUTO_HIDE_MS)
      revealPin = false
    }
  }

  val cardShape = RoundedCornerShape(CARD_CORNER_RADIUS)

  val inkPrimary by animateColorAsState(
    targetValue = if (surfaceSpec.useDarkInk) Color(0xFF0F172A) else Color(0xFFF8FAFC),
    animationSpec = CardNestMotion.visualEffectSpring(),
    label = "cardInkPrimary",
  )

  val inkSecondary = inkPrimary.copy(alpha = 0.74f)
  val inkMuted = inkPrimary.copy(alpha = 0.50f)
  val hairlineColor = inkPrimary.copy(alpha = 0.22f)

  val etchedShadow = remember(surfaceSpec.useDarkInk) {
    if (surfaceSpec.useDarkInk) {
      Shadow(color = Color.White.copy(alpha = 0.30f), offset = Offset(0f, 1.0f), blurRadius = 1.5f)
    } else {
      Shadow(color = Color.Black.copy(alpha = 0.28f), offset = Offset(0f, 1.2f), blurRadius = 3f)
    }
  }

  val rimHighlight = Brush.linearGradient(
    colors = listOf(
      Color.White.copy(alpha = if (surfaceSpec.useDarkInk) 0.58f else 0.34f),
      Color.White.copy(alpha = 0.08f),
      Color.Black.copy(alpha = if (surfaceSpec.useDarkInk) 0.14f else 0.28f),
    ),
  )

  val combinedTiltProvider: () -> Offset = {
    val sensor = tiltProvider()
    val flipRad = (flipAngle.value / 180f) * PI.toFloat()
    Offset(
      x = (sensor.x + dragTiltX.value + sin(flipRad) * 0.42f).coerceIn(-1.2f, 1.2f),
      y = (sensor.y + dragTiltY.value).coerceIn(-1.2f, 1.2f),
    )
  }

  val flipClickModifier = if (onFlipToggle != null) {
    Modifier.tactilePress(pressedScale = 0.978f, onClick = { currentOnFlipToggle?.invoke() })
  } else {
    Modifier
  }

  val gestureModifier = if (onFlipToggle != null) {
    Modifier.pointerInput(Unit) {
      var dragStartAngle = 0f
      var dragAccumX = 0f
      var dragAccumY = 0f
      var crossedMidpoint = false

      detectDragGestures(
        onDragStart = {
          isDragging = true
          dragStartAngle = flipAngle.value
          dragAccumX = 0f
          dragAccumY = 0f
          crossedMidpoint = false
        },
        onDragEnd = {
          val threshold = size.width * 0.24f
          val shouldFlip = abs(dragAccumX) > threshold
          val startHalfTurns = (dragStartAngle / 180f).roundToInt()
          val dragSign = if (dragAccumX >= 0f) 1 else -1
          val targetAngle = if (shouldFlip) (startHalfTurns + dragSign) * 180f else startHalfTurns * 180f

          if (shouldFlip) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val willBeBack = (((startHalfTurns + dragSign) % 2) + 2) % 2 == 1
            if (willBeBack != currentIsFlipped) {
              currentOnFlipToggle?.invoke()
            }
          }

          isDragging = false
          scope.launch { dragTiltX.animateTo(0f, CardNestMotion.spatialBouncySpring()) }
          scope.launch { dragTiltY.animateTo(0f, CardNestMotion.spatialBouncySpring()) }
          scope.launch { flipAngle.animateTo(targetAngle, CardNestMotion.cardFlipSpring()) }
        },
        onDragCancel = {
          val startHalfTurns = (dragStartAngle / 180f).roundToInt()
          isDragging = false
          scope.launch { dragTiltX.animateTo(0f, CardNestMotion.spatialBouncySpring()) }
          scope.launch { dragTiltY.animateTo(0f, CardNestMotion.spatialBouncySpring()) }
          scope.launch { flipAngle.animateTo(startHalfTurns * 180f, CardNestMotion.cardFlipSpring()) }
        },
        onDrag = { change, dragAmount ->
          change.consume()
          dragAccumX += dragAmount.x
          dragAccumY += dragAmount.y

          val normX = (dragAccumX / (size.width * 0.45f)).coerceIn(-1f, 1f)
          val normY = (dragAccumY / (size.height * 0.55f)).coerceIn(-1f, 1f)
          val spinDelta = ((dragAccumX / size.width.toFloat()) * 145f).coerceIn(-135f, 135f)

          if (!crossedMidpoint && abs(dragAccumX) > size.width * 0.24f) {
            crossedMidpoint = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }

          scope.launch {
            dragTiltX.snapTo(normX)
            dragTiltY.snapTo(normY)
            flipAngle.snapTo(dragStartAngle + spinDelta)
          }
        },
      )
    }
  } else {
    Modifier
  }

  val shadowAmbient = Color.Black.copy(alpha = if (surfaceSpec.useDarkInk) 0.20f else 0.48f)
  val shadowSpot = Color.Black.copy(alpha = if (surfaceSpec.useDarkInk) 0.28f else 0.60f)

  val cardModifier = modifier
    .fillMaxWidth()
    .aspectRatio(CARD_ASPECT_RATIO)
    .then(gestureModifier)
    .then(flipClickModifier)
    .graphicsLayer {
      val tilt = tiltProvider()
      val flip = flipAngle.value
      val swingRad = (flip / 180f) * PI.toFloat()
      val midFlipDip = 1f - 0.05f * abs(sin(swingRad))
      val restWeight = (1f - abs(sin(swingRad))).coerceIn(0f, 1f)

      rotationY = flip + (tilt.x * 2.6f * restWeight)
      rotationX = -(tilt.y * 2.4f) - (dragTiltY.value * 7.5f)
      scaleX = midFlipDip
      scaleY = midFlipDip
      cameraDistance = 15f * density
    }
    .shadow(22.dp, cardShape, ambientColor = shadowAmbient, spotColor = shadowSpot)
    .clip(cardShape)

  val shaderState = rememberCardShaderState(
    spec = surfaceSpec,
    animateTime = animateSurface,
    morphTransitions = true,
    snapToken = snapToken,
  )

  val faceShellModifier = Modifier
    .fillMaxSize()
    .graphicsLayer { rotationY = if (isShowingBack) 180f else 0f }

  val unifiedFrontModifier = Modifier
    .fillMaxSize()
    .cardUnifiedFrontSurface(
      state = shaderState,
      tiltProvider = combinedTiltProvider,
      cornerRadius = CARD_CORNER_RADIUS,
      liveColorsProvider = liveColorsProvider,
    )

  val backSurfaceModifier = Modifier
    .fillMaxSize()
    .cardShaderSurface(
      state = shaderState,
      tiltProvider = combinedTiltProvider,
      cornerRadius = CARD_CORNER_RADIUS,
      liveColorsProvider = liveColorsProvider,
    )

  Box(cardModifier) {
    Box(faceShellModifier) {
      if (!isShowingBack) {
        Box(unifiedFrontModifier) {
          CardFrontFace(
            card = card,
            isMasked = isMasked,
          )
        }
      } else {
        Box(backSurfaceModifier) {
          CardBackFace(
            card = card,
            useDarkInk = surfaceSpec.useDarkInk,
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary,
            inkMuted = inkMuted,
            hairlineColor = hairlineColor,
            etchedShadow = etchedShadow,
            tiltProvider = combinedTiltProvider,
            revealCvv = revealCvv,
            revealPin = revealPin,
            cvvRevealStartMs = cvvRevealStartMs,
            pinRevealStartMs = pinRevealStartMs,
            onToggleCvv = { revealCvv = !revealCvv },
            onTogglePin = { revealPin = !revealPin },
          )
        }
      }

      Box(Modifier.fillMaxSize().border(1.dp, rimHighlight, cardShape))
    }
  }
}

@Composable
private fun CardFrontFace(card: CardRecord, isMasked: Boolean) {
  val markPrimary = Color.White
  val markContactless = Color.White.copy(alpha = 0.88f)
  val markSecondary = Color.White.copy(alpha = 0.80f)
  val markHairline = Color.White.copy(alpha = 0.42f)
  val markDot = Color.White.copy(alpha = 0.58f)
  val noShadow = Shadow.None

  Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      CardBrandLockup(
        issuer = card.issuer,
        nickname = card.nickname,
        inkPrimary = markPrimary,
        inkSecondary = markSecondary,
        hairlineColor = markHairline,
        etchedShadow = noShadow,
        modifier = Modifier.weight(1f, fill = false),
      )

      Spacer(Modifier.width(12.dp))

      Icon(
        painter = painterResource(R.drawable.ic_contactless),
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
      etchedShadow = noShadow,
    )

    Spacer(Modifier.weight(0.78f))

    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = CardFormatter.formatExpiry(card.expiryMonth, card.expiryYear),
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
        tint = markPrimary,
        maxHeight = 20.5.dp,
      )
    }
  }
}

@Composable
private fun FixedSlotCardNumber(rawNumber: String, network: CardNetwork, isMasked: Boolean, inkPrimary: Color, etchedShadow: Shadow) {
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
      val candidates = listOf(21.sp, 19.5.sp, 18.sp, 16.5.sp, 15.sp)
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

    val digitStyle = remember(fontSize, etchedShadow) {
      TextStyle(
        fontFamily = CardFonts.cardFace,
        fontWeight = CardFonts.CARD_NUMERAL_WEIGHT,
        fontSize = fontSize,
        fontFeatureSettings = CardFonts.TABULAR_FEATURES,
        shadow = etchedShadow,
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

private val DIGIT_ROLL_EASING = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
private fun FixedWidthSecretChar(char: Char, revealed: Boolean, staggerIndex: Int, slotWidth: Dp, dotRadius: Dp, style: TextStyle, color: Color) {
  val delayMs = (staggerIndex * 22).coerceAtMost(220)
  val revealProgressState = animateFloatAsState(
    targetValue = if (revealed) 1f else 0f,
    animationSpec = tween(durationMillis = 420, delayMillis = delayMs, easing = DIGIT_ROLL_EASING),
    label = "secretCharRoll",
  )

  val slotHeight = with(LocalDensity.current) { (style.fontSize.toPx() * 1.42f).toDp() }
  val edgeFadeBrush = remember {
    Brush.verticalGradient(
      0.0f to Color.Transparent,
      0.18f to Color.Black,
      0.82f to Color.Black,
      1.0f to Color.Transparent,
    )
  }

  val slotModifier = Modifier
    .width(slotWidth)
    .height(slotHeight)
    .clipToBounds()
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
      drawContent()
      drawRect(brush = edgeFadeBrush, blendMode = BlendMode.DstIn)
    }

  val dotVerticalOffsetPx = with(LocalDensity.current) { -style.fontSize.toPx() * 0.045f }

  Box(slotModifier, Alignment.Center) {
    Canvas(Modifier.fillMaxSize().graphicsLayer {
      val p = revealProgressState.value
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
        val p = revealProgressState.value
        translationY = size.height * (1f - p)
        alpha = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
      },
    )
  }
}

@Composable
private fun CardBackFace(card: CardRecord, useDarkInk: Boolean, inkPrimary: Color, inkSecondary: Color, inkMuted: Color, hairlineColor: Color, etchedShadow: Shadow, tiltProvider: () -> Offset, revealCvv: Boolean, revealPin: Boolean, cvvRevealStartMs: Long, pinRevealStartMs: Long, onToggleCvv: () -> Unit, onTogglePin: () -> Unit) {
  val stripeBase = if (useDarkInk) Color(0xFF0F172A).copy(alpha = 0.14f) else Color(0xFF06080C).copy(alpha = 0.36f)
  val stripeTrackColor = if (useDarkInk) Color(0xFF0F172A).copy(alpha = 0.04f) else Color.White.copy(alpha = 0.035f)

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val stripeTopOffset = maxHeight * 0.095f
    val stripeHeight = maxHeight * 0.195f

    Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
      Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(stripeTopOffset))

        val stripeModifier = Modifier
          .fillMaxWidth()
          .height(stripeHeight)
          .background(stripeBase)
          .drawBehind {
            val step = 2.5.dp.toPx()
            var y = step
            while (y < size.height) {
              drawLine(stripeTrackColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
              y += step
            }

            val tilt = tiltProvider()
            val glintX = size.width * (0.42f + tilt.x * 0.32f)
            val sheen = Brush.horizontalGradient(
              colors = listOf(Color.Transparent, Color.White.copy(alpha = if (useDarkInk) 0.22f else 0.10f), Color.Transparent),
              startX = glintX - size.width * 0.26f,
              endX = glintX + size.width * 0.26f,
            )

            drawRect(sheen)
          }

        Box(stripeModifier) {
          Box(Modifier.fillMaxWidth().height(0.75.dp).align(Alignment.TopCenter).background(hairlineColor))
          Box(Modifier.fillMaxWidth().height(0.75.dp).align(Alignment.BottomCenter).background(hairlineColor))
        }
      }

      Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 22.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
        Column(Modifier.weight(1f, fill = false), Arrangement.spacedBy(16.dp)) {
          val cvvValue = card.cvv
          val pinValue = card.pin

          if (!cvvValue.isNullOrBlank() || !pinValue.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (!cvvValue.isNullOrBlank()) {
                BareSecretField(
                  label = card.network.cvvLabel,
                  value = cvvValue,
                  revealed = revealCvv,
                  revealStartMs = cvvRevealStartMs,
                  inkPrimary = inkPrimary,
                  inkMuted = inkMuted,
                  etchedShadow = etchedShadow,
                  onToggle = onToggleCvv,
                )
              }

              if (!cvvValue.isNullOrBlank() && !pinValue.isNullOrBlank()) {
                Box(Modifier.padding(horizontal = 20.dp).width(1.dp).height(28.dp).background(hairlineColor))
              }

              if (!pinValue.isNullOrBlank()) {
                BareSecretField(
                  label = "PIN",
                  value = pinValue,
                  revealed = revealPin,
                  revealStartMs = pinRevealStartMs,
                  inkPrimary = inkPrimary,
                  inkMuted = inkMuted,
                  etchedShadow = etchedShadow,
                  onToggle = onTogglePin,
                )
              }
            }
          }

          val identityText = listOfNotNull(
            card.cardholderName.takeIf { it.isNotBlank() },
            listOfNotNull(card.issuer?.takeIf { it.isNotBlank() }, card.nickname?.takeIf { it.isNotBlank() }).joinToString(" ").takeIf { it.isNotBlank() },
          ).joinToString("  ·  ")

          Text(
            text = identityText.uppercase(),
            style = TextStyle(
              fontFamily = CardFonts.cardFace,
              fontWeight = FontWeight.Normal,
              fontSize = 9.sp,
              letterSpacing = 0.08.em,
            ),
            color = inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(Modifier.width(12.dp))

        NetworkMark(
          network = card.network,
          tint = inkSecondary.copy(alpha = 0.56f),
          maxHeight = 16.dp,
        )
      }
    }
  }
}

@Composable
private fun BareSecretField(label: String, value: String, revealed: Boolean, revealStartMs: Long, inkPrimary: Color, inkMuted: Color, etchedShadow: Shadow, onToggle: () -> Unit) {
  val countdownProgress = remember { Animatable(1f) }
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current

  LaunchedEffect(revealed, revealStartMs) {
    if (revealed) {
      val elapsed = (SystemClock.elapsedRealtime() - revealStartMs).coerceIn(0L, SECRET_AUTO_HIDE_MS)
      val remaining = (SECRET_AUTO_HIDE_MS - elapsed).coerceAtLeast(0L)
      val initialFraction = (remaining.toFloat() / SECRET_AUTO_HIDE_MS.toFloat()).coerceIn(0f, 1f)
      countdownProgress.snapTo(initialFraction)

      if (remaining > 0L) {
        countdownProgress.animateTo(
          targetValue = 0f,
          animationSpec = tween(durationMillis = remaining.toInt(), easing = LinearEasing),
        )
      }
    } else {
      countdownProgress.snapTo(1f)
    }
  }

  val secretFontSize: TextUnit = 16.sp
  val secretStyle = remember(etchedShadow) {
    TextStyle(
      fontFamily = CardFonts.cardFace,
      fontWeight = CardFonts.CARD_NUMERAL_WEIGHT,
      fontSize = secretFontSize,
      fontFeatureSettings = CardFonts.TABULAR_FEATURES,
      shadow = etchedShadow,
    )
  }

  val slotWidthDp = remember(density) {
    val px = textMeasurer.measure(text = "8", style = secretStyle).size.width
    with(density) { px.toDp() + 0.4.dp }
  }

  val dotRadiusDp = with(density) { (secretFontSize.toPx() * 0.165f).toDp() }
  val barAlphaState = animateFloatAsState(
    targetValue = if (revealed) 1f else 0f,
    animationSpec = tween(durationMillis = 220),
    label = "secretCountdownAlpha",
  )

  val fieldSemantics = if (revealed) "$label $value" else "Hidden $label, double tap to reveal"

  Column(Modifier.tactilePress(pressedScale = 0.94f, onClick = onToggle).clearAndSetSemantics { contentDescription = fieldSemantics }) {
    Text(
      text = label,
      style = TextStyle(
        fontFamily = CardFonts.cardFace,
        fontWeight = CardFonts.CARD_LABEL_WEIGHT,
        fontSize = 8.5.sp,
        letterSpacing = 0.10.em,
      ),
      color = inkMuted,
    )

    Spacer(Modifier.height(4.dp))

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

    Spacer(Modifier.height(3.dp))

    Canvas(Modifier.width(slotWidthDp * value.length).height(1.5.dp)) {
      val a = barAlphaState.value
      if (a > 0.01f) {
        drawLine(
          color = inkPrimary.copy(alpha = 0.18f * a),
          start = Offset(0f, size.height * 0.5f),
          end = Offset(size.width, size.height * 0.5f),
          strokeWidth = size.height,
          cap = StrokeCap.Round,
        )

        drawLine(
          color = inkPrimary.copy(alpha = 0.78f * a),
          start = Offset(0f, size.height * 0.5f),
          end = Offset(size.width * countdownProgress.value, size.height * 0.5f),
          strokeWidth = size.height,
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

@Composable
private fun CardBrandLockup(issuer: String?, nickname: String?, inkPrimary: Color, inkSecondary: Color, hairlineColor: Color, etchedShadow: Shadow, modifier: Modifier = Modifier) {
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
          shadow = etchedShadow,
        ),
        color = inkPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = issuerModifier,
      )
    }

    if (cleanIssuer.isNotEmpty() && cleanNickname.isNotEmpty()) {
      Box(Modifier.padding(horizontal = 9.dp).width(0.75.dp).height(12.dp).background(hairlineColor))
    }

    if (cleanNickname.isNotEmpty()) {
      Text(
        text = cleanNickname,
        style = TextStyle(
          fontFamily = CardFonts.cardFace,
          fontWeight = FontWeight.Normal,
          fontSize = 14.sp,
          letterSpacing = 0.sp,
          shadow = etchedShadow,
        ),
        color = if (cleanIssuer.isEmpty()) inkPrimary else inkSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
    }

    if (cleanIssuer.isEmpty() && cleanNickname.isEmpty()) {
      Text(
        text = "CardNest",
        style = TextStyle(
          fontFamily = CardFonts.cardFace,
          fontWeight = CardFonts.CARD_ISSUER_WEIGHT,
          fontSize = 15.sp,
          shadow = etchedShadow,
        ),
        color = inkPrimary,
      )
    }
  }
}

@Composable
private fun NetworkMark(network: CardNetwork, tint: Color, maxHeight: Dp) {
  val iconRes = when (network) {
    CardNetwork.VISA -> R.drawable.ic_network_visa
    CardNetwork.MASTERCARD -> R.drawable.ic_network_mastercard
    CardNetwork.RUPAY -> R.drawable.ic_network_rupay
    CardNetwork.AMEX -> R.drawable.ic_network_amex
    CardNetwork.DINERS -> R.drawable.ic_network_diners
    CardNetwork.DISCOVER -> R.drawable.ic_network_discover
    CardNetwork.OTHER -> null
  }

  Box(Modifier.height(maxHeight), Alignment.CenterEnd) {
    if (iconRes != null) {
      val painter = painterResource(iconRes)
      val ratio = (painter.intrinsicSize.width / painter.intrinsicSize.height).takeIf { it.isFinite() && it > 0f } ?: 1f

      Icon(
        painter = painter,
        contentDescription = network.displayName,
        tint = tint,
        modifier = Modifier.heightIn(max = maxHeight).widthIn(max = maxHeight * 3f).aspectRatio(ratio, matchHeightConstraintsFirst = true),
      )
    } else {
      Text(
        text = "CARD",
        style = TextStyle(
          fontFamily = CardFonts.cardFace,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp,
          letterSpacing = 0.12.em,
        ),
        color = tint,
      )
    }
  }
}
