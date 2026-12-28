package app.cardnest.ui.screens.wallet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.cardnest.R
import app.cardnest.domain.card.CardQueries
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.ui.components.ControlInk
import app.cardnest.ui.components.card.CARD_ASPECT_RATIO
import app.cardnest.ui.components.card.CARD_CAMERA_DISTANCE_FACTOR
import app.cardnest.ui.components.card.CARD_CORNER_RADIUS
import app.cardnest.ui.components.card.CardAtmosphere
import app.cardnest.ui.components.card.CardBackFace
import app.cardnest.ui.components.card.CutLine
import app.cardnest.ui.components.card.CardFrontFace
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.LocalLaunchReveal
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.drawRoom
import app.cardnest.ui.screens.showcase.heroBackdrop
import app.cardnest.ui.screens.showcase.rememberAnimatedAtmosphere
import app.cardnest.ui.screens.showcase.roomControlColors
import app.cardnest.ui.screens.showcase.roomInk
import app.cardnest.ui.theme.CardFonts
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

private val POCKET_HEIGHT = 152.dp
private val CARD_IN_SIGHT = 148.dp

// Room above the resting card for it to be taken hold of again when it is partway out.
private val REACH_ABOVE = 16.dp

private const val HEADLINE_BIAS = -0.42f

internal const val FLIGHT_MS = 1150

/** The card is this large while small print is typed on it. */
private const val NEAR_SCALE = 1.5f
private val CARET_MARGIN = 36.dp
private const val TURN_MS = 1000

/** Degrees the card turns under a finger that crosses all of it. */
private const val TURN_REACH = 200f
private const val TURN_TOP_SPEED = 380f
private const val TURN_STIFFNESS = 34f
private val TURNING = CubicBezierEasing(0.42f, 0f, 0.3f, 1f)
private val BLANK = CardRecord(id = "", number = "", expiryMonth = 1, expiryYear = 2000, cardholderName = "", network = CardNetwork.OTHER, createdAt = 0L, modifiedAt = 0L)
private val DARK_SHADE = Color(0xFF05070B).copy(alpha = 0.5f)

/**
 * Where a card is added. The first one stands blank in a pocket, to be pulled or tapped out. It rises to the top and is
 * written on there, and once saved it spins around and lands in the Wallet. With [cards] there already, nothing is pulled: the
 * search pill flies up over the Wallet, in its [startRoom], and turns into the blank card on the way. It turns back if [onClosed]. The Wallet gets the
 * card when it is [onSaved], and shows it once it has [onLanded]. The pill that comes with it asks for the next with [onAddNext].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun AddCardScreen(look: String, cards: List<CardRecord>, onChangeCount: () -> Unit, onOpenStudio: () -> Unit, onSearch: () -> Unit, onAddNext: () -> Unit, onClosed: () -> Unit, onSaved: (CardRecord) -> Unit, onLanded: () -> Unit, arrival: CardArrival, startRoom: CardAtmosphere?, isLeaving: Boolean, modifier: Modifier = Modifier) {
  // Until the card has landed it is not among them, and the Wallet behind may already have it by then.
  val hasPocket = remember { cards.isEmpty() }
  val count = remember { cards.size }
  val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
  var form by remember { mutableStateOf(CardFormState(CardQueries.mostCommonCardholderName(cards).orEmpty())) }
  var saved by remember { mutableStateOf<CardRecord?>(null) }
  var isAskingToDiscard by remember { mutableStateOf(false) }
  val spec = remember(look) { CardPresets.resolve(CardAppearance.Preset(look)) }
  val room by rememberUpdatedState(remember(spec, isLight) { CardPresets.steadyAtmosphere(spec, isLight) })
  // In a light room a shadow is only a deeper tone of the room. Black would look like dirt.
  val shade = if (isLight) lerp(room.stageBottom, room.onStage, 0.6f).copy(alpha = 0.3f) else DARK_SHADE
  // Begins in the colors of the Wallet it lies over, as the pill has to look the same.
  var isInStartRoom by remember { mutableStateOf(!hasPocket) }
  val atmosphere = rememberAnimatedAtmosphere(target = { startRoom.takeIf { isInStartRoom } ?: room }, isFast = { false })
  // What the room turns to under the pull, taken from the card itself: its deepest tone in a light room, its sheen in a dark one.
  val duskColor = remember(spec, isLight) {
    val tones = listOf(spec.color0, spec.color1, spec.color2).sortedBy { it.luminance() }
    if (isLight) lerp(tones[0], Color.Black, 0.14f) else lerp(tones[1], tones[2], 0.2f).richer(1.6f)
  }
  val pillTone = remember(spec) { listOf(spec.color0, spec.color1, spec.color2).sortedBy { it.luminance() }[1] }
  val sheen = remember(spec) { lerp(listOf(spec.color0, spec.color1, spec.color2).maxBy { it.luminance() }, Color.White, 0.3f) }
  val haptics = rememberCardNestHaptics()
  val launchReveal = LocalLaunchReveal.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val pillBottom = restingBottom(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
  RoomSystemBars(atmosphere)

  val backdrop = rememberGraphicsLayer()
  val focus = LocalFocusManager.current

  BoxWithConstraints(
    // With cards there, it is their Wallet that is seen behind.
    modifier.fillMaxSize().drawBehind {
      if (!hasPocket) return@drawBehind
      backdrop.record { drawRoom(atmosphere, bloomCenter = 0.34f) }
      drawLayer(backdrop)
    }.pointerInput(Unit) {},
  ) {
    val cardWidth = maxWidth - SIDE_MARGIN * 2
    val cardHeight = cardWidth / CARD_ASPECT_RATIO
    // On a narrow window the card is lower, and enough of it has to stay in the pocket.
    val cardInSight = minOf(CARD_IN_SIGHT, cardHeight - 40.dp)
    val screenWidth = maxWidth
    val pocketTop = maxHeight - POCKET_HEIGHT
    val currentOnSaved by rememberUpdatedState(onSaved)
    val currentOnLanded by rememberUpdatedState(onLanded)
    val currentOnClosed by rememberUpdatedState(onClosed)
    val formTop = statusBar + HEADER_HEIGHT + 4.dp
    val ways = remember(maxWidth, maxHeight, statusBar, pillBottom, density) {
      with(density) {
        val home = (pocketTop - cardInSight).toPx()
        CardWays(
          toForm = home - formTop.toPx(),
          toWallet = home - walletGeometry(count + 1, maxHeight, cardHeight, statusBar, pillBottom).openPlace,
          // Middle on middle.
          toPill = home - (maxHeight - pillBottom - PILL_HEIGHT / 2 - cardHeight / 2).toPx(),
          depth = (cardHeight - cardInSight).value,
          dp = density.density,
        )
      }
    }
    // One for as long as the screen is there. A card on its way when the window changes size still has to arrive.
    val pull = remember {
      AddCardMotion(
        hasPocket = hasPocket,
        ways = ways,
        haptics = haptics,
        scope = scope,
        onSaved = { saved?.let(currentOnSaved) },
        onLanded = { currentOnLanded() },
        onOwnRoom = { isInStartRoom = !it },
        arrival = arrival,
        onClosed = { currentOnClosed() },
      )
    }
    SideEffect { pull.fit(ways) }
    DisposableEffect(pull) { onDispose { pull.stop() } }
    LaunchedEffect(pull, pull.canType) { if (pull.canType) form.numberFocus.requestFocus() }
    // Small print is held nearer to be typed.
    val isNear = pull.isFormOpen && form.active?.isSmall == true
    LaunchedEffect(pull, isNear) { pull.near.animateTo(if (isNear) 1f else 0f, spring(dampingRatio = 1f, stiffness = if (pull.isFormOpen) 190f else 700f, visibilityThreshold = 0.0005f)) }
    // A long name takes the caret out of sight, so the card moves along under it.
    val bankLine = remember { CutLine("") }
    val bankHeld = animateFloatAsState(if (form.active == CardField.BANK) 1f else 0f, spring(dampingRatio = 1f, stiffness = 190f), label = "bankHeld")
    // With the keyboard put away nothing is typed, and the whole card is in sight.
    val keyboardTarget = WindowInsets.imeAnimationTarget
    LaunchedEffect(pull, keyboardTarget) {
      var wasThere = false
      snapshotFlow { keyboardTarget.getBottom(density) > 0 }.collect { isThere ->
        if (wasThere && !isThere) focus.clearFocus()
        wasThere = isThere
      }
    }
    // The card is a picture, which would be blurred when nearer. While it is typed on it is drawn larger, and shown smaller.
    var sharpness by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(pull.isFormOpen) {
      if (pull.isFormOpen) delay(450)
      sharpness = if (pull.isFormOpen) NEAR_SCALE else 1f
    }
    LaunchedEffect(pull, form, form.isOnBack, pull.isFormOpen) { if (pull.isFormOpen) pull.show(isBack = form.isOnBack) }
    val close = {
      isAskingToDiscard = false
      if (pull.isFormOpen) {
        focus.clearFocus()
        pull.close { form = CardFormState(suggestedName = "") }
      }
    }
    // The buttons can still be tapped while they fade.
    val askToClose: () -> Unit = { if (pull.isFormOpen && form.isTouched) isAskingToDiscard = true else close() }
    // The light the card sets free: it builds up under the pull, bursts out with the card and rings once more as that lands.
    // Not worked out while drawing, as the layer the Wallet is recorded into cannot tell its density.
    val cardMiddle = with(density) { (pocketTop - cardInSight + cardHeight / 2).toPx() }
    val drawLight: DrawScope.() -> Unit = {
      val center = Offset(size.width / 2f, cardMiddle - pull.rise)
      val light = atmosphere.lightMix.value
      // The room takes on the color of the card as it is pulled, which in a light room is also what makes the light show. The
      // wave of light from the landing card clears it away.
      val wave = pull.ring.value
      val front = (wave * 1.4f).coerceAtMost(1f)
      val cleared = (wave * 1.4f - 0.4f).coerceAtLeast(0f)
      // White hardly shows on a light room, so there the room deepens a little around the card while that flies up.
      val dusk = pull.dusk + if (pull.isTurnedWhole) 1.1f * light * pull.glow else 0f
      if (dusk > 0.004f && wave < 1f) {
        val near = if (wave > 0f) 0f else 0.45f
        drawRect(
          Brush.radialGradient(
            cleared to duskColor.copy(alpha = near * dusk),
            front to duskColor.copy(alpha = lerp(0.45f, 0.95f, front) * dusk),
            1f to duskColor.copy(alpha = 0.95f * dusk),
            center = center,
            radius = size.height * 0.72f,
          ),
        )
      }
      val color = lerp(atmosphere.stageGlow.value, Color.White, lerp(0.62f, 0.94f, light))
      val strength = 1.17f
      drawGlow(color, center, size.width * (0.7f + 0.7f * pull.burst), pull.glow * strength * if (pull.isTurnedWhole) lerp(1f, 2.4f, light) else 1f)
      // For the same reason it also has to reach further out from behind the card.
      if (pull.isRising) {
        val reach = if (hasPocket) 0.6f * (pull.rising / 0.07f).coerceAtMost(1f) else 1.3f
        drawGlow(color, center, size.width * (if (hasPocket) 1.05f + 0.7f * pull.burst else 0.86f), pull.glow * reach * light)
      }
      val waveIn = (wave / 0.18f).coerceAtMost(1f)
      drawGlow(color, center, size.width * (0.5f + 0.9f * wave), 0.7f * strength * light * (1f - wave) * waveIn)
      // The wave carries the light out through the room. Against a light one it has to be whiter and stronger to be seen.
      val crest = lerp(1f, if (hasPocket) 1.45f else 1.7f, light) * waveIn * (1f - ((wave - 0.55f) / 0.45f).coerceIn(0f, 1f))
      val crestColor = lerp(sheen, Color.White, light)
      if (crest > 0.004f) {
        drawRect(
          Brush.radialGradient(
            0f to crestColor.copy(alpha = 0.5f * crest * (1f - wave)),
            (cleared + front) / 2f to crestColor.copy(alpha = 0.42f * crest),
            front to crestColor.copy(alpha = 0f),
            center = center,
            radius = size.height * 0.72f,
          ),
        )
      }
    }
    val currentLight by rememberUpdatedState(drawLight)
    val morph = remember(pull, cardWidth, cardHeight) { PillMorph(cardWidth, cardHeight) { pull.rising } }
    // It holds the other cards by their lower end, so none of them shows below it. While its corners are still rounder than
    // theirs they have to end higher up.
    val currentEdge by rememberUpdatedState {
      with(density) {
        val height = if (pull.isPartlyPill) morph.height else cardHeight
        val lowerEnd = (height / 2 - (morph.cornerAt(height) - CARD_CORNER_RADIUS)).toPx() * pull.scale
        // It is a little nearer than they are, and so larger. Behind the middle of it, they stay hidden as it sways.
        val aside = cardHeight.toPx() / 2f * (pull.scale - 1f)
        cardMiddle - pull.rise + lowerEnd - aside - cardHeight.toPx()
      }
    }
    val edge = remember { { currentEdge() } }
    LaunchedEffect(pull) { if (hasPocket) pull.beckon() else pull.arrive(light = { currentLight() }, edge = edge) }
    val save: () -> Unit = {
      if (pull.isFormOpen) {
        val draft = form.draft
        val card = draft.toCard(UUID.randomUUID().toString(), CardAppearance.Preset(look), System.currentTimeMillis())
        if (card == null) {
          form.isMissingShown = true
          haptics.toggleOff()
          (if (draft.isNumberMissing) form.numberFocus else if (draft.isExpiryMissing) form.expiryFocus else form.cvvFocus).requestFocus()
        } else {
          saved = card
          focus.clearFocus()
          pull.land()
        }
      }
    }
    BackHandler(pull.isOut, askToClose)
    val pocketShift = { with(density) { pull.sunk.value * POCKET_HEIGHT.toPx() } }
    val screenHeight = with(density) { maxHeight.toPx() }

    // Comes in with the wave, as it has the color of the room behind that.
    if (hasPocket) PillVeil(
      backdrop = backdrop,
      atmosphere = atmosphere,
      isLight = isLight,
      bottom = { screenHeight },
      onEachFrame = {},
      modifier = Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = pull.veilIn },
    )

    if (hasPocket) Spacer(Modifier.fillMaxSize().drawBehind { drawLight() })

    if (hasPocket) Box(Modifier.fillMaxWidth().height(pocketTop - cardInSight).padding(top = statusBar + HEADER_HEIGHT, bottom = 16.dp), BiasAlignment(-1f, HEADLINE_BIAS)) {
      Column(Modifier.outOfReach(pull.isOut).graphicsLayer { alpha = launchReveal() }.padding(horizontal = 24.dp)) {
        // Already large, so it grows less than other text does.
        val scale = 1f / density.fontScale.coerceAtLeast(1f) * density.fontScale.coerceIn(1f, 1.15f)
        val headline = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp * scale, lineHeight = 45.sp * scale, letterSpacing = (-0.6).sp)
        val quiet = { lerp(heroBackdrop(atmosphere), atmosphere.onStageMuted.value, 0.72f) }
        Text("No account.", Modifier.sweptAway(pull, 3).roomInk(quiet), style = headline)
        Text("No internet.", Modifier.sweptAway(pull, 2).roomInk(quiet), style = headline)
        Text("Just your cards.", Modifier.sweptAway(pull, 1).roomInk { atmosphere.onStage.value }, style = headline)
        Spacer(Modifier.height(16.dp))
        Text("Encrypted, and only on this phone.", Modifier.sweptAway(pull, 0).roomInk { atmosphere.onStageMuted.value }, style = MaterialTheme.typography.bodyLarge)
      }
    }

    // The card and its pocket are one thing to pull on, so a swipe may also begin on the pocket.
    Box(
      Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .height(POCKET_HEIGHT + cardHeight + REACH_ABOVE)
        .graphicsLayer { alpha = launchReveal() }
        .draggable(
          state = rememberDraggableState { pull.dragBy(it) },
          orientation = Orientation.Vertical,
          enabled = !pull.isOut,
          startDragImmediately = false,
          onDragStarted = { pull.grab() },
          onDragStopped = { pull.release() },
        ),
    ) {
      Box(
        Modifier
          .align(Alignment.TopCenter)
          .offset(y = cardHeight - cardInSight + REACH_ABOVE)
          .size(cardWidth, cardHeight)
          .graphicsLayer {
            // Comes nearer from its upper left corner, which stays where it is. It turns over further away, where there is room.
            val facing = cos(Math.toRadians(pull.turn.y.toDouble())).toFloat()
            val near = lerp(1f, NEAR_SCALE, pull.near.value * facing * facing)
            val nameRoom = size.width - (FACE_INSET * 2 + 31.dp).toPx()
            val caret = (screenWidth.toPx() - size.width) / 2f + (FACE_INSET.toPx() + bankLine.x.dp.toPx().coerceAtMost(nameRoom)) * near
            val along = (caret - screenWidth.toPx() + CARET_MARGIN.toPx()).coerceAtLeast(0f) * bankHeld.value
            translationX = (near - 1f) / 2f * size.width - along
            translationY = (near - 1f) / 2f * size.height - pull.rise
            // Shudders in the grip of the pocket's edge, so that is what it turns about.
            transformOrigin = if (!hasPocket || pull.rising > 0f) TransformOrigin.Center else TransformOrigin(0.5f, (cardInSight.toPx() + pull.rise) / size.height)
            rotationZ = pull.shudder
            scaleX = pull.scale * near
            scaleY = pull.scale * near
            if (pull.isTurnedWhole) {
              rotationX = pull.turn.x
              rotationY = pull.turn.y
              cameraDistance = CARD_CAMERA_DISTANCE_FACTOR * density.density
            }
          }
          .draggable(
            state = rememberDraggableState { pull.turnBy(it / with(density) { cardWidth.toPx() } * TURN_REACH) },
            orientation = Orientation.Horizontal,
            enabled = pull.isFormOpen,
            onDragStarted = { pull.holdTurn() },
            onDragStopped = { speed -> pull.letTurnGo(speed / with(density) { cardWidth.toPx() } * TURN_REACH)?.let { form.focusSide(it) } },
          )
          .pointerInput(pull) {
            detectTapGestures { at ->
              if (!pull.isOut) {
                pull.takeOut()
              } else if (pull.isFormOpen) {
                haptics.segmentTick()
                form.focusAt(at.x / size.width, at.y / size.height)
              }
            }
          }
          .then(if (pull.isOut) Modifier else Modifier.semantics {
            contentDescription = "Add Card"
            role = Role.Button
            onClick {
              pull.takeOut()
              true
            }
          }),
        Alignment.Center,
      ) {
      if (!hasPocket) MorphShadow(morph, atmosphere, isShown = { pull.isPartlyPill })
      Box(if (!hasPocket) Modifier.size(cardWidth, cardHeight).cutTo(morph, isCut = { pull.isPartlyPill }) else Modifier, Alignment.Center) {
      CompositionLocalProvider(LocalDensity provides Density(density.density * sharpness, density.fontScale)) {
      PocketCard(
        spec = spec,
        atmosphere = atmosphere,
        // Comes to rest flat and still, as the cards in the Wallet are.
        liveAmount = { (2f - 2f * pull.landing).coerceIn(0f, 1f) * (1f - pull.near.value).coerceIn(0f, 1f) * pull.settled },
        turn = { pull.turn },
        near = { pull.near.value },
        isTurnedOutside = { pull.isTurnedWhole },
        modifier = Modifier.requiredSize(cardWidth, cardHeight).graphicsLayer {
          scaleX = 1f / sharpness
          scaleY = 1f / sharpness
        },
        overlay = {
          // The shade the pocket's edge casts on the card. Kept inside the card, so none of it falls on the room.
          if (hasPocket) Box(Modifier.matchParentSize().clip(RoundedCornerShape(CARD_CORNER_RADIUS))) {
            Spacer(
              Modifier
                .align(Alignment.TopCenter)
                .requiredSize(screenWidth, POCKET_HEIGHT)
                .graphicsLayer { translationY = cardInSight.toPx() + pull.rise - pull.lip + pocketShift() }
                .dropShadow(PocketShape, Shadow(radius = 14.dp, color = shade)),
            )
          }
        },
        back = {
          Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
            val draft = form.draft
            val shown = remember(draft, form.isOnBack) { BLANK.copy(network = draft.network, cardholderName = draft.name, issuer = draft.issuer, nickname = draft.nickname, cvv = if (draft.cvv.isEmpty() && !form.isOnBack) null else draft.cvv.padEnd(draft.network.cvvLength.first, '•'), pin = draft.pin.ifEmpty { null }) }
            CardBackFace(shown, revealCvv = saved == null, revealPin = saved == null, onToggleCvv = {}, onTogglePin = {}, isTyped = true, isCvvActive = form.isOnBack)
          }
        },
      ) {
        // Set like the name and the contactless mark of a real card, whose places these are.
        Row(
          Modifier.fillMaxWidth().clearAndSetSemantics {}.padding(horizontal = 24.dp, vertical = 22.dp).height(19.dp).graphicsLayer { alpha = pull.blankIn },
          Arrangement.SpaceBetween,
          Alignment.CenterVertically,
        ) {
          Text(
            text = "Add Card",
            modifier = Modifier.wrapContentHeight(unbounded = true),
            style = TextStyle(color = Color.White, fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_ISSUER_WEIGHT, fontSize = 15.sp, letterSpacing = 0.sp),
          )
          Icon(rememberIcon(R.drawable.ic_add), null, Modifier.requiredSize(23.dp), tint = Color.White.copy(alpha = 0.86f))
        }
        Box(Modifier.fillMaxSize().clearAndSetSemantics {}.graphicsLayer { alpha = if (pull.isFilled) 0f else pull.draftIn }) { CardDraftFace(form.draft, form.active, bankLine) }
        // Changes while only the back is in sight.
        saved?.let { card -> Box(Modifier.fillMaxSize().clearAndSetSemantics {}.graphicsLayer { alpha = if (pull.isFilled) 1f else 0f }) { CardFrontFace(card, isMasked = true) } }
      }
      }
      if (!hasPocket) {
        Spacer(Modifier.matchParentSize().drawBehind { if (pull.isPartlyPill) drawPillSurface(morph, pillColor(atmosphere, isLight), pillTone) })
        WalletSearchPill(
          isSearching = false,
          query = remember { TextFieldState() },
          openWidth = cardWidth,
          atmosphere = atmosphere,
          isLight = isLight,
          haptics = haptics,
          onSearch = {},
          onAdd = {},
          onClose = {},
          onEnter = {},
          isBare = true,
          modifier = Modifier.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup().graphicsLayer {
            alpha = morph.labelIn
            scaleX = morph.pillScale
            scaleY = morph.pillScale
            // Out of the way of the taps on the card.
            translationX = if (pull.isPartlyPill) 0f else size.width * 20f
          },
        )
      }
      }
      }

      if (hasPocket) Box(
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(POCKET_HEIGHT)
          .graphicsLayer { translationY = pocketShift() }
          .pocket(atmosphere, lift = { pull.lip }),
      ) {
        TextButton(
          onClick = haptics::segmentTick,
          enabled = !pull.isOut,
          shapes = ButtonDefaults.shapes(CircleShape, RoundedCornerShape(14.dp)),
          modifier = Modifier.align(Alignment.BottomCenter).outOfReach(pull.isOut).padding(bottom = pillBottom + 16.dp).heightIn(min = 48.dp).roomControlColors(atmosphere) { heroBackdrop(atmosphere) },
          colors = ButtonDefaults.textButtonColors(contentColor = ControlInk.ON_TONAL, disabledContentColor = ControlInk.ON_TONAL),
        ) {
          Text("Import Backup", style = MaterialTheme.typography.titleSmall)
        }
      }
    }

    // Waits below the screen from the start, as building it when the card comes loose would hold up the flight.
    WalletSearchPill(
      isSearching = false,
      query = remember { TextFieldState() },
      openWidth = cardWidth,
      atmosphere = atmosphere,
      isLight = isLight,
      haptics = haptics,
      onSearch = {
        if (pull.isLanding) onSearch()
        pull.hurry()
      },
      onAdd = {
        if (pull.isLanding) onAddNext()
        pull.hurry()
      },
      onClose = {},
      onEnter = {},
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pillBottom).clearAndSetSemantics {}.focusProperties { onEnter = { if (!pull.isLanding) cancelFocusChange() } }.focusGroup().graphicsLayer {
        // The real one is back.
        alpha = if (isLeaving && !hasPocket) 0f else 1f
        translationY = (1f - pull.pillUp.value) * (PILL_HEIGHT + pillBottom + 24.dp).toPx()
      },
    )
    if (hasPocket) {
      WalletHeader(count, atmosphere, onChangeCount, onOpenStudio, Modifier.outOfReach(pull.isOut).graphicsLayer { alpha = pull.headerIn.value }.padding(top = statusBar))
      // It is there again before the card is saved, and leaving by it would lose that.
      if (pull.isOut) Spacer(Modifier.fillMaxWidth().height(statusBar + HEADER_HEIGHT).pointerInput(Unit) {})
    }

    // Also there from the start, out of reach below the screen.
    val container = if (isLight) lerp(room.dockSurface, Color.White, 0.6f) else lerp(room.stageBottom, room.tonalContainer, 0.72f)
    Box(
      Modifier
        .fillMaxSize()
        .then(if (pull.isFormOpen) Modifier else Modifier.clearAndSetSemantics {})
        .focusProperties { onEnter = { if (!pull.canType) cancelFocusChange() } }
        .focusGroup()
        .graphicsLayer {
          alpha = pull.formIn.value.coerceIn(0f, 1f)
          translationY = if (pull.canType || pull.formIn.value > 0f) 0f else size.height * 2f
        },
    ) {
      CardFormHeader(room, onClose = askToClose, onSave = save, Modifier.padding(top = statusBar, start = 10.dp, end = SIDE_MARGIN))
      val line = Modifier.offset { IntOffset(0, (formTop + cardHeight * lerp(1f, NEAR_SCALE, pull.near.value) + 26.dp).roundToPx()) }
      CardEntry(form, line.fillMaxWidth().height(56.dp))
      CardEntryProblem(form, line)
    }
    if (isAskingToDiscard) {
      AlertDialog(
        onDismissRequest = { isAskingToDiscard = false },
        title = { Text("Discard this card?") },
        text = { Text("What you typed will be gone.") },
        confirmButton = { TextButton(close, ButtonDefaults.shapes(), colors = ButtonDefaults.textButtonColors(contentColor = room.onTonalContainer)) { Text("Discard") } },
        dismissButton = { TextButton({ isAskingToDiscard = false }, ButtonDefaults.shapes(), colors = ButtonDefaults.textButtonColors(contentColor = room.onTonalContainer)) { Text("Keep Editing") } },
        containerColor = container,
        titleContentColor = room.onTonalContainer,
        textContentColor = room.onTonalContainer,
      )
    }
  }
}

/** Lifted out of the way by the card as it comes past, the lines nearest to it first. */
private fun Modifier.sweptAway(pull: AddCardMotion, order: Int) = graphicsLayer {
  val gone = ((pull.rising * FLIGHT_MS - 40f * order) / 300f).coerceIn(0f, 1f)
  alpha = (1f - gone) * (1f - gone)
  translationY = -56.dp.toPx() * gone * gone
  renderEffect = if (gone > 0f && gone < 1f) BlurEffect(12.dp.toPx() * gone, 12.dp.toPx() * gone, TileMode.Decal) else null
}

/** The same color with more of it in it. */
private fun Color.richer(by: Float): Color {
  val gray = (red + green + blue) / 3f
  return Color((gray + (red - gray) * by).coerceIn(0f, 1f), (gray + (green - gray) * by).coerceIn(0f, 1f), (gray + (blue - gray) * by).coerceIn(0f, 1f))
}

private fun DrawScope.drawGlow(color: Color, center: Offset, radius: Float, amount: Float) {
  if (amount <= 0.004f) return
  drawRect(Brush.radialGradient(0f to color.copy(alpha = 0.85f * amount), 0.45f to color.copy(alpha = 0.4f * amount), 1f to color.copy(alpha = 0f), center = center, radius = radius))
}

/** The front of the pocket: the room's own color, a little nearer, with the light catching its upper edge, which is stretched up by [lift]. */
private fun Modifier.pocket(atmosphere: AnimatedAtmosphere, lift: () -> Float): Modifier = drawWithCache {
  val front = Path()
  val edge = Path()
  val stroke = Stroke(1.dp.toPx())
  onDrawBehind {
    val light = atmosphere.lightMix.value
    val near = lerp(atmosphere.tonalContainer.value, Color.White, 0.6f * light)
    val top = lerp(atmosphere.stageBottom.value, near, lerp(0.5f, 0.85f, light))
    val bottom = lerp(atmosphere.stageBottom.value, near, lerp(0.16f, 0.4f, light))
    val lifted = lift()
    front.setPocket(size, this, lifted)
    edge.setPocket(size, this, lifted, isClosed = false)
    drawPath(front, Brush.verticalGradient(listOf(top, bottom)))
    drawPath(edge, Color.White.copy(alpha = lerp(0.09f, 0.7f, light)), style = stroke)
  }
}

private object PocketShape : Shape {
  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = Outline.Generic(Path().apply { setPocket(size, density) })
}

/** A straight edge with a dip in the middle, where a thumb takes hold of the card. [lift] pulls it up, all but the ends at the sides of the screen. */
private fun Path.setPocket(size: Size, density: Density, lift: Float = 0f, isClosed: Boolean = true) = with(density) {
  val middle = size.width / 2f
  val half = 66.dp.toPx()
  val depth = 30.dp.toPx() - lift
  val seam = 26.dp.toPx()
  rewind()
  moveTo(0f, 0f)
  cubicTo(seam * 0.5f, 0f, seam * 0.5f, -lift, seam, -lift)
  lineTo(middle - half, -lift)
  cubicTo(middle - half * 0.56f, -lift, middle - half * 0.56f, depth, middle, depth)
  cubicTo(middle + half * 0.56f, depth, middle + half * 0.56f, -lift, middle + half, -lift)
  lineTo(size.width - seam, -lift)
  cubicTo(size.width - seam * 0.5f, -lift, size.width - seam * 0.5f, 0f, size.width, 0f)
  if (isClosed) {
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
  }
}

/** How far up the places of the card are from where it rests in the pocket, in pixels, and how deep in dp it is in there. */
private data class CardWays(val toForm: Float, val toWallet: Float, val toPill: Float, val depth: Float, val dp: Float)

/**
 * Moves the card through being added: out of the pocket's grip or from being the search pill, to the top where it is filled in, and once saved
 * around and down into its place in the Wallet. All ways are upwards from where it rests in the pocket, in pixels.
 */
@Stable
private class AddCardMotion(
  private val hasPocket: Boolean,
  private var ways: CardWays,
  private val haptics: CardNestHaptics,
  scope: CoroutineScope,
  private val onSaved: () -> Unit,
  private val onLanded: () -> Unit,
  private val onOwnRoom: (Boolean) -> Unit,
  private val arrival: CardArrival,
  private val onClosed: () -> Unit,
) {
  private enum class Phase { IN_POCKET, RISING, IN_FORM, LANDING, CLOSING }

  private var phase by mutableStateOf(if (hasPocket) Phase.IN_POCKET else Phase.RISING)

  val isOut get() = phase != Phase.IN_POCKET
  val isLanding get() = phase == Phase.LANDING

  private val isMorphing get() = !hasPocket && (phase == Phase.RISING || phase == Phase.CLOSING)

  /** Does not have the whole shape of a card yet, or any more. */
  val isPartlyPill get() = isMorphing && rising < PillMorph.DONE

  val isRising get() = phase == Phase.RISING

  /** The pill and the card it becomes are turned as one. */
  val isTurnedWhole get() = !hasPocket && phase == Phase.RISING

  /** How much of the leaning with the phone is there, which only a whole card does. */
  val settled get() = if (isMorphing) ((rising - PillMorph.DONE) / 0.3f).coerceIn(0f, 1f) else 1f
  val isFormOpen get() = phase == Phase.IN_FORM

  /** The keyboard may come. That is a little before the card lies still, so that both end together. */
  var canType by mutableStateOf(false)
    private set

  /** How far the card is above where it rests in the pocket. */
  var rise by mutableFloatStateOf(if (hasPocket) 0f else ways.toPill)
    private set

  /** How far the pocket's edge is stretched up. */
  var lip by mutableFloatStateOf(0f)
    private set

  /** How the card is turned, in degrees: x leans it back, y spins it around. */
  var turn by mutableStateOf(Offset.Zero)
    private set

  /** Above 1 while the card is nearer than the rest of the Wallet. */
  var scale by mutableFloatStateOf(1f)
    private set

  /** How far the card is knocked askew, in degrees. Every tick that is felt gives it a knock. */
  var shudder by mutableFloatStateOf(0f)
    private set

  /** How much the room has taken on the color of the card. */
  var dusk by mutableFloatStateOf(0f)
    private set

  var glow by mutableFloatStateOf(0f)
    private set

  /** From 0 to 1 on the way up to the form. */
  var rising by mutableFloatStateOf(0f)
    private set

  /** From 0 to 1 on the way from the form into the Wallet. */
  var landing by mutableFloatStateOf(0f)
    private set

  private var spinEnd = 360f

  val burst get() = (if (landing > 0f) landing else rising).let { 1f - (1f - it) * (1f - it) }
  /** How much of the blank front is there, and of the one that is typed on. One is gone before the other comes, which
   * is behind the back while the card spins. */
  val blankIn get() = if (!hasPocket) 0f else if (phase == Phase.RISING) (if (turn.y < 180f) 1f else 0f) else (1f - rising / 0.3f).coerceIn(0f, 1f)
  val draftIn get() = if (isMorphing) ((rising - 0.42f) / 0.22f).coerceIn(0f, 1f) else if (!hasPocket) 1f else if (phase == Phase.RISING) (if (turn.y < 180f) 0f else 1f) else ((rising - 0.32f) / 0.3f).coerceIn(0f, 1f)
  val isFilled by derivedStateOf { landing > 0f && turn.y >= spinEnd - 180f }

  /** How far the pocket has sunk out of the screen. */
  val sunk = Animatable(0f)
  val formIn = Animatable(0f)
  val pillUp = Animatable(0f)

  /** How much of the Wallet's header is there. It is gone before the one of the form comes. */
  val headerIn = Animatable(1f)

  /** How near the card is held, from 0 to 1. */
  val near = Animatable(0f)
  val ring = Animatable(0f)
  private var isHurried = false

  /** How much narrower the cards under it are as it lands. */
  private var give by mutableFloatStateOf(1f)

  /** How long ago it touched the cards under it, in ms. */
  private var sinceTouch by mutableFloatStateOf(0f)

  /** How much of the blur under the pill is there. */
  val veilIn get() = (ring.value / 0.7f).coerceIn(0f, 1f)

  private val scope = CoroutineScope(scope.coroutineContext + Job(scope.coroutineContext.job))
  private var grip = PocketGrip(ways.depth)
  private var motion: Job? = null
  private var turning: Job? = null
  private var sideUp = 0f
  private var isTurnHeld = false
  private var heldFrom = 0f
  private var lastTickAt = 0f
  private var isCaught = true
  private var isTouched = false
  private var shudderSpeed = 0f
  private var knockSide = 1f

  /** The window has another size. What is under way goes on to the new place, and what lies still moves there at once. */
  fun fit(new: CardWays) {
    if (new == ways) return
    ways = new
    if (phase == Phase.IN_FORM) rise = new.toForm
    if (phase == Phase.IN_POCKET) {
      grip = PocketGrip(new.depth)
      rise = 0f
      lip = 0f
      turn = Offset.Zero
    }
  }

  fun stop() = scope.cancel()

  /** Tugs at the card now and then until it is touched, to show that it can be pulled. Not felt, as nobody is holding it. */
  suspend fun beckon() {
    delay(BECKON_FIRST_MS)
    repeat(BECKON_TIMES) {
      for (way in BECKON_TUGS) {
        if (isTouched) return
        grip.grab()
        lastTickAt = grip.height
        move()
        var gone = 0f
        animate(0f, way, animationSpec = tween(BECKON_TUG_MS, easing = FastOutSlowInEasing)) { value, _ ->
          if (!isTouched) grip.pull(value - gone)
          gone = value
        }
        if (isTouched) return
        grip.letGo()
        delay(BECKON_REST_MS)
      }
      delay(BECKON_EVERY_MS)
    }
  }

  fun grab() {
    if (isOut) return
    isTouched = true
    grip.grab()
    isCaught = false
    lastTickAt = grip.height
    move()
  }

  fun dragBy(delta: Float) {
    if (!isOut) grip.pull(-delta / ways.dp)
  }

  fun release() {
    // Tapped while it is also dragged, the drag ends here, but the tap still has to take it all the way out.
    if (!isOut) grip.letGo()
  }

  /** A tap: the same pull, made for you. */
  fun takeOut() {
    if (isOut) return
    grab()
    phase = Phase.RISING
    scope.launch {
      var last = withFrameNanos { it }
      while (!grip.isLoose) {
        withFrameNanos { now ->
          grip.pull(TAP_PULL * (now - last) / 1e9f)
          last = now
        }
      }
    }
  }

  private fun move() {
    if (motion?.isActive == true) return
    motion = scope.launch {
      var last = withFrameNanos { it }
      do {
        withFrameNanos { now ->
          val wasLoose = grip.isLoose
          val seconds = ((now - last) / 1e9f).coerceAtMost(0.034f)
          grip.step(seconds)
          shake(seconds)
          last = now
          lip = grip.lip * ways.dp
          if (!grip.isLoose) {
            rise = grip.rise * ways.dp
            turn = Offset(LEAN * grip.load, 0f)
            glow = 0.3f * grip.load * grip.progress
            dusk = DUSK_BEFORE * grip.progress
            feel()
          } else if (!wasLoose) {
            breakLoose()
          }
        }
      } while (grip.isBusy || abs(shudder) > 0.01f || abs(shudderSpeed) > 1f)
    }
  }

  private fun feel() {
    if (grip.height < lastTickAt) lastTickAt = grip.height
    // Quiet just before it comes loose, so that lands on its own.
    if (grip.height - lastTickAt >= TICK_EVERY && grip.progress < 0.93f) {
      lastTickAt = grip.height
      if (isTouched) haptics.strainTick(0.35f + 0.65f * grip.progress)
      knock(0.22f + 0.5f * grip.progress)
    }
    if (!isCaught && !grip.isPulled && grip.speed == 0f) {
      isCaught = true
      if (grip.height >= PocketGrip.SEAT) haptics.threshold()
    }
  }

  // Not quite left and right in turn, or it would look like a machine.
  private fun knock(degrees: Float) {
    knockSide = if (Random.nextFloat() < 0.8f) -knockSide else knockSide
    shudderSpeed += knockSide * degrees * (0.75f + 0.5f * Random.nextFloat()) * SHUDDER_RATE
  }

  private fun shake(seconds: Float) {
    repeat(4) {
      val part = seconds / 4f
      shudderSpeed += (-SHUDDER_RATE * SHUDDER_RATE * shudder - 0.5f * SHUDDER_RATE * shudderSpeed) * part
      shudder += shudderSpeed * part
    }
  }

  private fun breakLoose() {
    grip.letGo()
    haptics.breakaway()
    knock(1.1f)
    riseToForm(push = grip.speed.coerceIn(SLOWEST, FASTEST) * ways.dp * FLIGHT_MS / 1000f)
  }

  private fun riseToForm(push: Float) {
    phase = Phase.RISING
    val from = rise
    val lean = turn.x
    val glowBefore = glow
    val duskBefore = dusk
    scope.launch {
      joinAll(
        launch {
          animate(0f, 1f, animationSpec = tween(FLIGHT_MS, easing = LinearEasing)) { t, _ ->
            rising = t
            if (t > 0.88f) canType = true
            val left = 1f - t
            rise = from + (ways.toForm - from) * (1f - left * left * left) + push * t * left * left * left
            scale = 1f + NEARER * sin(PI.toFloat() * t.pow(0.8f))
            spinTo(Offset(lean * left * left - 9f * sin(PI.toFloat() * t), 360f * SPIN.transform((t / 0.9f).coerceAtMost(1f))))
            glow = glowBefore * left + (t / 0.07f).coerceAtMost(1f) * left.pow(1.7f)
            dusk = lerp(lerp(duskBefore, 1f, (t / 0.1f).coerceAtMost(1f)), DUSK_IN_FORM, ((t - 0.2f) / 0.8f).coerceIn(0f, 1f))
          }
          haptics.threshold()
        },
        launch { sunk.animateTo(AWAY, tween(460, delayMillis = 70, easing = FastOutLinearInEasing)) },
        launch { headerIn.animateTo(0f, tween(200)) },
        launch { formIn.animateTo(1f, tween(280, delayMillis = FLIGHT_MS - 280, easing = LinearOutSlowInEasing)) },
      )
      turn = Offset.Zero
      phase = Phase.IN_FORM
    }
  }

  private fun spinTo(next: Offset) {
    // On edge.
    if (floor((turn.y + 90f) / 180f) != floor((next.y + 90f) / 180f)) haptics.segmentTick()
    turn = next
  }

  /** The search pill flies up, grows, and turns into the card. */
  suspend fun arrive(light: DrawScope.() -> Unit, edge: () -> Float) {
    // The first frame builds the whole screen and is late.
    repeat(2) { withFrameNanos { } }
    onOwnRoom(true)
    arrival.leave(light, edge, hold = { FastOutSlowInEasing.transform((rising / 0.24f).coerceIn(0f, 1f)) }, headerIn = { headerIn.value }, veilIn = { 1f - rising / 0.3f })
    scope.launch {
      joinAll(
        launch { fly() },
        launch { moveStack(RISE_MS) },
        launch { headerIn.animateTo(0f, tween(200)) },
        launch { formIn.animateTo(1f, tween(280, delayMillis = RISE_MS - 280, easing = LinearOutSlowInEasing)) },
      )
      turn = Offset.Zero
      phase = Phase.IN_FORM
    }
  }

  /** Up to the top with a sway, a little nearer on the way there. */
  private suspend fun fly() {
    val from = rise
    animate(0f, 1f, animationSpec = tween(RISE_MS, easing = LinearEasing)) { t, _ ->
      rising = t
      if (t > 0.85f) canType = true
      rise = lerp(from, ways.toForm, LIFT.transform(t))
      scale = 1f + 0.1f * sin(PI.toFloat() * t)
      turn = Offset(-8f * sin(PI.toFloat() * t), SWAY * sin(2f * PI.toFloat() * t) * (1f - t))
      // Nothing was pulled, so there is no burst of light. The room only settles into the color of the card.
      glow = 0.4f * sin(PI.toFloat() * t).pow(2)
      dusk = DUSK_IN_FORM * FastOutSlowInEasing.transform(t)
    }
    haptics.threshold()
  }

  private suspend fun moveStack(lengthMs: Int) = animate(0f, lengthMs.toFloat(), animationSpec = tween(lengthMs, easing = LinearEasing)) { ms, _ -> arrival.clock = ms }

  /** Turns to the side that is being filled in. A turn already begun is always finished first, so quick typing on the back is still seen. */
  fun show(isBack: Boolean) {
    val side = if (isBack) 180f else 0f
    // Turned by hand it may be on its way to the same side the other way around.
    if (sideUp.mod(360f) != side) sideUp = side
    if (isFormOpen && !isTurnHeld && turning?.isActive != true) settleTurn(null)
  }

  /** The card is turned by hand. */
  fun holdTurn() {
    if (!isFormOpen) return
    turning?.cancel()
    isTurnHeld = true
    heldFrom = sideUp
  }

  fun turnBy(degrees: Float) {
    if (isTurnHeld && isFormOpen) spinTo(Offset(0f, (turn.y + degrees).coerceIn(heldFrom - 180f, heldFrom + 180f)))
  }

  /** Let go at [speed], in degrees a second. Falls to the side it is nearer to or was flicked to. Gives whether that is the back. */
  fun letTurnGo(speed: Float): Boolean? {
    if (!isTurnHeld) return null
    isTurnHeld = false
    if (!isFormOpen) return null
    sideUp = (((turn.y + speed * 0.16f) / 180f).roundToInt() * 180f).coerceIn(heldFrom - 180f, heldFrom + 180f)
    settleTurn(speed)
    return sideUp.mod(360f) == 180f
  }

  private fun settleTurn(thrownAt: Float?) {
    turning = scope.launch {
      if (thrownAt != null) {
        // As heavy as when it turns by itself, however hard it is thrown, and never past its side.
        val left = sideUp - turn.y
        val most = minOf(TURN_TOP_SPEED, abs(left) * sqrt(TURN_STIFFNESS))
        val speed = if (thrownAt * left > 0f) thrownAt.coerceIn(-most, most) else 0f
        animate(turn.y, sideUp, speed, spring(dampingRatio = 1f, stiffness = TURN_STIFFNESS, visibilityThreshold = 0.05f)) { value, _ -> spinTo(Offset(0f, value)) }
      }
      turn = Offset(0f, turn.y.mod(360f))
      sideUp = sideUp.mod(360f)
      while (turn.y != sideUp) {
        haptics.segmentTick()
        animate(turn.y, sideUp, animationSpec = tween(TURN_MS, easing = TURNING)) { value, _ -> turn = Offset(0f, value) }
      }
    }
  }

  // The same place, the short way from the front.
  private val shortTurn get() = if (turn.y > 180f) turn.y - 360f else turn.y

  /** Puts the card back where it came from. [onHidden] is when what was typed can be cleared from it. */
  fun close(onHidden: () -> Unit) {
    if (!isFormOpen) return
    phase = Phase.CLOSING
    turning?.cancel()
    val from = rise
    val turned = shortTurn
    val duskBefore = dusk
    // With its back up it has to turn over before it folds up into the pill.
    val isOver = !hasPocket && abs(turned) > 1f
    val length = if (hasPocket) CLOSE_MS else if (isOver) FOLD_FROM_BACK_MS else CardArrival.RETURN_MS
    canType = false
    onOwnRoom(hasPocket)
    if (!hasPocket) arrival.comeBack()
    scope.launch {
      joinAll(
        launch { formIn.animateTo(0f, tween(150)) },
        launch { headerIn.animateTo(1f, tween(220, delayMillis = if (hasPocket) CLOSE_MS - 180 else 200)) },
        launch {
          animate(0f, 1f, animationSpec = tween(length, easing = LinearEasing)) { t, _ ->
            val way = FastOutSlowInEasing.transform(t)
            rise = lerp(from, if (hasPocket) 0f else ways.toPill, way)
            turn = Offset(0f, lerp(turned, 0f, FastOutSlowInEasing.transform((t / (if (isOver) 0.44f else 0.7f)).coerceAtMost(1f))))
            dusk = lerp(duskBefore, 0f, t)
            // Folds up as it comes down, and comes to rest in both at once.
            rising = 1f - if (hasPocket) t else if (isOver) FastOutSlowInEasing.transform(((t - 0.18f) / 0.82f).coerceAtLeast(0f)) else way
          }
        },
        launch { if (hasPocket) sunk.animateTo(0f, tween(CLOSE_MS - 60, easing = LinearOutSlowInEasing)) },
        launch { if (!hasPocket) moveStack(CardArrival.RETURN_MS) },
      )
      onHidden()
      haptics.threshold()
      if (hasPocket) {
        grip = PocketGrip(ways.depth)
        phase = Phase.IN_POCKET
      } else {
        onClosed()
      }
    }
  }

  /** Once around and down into its place in the Wallet, as the card that was added. */
  fun land() {
    if (!isFormOpen) return
    phase = Phase.LANDING
    canType = false
    turning?.cancel()
    haptics.threshold()
    val from = rise
    val turned = shortTurn
    // Whichever side is up, both have to come past, as the print changes while the back hides it.
    spinEnd = if (turned > 90f) 720f else 360f
    val duskBefore = dusk
    scope.launch {
      if (!hasPocket) {
        // From here on the Wallet itself is what lies behind.
        onSaved()
        arrival.land(veilIn = { veilIn }, give = { give }, sinceTouch = { sinceTouch })
        // It has to take in the new card first, which would hold up the flight.
        repeat(2) { withFrameNanos { } }
      }
      joinAll(
        launch { formIn.animateTo(0f, tween(160)) },
        launch { headerIn.animateTo(1f, tween(260, delayMillis = 240)) },
        launch {
          animate(0f, 1f, animationSpec = tween(FLIGHT_MS, easing = LinearEasing)) { t, _ ->
            landing = t
            if (!hasPocket) arrival.clock = t * FLIGHT_MS
            val left = 1f - t
            val arc = sin(PI.toFloat() * t)
            rise = lerp(from, ways.toWallet, DESCENT.transform(t))
            scale = 1f + NEARER * sin(PI.toFloat() * t.pow(0.8f))
            spinTo(Offset(-9f * arc, turned + (spinEnd - turned) * SPIN.transform(((t - 0.05f) / 0.87f).coerceIn(0f, 1f))))
            glow = (t / 0.12f).coerceAtMost(1f) * left.pow(1.7f)
            dusk = lerp(lerp(duskBefore, 1f, (t / 0.15f).coerceAtMost(1f)), DUSK_AT_LANDING, ((t - 0.25f) / 0.75f).coerceIn(0f, 1f))
          }
          haptics.confirm()
          // Gives a little under its own weight.
          animate(1f, 1f, -0.55f, spring(dampingRatio = 0.5f, stiffness = 520f)) { value, _ -> scale = value }
        },
        launch {
          delay(FLIGHT_MS - TOUCH_EARLY_MS)
          if (!hasPocket) animate(0f, CardArrival.KNOCK_MS, animationSpec = tween(CardArrival.KNOCK_MS.toInt(), easing = LinearEasing)) { value, _ -> sinceTouch = value }
        },
        launch {
          // Softer than the card itself does, and begun before it touches down, but never less, or their sides would show.
          delay(FLIGHT_MS - GIVE_IN_MS + 30L)
          animate(1f, 1f - GIVE, animationSpec = tween(GIVE_IN_MS, easing = GIVING)) { value, _ -> give = value }
          animate(1f - GIVE, 1f, animationSpec = tween(GIVE_OUT_MS, easing = GIVING)) { value, _ -> give = value }
        },
        launch {
          val length = if (hasPocket) FIRST_WAVE_MS else WAVE_MS
          delay(FLIGHT_MS - (length * WAVE_EARLY).toLong())
          if (!isHurried) spread(tween(length, easing = WAVE))
        },
        launch {
          delay(PILL_AFTER_MS)
          pillUp.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = 300f, visibilityThreshold = 0.001f))
        },
      )
      if (ring.value < 1f) spread(tween(HURRY_MS, easing = LinearOutSlowInEasing))
      if (hasPocket) onSaved()
      onLanded()
    }
  }

  private suspend fun spread(pace: AnimationSpec<Float>) {
    ring.animateTo(1f, pace) {
      // The blur under the pill has to follow the light, also once the card lies still.
      if (!hasPocket && landing >= 1f) arrival.clock = FLIGHT_MS + 1000f * value
    }
  }

  /** Lets the light run out, so that nobody has to wait for it. */
  fun hurry() {
    if (!isLanding || isHurried) return
    isHurried = true
    scope.launch { ring.stop() }
  }

  private companion object {
    const val BECKON_FIRST_MS = 1500L
    const val BECKON_EVERY_MS = 5000L
    const val BECKON_REST_MS = 260L
    const val BECKON_TUG_MS = 420
    const val BECKON_TIMES = 3

    // How far the finger would move, in dp. Little enough for the card to slide back in.
    val BECKON_TUGS = listOf(16f, 25f)

    /** As far as the pocket sinks, in its own heights, to be gone with its stretched edge. */
    const val AWAY = 1.2f
    const val TAP_PULL = 560f
    const val TICK_EVERY = 4f
    const val DUSK_BEFORE = 0.6f
    const val DUSK_IN_FORM = 0.3f
    const val DUSK_AT_LANDING = 0.6f

    // About 15 swings a second, gone after two or three.
    const val SHUDDER_RATE = 95f
    const val LEAN = 5f
    const val SWAY = 16f
    const val SLOWEST = 620f
    const val FASTEST = 900f
    const val NEARER = 0.17f
    const val RISE_MS = 820
    const val CLOSE_MS = 480
    const val FOLD_FROM_BACK_MS = 780

    val DESCENT = CubicBezierEasing(0.45f, 0f, 0.2f, 1f)
    // The pill first has to get going.
    val LIFT = CubicBezierEasing(0.24f, 0.3f, 0.2f, 1f)

    // Comes out from under the card the moment it lands, and loses speed all the way through the room. The first card has the room
    // to itself, so there it takes longer.
    val WAVE = CubicBezierEasing(0.25f, 0.3f, 0.35f, 1f)
    const val WAVE_MS = 1300
    const val FIRST_WAVE_MS = 1700

    /** Its first part is hidden by the card, so it begins this share of its time before that touches down. */
    const val WAVE_EARLY = 0.13f

    /** What is left of the wave when something is wanted of the Wallet already. */
    const val HURRY_MS = 220
    // It is as good as down by then.
    const val TOUCH_EARLY_MS = 60L
    const val GIVE = 0.0145f
    const val GIVE_IN_MS = 200
    const val GIVE_OUT_MS = 420
    val GIVING = CubicBezierEasing(0.4f, 0f, 0.5f, 1f)
    val SPIN = CubicBezierEasing(0.32f, 0.2f, 0.3f, 1f)
    val PILL_AFTER_MS = FLIGHT_MS - 200L
  }
}
