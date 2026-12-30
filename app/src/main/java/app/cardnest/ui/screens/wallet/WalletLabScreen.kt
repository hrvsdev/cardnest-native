package app.cardnest.ui.screens.wallet

import android.os.SystemClock
import android.view.animation.AnimationUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import app.cardnest.R
import app.cardnest.domain.card.CardQueries
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardRecord
import app.cardnest.ui.components.card.CARD_ASPECT_RATIO
import app.cardnest.ui.components.card.CARD_CORNER_RADIUS
import app.cardnest.ui.components.card.CardAtmosphere
import app.cardnest.ui.components.card.CardFrontFace
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.cardUnifiedFaceSurface
import app.cardnest.ui.components.card.rememberCardShaderState
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.EdgePull
import app.cardnest.ui.motion.LocalLaunchReveal
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.motion.tactilePress
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.PresetCardShadow
import app.cardnest.ui.screens.showcase.SwipeSelection
import app.cardnest.ui.screens.showcase.drawRoom
import app.cardnest.ui.screens.showcase.findActivity
import app.cardnest.ui.screens.showcase.rememberAnimatedAtmosphere
import app.cardnest.ui.screens.showcase.roomInk
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val SIDE_MARGIN = 20.dp

/** How far above the bottom of the screen the controls there rest. */
internal fun restingBottom(navigationBar: Dp): Dp = maxOf(navigationBar + 8.dp, 20.dp)

internal val HEADER_HEIGHT = 64.dp

// How far the card under the pill shows above it. Level with the pill, the two edges read as one.
private val PILL_OVERLAP = 18.dp
private val BLUR_HEIGHT = 172.dp
private val KEYBOARD_GAP = 10.dp
private val CONTACT_SHADE = Color(0xFF10131A).copy(alpha = 0.26f)
private val SAMPLE_COUNTS = listOf(10, 30, 3, 0)
private const val OPEN_STIFFNESS = 260f
private val FROM_TOP = TransformOrigin(0.5f, 0f)

/** Temporary: the wallet stack with sample cards, for trying on the phone. Opens Card Studio from its header. */
@Composable
internal fun WalletLab(studio: @Composable () -> Unit) {
  var isStudioOpen by rememberSaveable { mutableStateOf(false) }
  var count by rememberSaveable { mutableIntStateOf(SAMPLE_COUNTS.first()) }
  var openCard by rememberSaveable { mutableIntStateOf(0) }

  val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
  var addSession by remember { mutableIntStateOf(0) }
  // Chosen for the card that is being added.
  var chosenLook by remember(addSession) { mutableStateOf<String?>(null) }
  val look = chosenLook ?: if (isLight) LIGHT_BLANK_CARD else DARK_BLANK_CARD

  // Cards typed in while trying things out. They are gone with the app, as nothing is stored yet.
  var added by remember { mutableStateOf(emptyList<CardRecord>()) }

  if (isStudioOpen) {
    BackHandler { isStudioOpen = false }
    studio()
    return
  }

  var isAddOpen by remember { mutableStateOf(false) }
  // Once the new card has landed, the screen it came from fades from over the real Wallet, which looks the same by then.
  var isAddLeaving by remember { mutableStateOf(false) }
  // The pill that comes with the new card can be tapped before the real one is there.
  var isSearchWanted by remember { mutableStateOf(false) }
  var isAddWanted by remember { mutableStateOf(false) }
  val arrival = remember { CardArrival() }
  val startAdding = {
    addSession++
    isAddLeaving = false
    isAddWanted = false
    isSearchWanted = false
    arrival.isPillTaken = true
    isAddOpen = true
  }
  val onChangeCount = {
    isAddLeaving = false
    isAddWanted = false
    isSearchWanted = false
    isAddOpen = false
    arrival.end()
    added = emptyList()
    chosenLook = null
    count = SAMPLE_COUNTS[(SAMPLE_COUNTS.indexOf(count) + 1) % SAMPLE_COUNTS.size]
    openCard = 0
  }
  val addAlpha = remember { Animatable(1f) }
  // While a card is being added the room is as light or dark as that card.
  var isAddRoomLight by remember { mutableStateOf<Boolean?>(null) }
  val steady = { card: CardRecord -> CardPresets.steadyAtmosphere(CardPresets.resolve(card.appearance), isLight) }
  val blankRoom = remember(look, isAddRoomLight, isLight) { CardPresets.steadyAtmosphere(CardPresets.resolve(CardAppearance.Preset(look)), isAddRoomLight ?: isLight) }
  LaunchedEffect(isAddLeaving) {
    if (!isAddLeaving) {
      addAlpha.snapTo(1f)
      return@LaunchedEffect
    }
    addAlpha.animateTo(0f, tween(durationMillis = 180, delayMillis = 120))
    isAddLeaving = false
  }

  val cards = remember(count, added) { added + walletSampleCards(count) }
  val isAdding = isAddOpen || cards.isEmpty()
  if (cards.isNotEmpty()) {
    Box(Modifier.outOfReach(isAdding)) {
      WalletLabScreen(
        cards = cards,
        // The cards that were added may be gone, as after turning the phone.
        openCard = openCard.coerceIn(cards.indices),
        onChangeCount = onChangeCount,
        onOpenCard = { openCard = it },
        onOpenStudio = { isStudioOpen = true },
        onAdd = startAdding,
        arrival = arrival,
        coveredRoom = blankRoom,
        // The new card brings its own shadow, and the two never lie over each other.
        shadowIn = { if (arrival.isLanding) 0f else if (isAddLeaving && cards.size > 1) 1f - addAlpha.value else 1f },
        isSearchWanted = isSearchWanted && !isAddOpen,
        onSearchStarted = {
          isSearchWanted = false
          isAddLeaving = false
        },
      )
    }
  }
  if (isAdding || isAddLeaving) key(addSession) {
    AddCardScreen(
      look = look,
      onLook = { chosenLook = it },
      onRoomLight = { isAddRoomLight = it },
      cards = cards,
      onChangeCount = onChangeCount,
      onOpenStudio = { isStudioOpen = true },
      onSearch = {
        isSearchWanted = true
        isAddWanted = false
      },
      onAddNext = { if (isAddLeaving) startAdding() else isAddWanted = true },
      onClosed = {
        arrival.end()
        isAddOpen = false
      },
      onSaved = { card ->
        openCard = 0
        added = listOf(card) + added
      },
      onLanded = {
        arrival.end()
        if (isAddWanted) {
          startAdding()
        } else {
          isAddLeaving = true
          isAddOpen = false
        }
      },
      arrival = arrival,
      startRoom = remember { cards.getOrNull(openCard)?.let(steady) },
      isLeaving = isAddLeaving,
      modifier = Modifier.graphicsLayer { alpha = if (isAddLeaving) addAlpha.value else 1f },
    )
  }
}

/** Neither focus nor a screen reader gets to what is covered or out of sight. */
internal fun Modifier.outOfReach(isIt: Boolean) = focusProperties { onEnter = { if (isIt) cancelFocusChange() } }.focusGroup().then(if (isIt) Modifier.clearAndSetSemantics {} else Modifier)

/** Where the cards rest on a screen this high. */
internal fun Density.walletGeometry(count: Int, screenHeight: Dp, cardHeight: Dp, statusBar: Dp, pillBottom: Dp) = WalletStackGeometry(
  count = count,
  cardHeight = cardHeight.toPx(),
  top = (statusBar + HEADER_HEIGHT).toPx(),
  restLine = (screenHeight - pillBottom - PILL_HEIGHT - PILL_OVERLAP).toPx(),
  screenBottom = screenHeight.toPx(),
  dp = density,
)

@Composable
private fun WalletLabScreen(cards: List<CardRecord>, openCard: Int, onChangeCount: () -> Unit, onOpenCard: (Int) -> Unit, onOpenStudio: () -> Unit, onAdd: () -> Unit, arrival: CardArrival, coveredRoom: CardAtmosphere, shadowIn: () -> Float, isSearchWanted: Boolean, onSearchStarted: () -> Unit) {
  val count = cards.size
  val specs = remember(cards) { cards.map { CardPresets.resolve(it.appearance) } }
  val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
  val rooms = remember(specs, isLight) { specs.map { CardPresets.steadyAtmosphere(it, isLight) } }
  val density = LocalDensity.current
  val haptics = rememberCardNestHaptics()
  val launchReveal = LocalLaunchReveal.current
  val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  val pillBottom = restingBottom(navigationBar)

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val cardWidth = maxWidth - SIDE_MARGIN * 2
    val cardHeight = cardWidth / CARD_ASPECT_RATIO
    val geometry = remember(maxWidth, maxHeight, statusBar, pillBottom, density, cards) {
      with(density) { walletGeometry(count, maxHeight, cardHeight, statusBar, pillBottom) }
    }
    val screenHeight = with(density) { maxHeight.toPx() }
    val scope = rememberCoroutineScope()
    val perCard = with(density) { WalletFling.FINGER_PER_CARD_DP.dp.toPx() }
    val stack = remember(geometry) { WalletStackState(geometry, openCard, perCard, density.density, haptics, scope) }
    val currentOnOpenCard by rememberUpdatedState(onOpenCard)
    LaunchedEffect(stack) { snapshotFlow { stack.openCard }.collect { currentOnOpenCard(it) } }

    val room by rememberUpdatedState { if (arrival.hasNewRoom) coveredRoom else rooms[stack.openCard.coerceIn(rooms.indices)] }
    val atmosphere = rememberAnimatedAtmosphere(target = { room() }, isFast = { false })
    RoomSystemBars(atmosphere)

    // Not saved with the screen: it can be part of a card number.
    val query = remember(stack) { TextFieldState() }
    val keyboard = rememberSearchKeyboard()
    val pillLift = pillLift(pillBottom)
    fun layoutFor(typed: String, keyboardHeight: Float): WalletSearchLayout = with(density) {
      val matching = CardQueries.search(cards, typed).mapTo(HashSet()) { it.id }
      val lift = (keyboardHeight + KEYBOARD_GAP.toPx() - pillBottom.toPx()).coerceAtLeast(0f)
      WalletSearchLayout(geometry, cards.indices.filter { cards[it].id in matching }, geometry.restLine - lift, exit = if (keyboardHeight > 0f) screenHeight - keyboardHeight else screenHeight)
    }
    DisposableEffect(stack) { onDispose { stack.stop() } }
    LaunchedEffect(stack) {
      query.forget()
      snapshotFlow { if (stack.isSearching) layoutFor(query.text.toString(), keyboard.height) else null }.collect { layout ->
        if (layout == null) query.forget() else stack.showFound(layout)
      }
    }
    val startSearch = {
      keyboard.expect()
      stack.startSearch(layoutFor("", keyboard.height))
    }
    LaunchedEffect(stack, isSearchWanted) {
      if (!isSearchWanted) return@LaunchedEffect
      startSearch()
      onSearchStarted()
    }
    // Results scroll. With nothing typed there are none yet, so a swipe leaves the search and moves the stack as usual.
    val onSearchDrag = {
      keyboard.hide()
      if (query.text.isBlank()) stack.closeSearch()
    }
    BackHandler(stack.isSearching) { stack.closeSearch() }

    val backdrop = rememberGraphicsLayer()

    // The header and the search pill lie next to the stack, not in it, so a tap on them works while the stack still moves.
    Box(Modifier.fillMaxSize()) {
      Box(
        Modifier
          .fillMaxSize()
          .drawWithContent {
            backdrop.record {
              drawRoom(atmosphere, bloomCenter = 0.34f)
              arrival.light?.invoke(this)
              this@drawWithContent.drawContent()
            }
            drawLayer(backdrop)
          }
          .graphicsLayer {
            alpha = if (arrival.isCovered) 0f else launchReveal()
            scaleX = arrival.give()
          }
          .dragsStack(stack, startsAtOnce = stack.isMoving, onSearchDrag = onSearchDrag),
      ) {
        val oldestInSight by remember(stack) { derivedStateOf { cards.indices.lastOrNull(stack::isVisible) ?: 0 } }
        // Where the new card comes to lie.
        val deckTop = with(density) { (statusBar + HEADER_HEIGHT + 4.dp).toPx() }
        // Worked out once for all of them, as each depends on the ones below it.
        val carried by remember(stack, cards, deckTop) {
          derivedStateOf {
            val rest = FloatArray(cards.size, stack::topOf)
            arrival.gatheredTops(rest, with(density) { CATCH_SOFTNESS.toPx() }) ?: arrival.fannedTops(rest, deckTop)
          }
        }
        val topOf = { index: Int -> carried?.get(index) ?: (stack.topOf(index) + screenHeight * arrival.below((oldestInSight - index).coerceAtLeast(0)) + arrival.knock(index) * density.density) }
        val scaleOf = { index: Int -> lerp(stack.scaleOf(index), 1f, arrival.gathered) }

        // The only shadow on the room is the open card's. One around every card adds up to a dirty halo down both sides.
        Box(Modifier.align(Alignment.TopCenter).size(cardWidth, cardHeight).graphicsLayer {
          translationY = stack.shadowTop() + (carried?.let { it[openCard] - stack.topOf(openCard) } ?: 0f)
          // Gone by the time the new card covers them, which has a shadow of its own.
          alpha = stack.openShadow() * shadowIn() * (1f - arrival.gathered)
          // Fading it as a finished picture would cut off all that lies outside the card.
          compositingStrategy = CompositingStrategy.ModulateAlpha
        }) {
          PresetCardShadow(RoundedCornerShape(CARD_CORNER_RADIUS), { atmosphere.lightMix.value }, sizeFactor = 2f)
        }

        // Oldest first, so newer cards lie on top.
        for (index in cards.indices.reversed()) {
          key(cards[index].id) { StackedCard(cards[index], specs[index], cardWidth, cardHeight, index, stack, arrival, topOf, scaleOf, haze = { atmosphere.stageTop.value }) }
        }
      }

      WalletHeader(count, atmosphere, onChangeCount, onOpenStudio, Modifier.graphicsLayer { alpha = arrival.headerIn() }.padding(top = statusBar))
      // The last cards blur and sink into the room under the search pill.
      PillVeil(
        backdrop = backdrop,
        atmosphere = atmosphere,
        isLight = isLight,
        bottom = { screenHeight - pillLift() },
        onEachFrame = {
          launchReveal()
          stack.readMotion()
          arrival.clock
        },
        modifier = Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, -pillLift()) }.graphicsLayer { alpha = arrival.veilIn().coerceIn(0f, 1f) },
      )
      NothingFound(stack, atmosphere, Modifier.align(Alignment.TopCenter).offset { IntOffset(0, geometry.topLine.roundToInt()) })
      WalletSearchPill(
        isSearching = stack.isSearching,
        query = query,
        openWidth = cardWidth,
        atmosphere = atmosphere,
        isLight = isLight,
        haptics = haptics,
        onSearch = startSearch,
        onClose = { stack.closeSearch() },
        onAdd = onAdd,
        // One card left is the one that was meant.
        onEnter = {
          // The last letter may have come together with this, before the cards have followed it.
          stack.showFound(layoutFor(query.text.toString(), keyboard.height))
          if (!stack.openOnlyFound()) keyboard.hide()
        },
        // A swipe may begin on the pill, but a tap there has to work at all times, so it never takes a touch early.
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .offset { IntOffset(0, -pillLift()) }
          .graphicsLayer { alpha = if (arrival.isPillTaken) 0f else 1f }
          .padding(bottom = pillBottom)
          .dragsStack(stack, startsAtOnce = false, onSearchDrag = onSearchDrag),
      )
    }
  }
}

/** How far ahead a card begins to give way to the new one. */
private val CATCH_SOFTNESS = 120.dp

/** What the search pill lies on: the bottom of [backdrop], blurred and sunk into the room. */
@Composable
internal fun PillVeil(backdrop: GraphicsLayer, atmosphere: AnimatedAtmosphere, isLight: Boolean, bottom: () -> Float, onEachFrame: () -> Unit, modifier: Modifier) {
  Spacer(
    modifier
      .fillMaxWidth()
      .height(BLUR_HEIGHT)
      .edgeBlur(
        backdrop = backdrop,
        bottom = bottom,
        reach = 28.dp,
        // Leans towards the pill's own color, so the pill suits whatever card lies behind it.
        tint = { lerp(atmosphere.stageBottom.value, pillColor(atmosphere, isLight), 0.4f) },
        tintAmount = { lerp(0.65f, 0.75f, atmosphere.lightMix.value) },
        onEachFrame = onEachFrame,
      ),
  )
}

// Clearing alone leaves the text in the undo history.
private fun TextFieldState.forget() {
  clearText()
  undoState.clearHistory()
}

/** How far the pill rests above its usual place to stay clear of the keyboard, frame by frame. */
@Composable
private fun pillLift(pillBottom: Dp): () -> Int {
  val density = LocalDensity.current
  val keyboard = WindowInsets.ime
  return { with(density) { (keyboard.getBottom(density) + KEYBOARD_GAP.roundToPx() - pillBottom.roundToPx()).coerceAtLeast(0) } }
}

/**
 * How high the keyboard is or is about to be, so the cards move once and not again when it arrives. Between tapping Search and the
 * keyboard's first frame, that is the height it had last time.
 */
@Stable
private class SearchKeyboard(firstGuess: Int, private val controller: SoftwareKeyboardController?) {
  private var lastHeight = firstGuess
  private var isExpected by mutableStateOf(false)
  private var target by mutableIntStateOf(0)

  val height: Float get() = (if (isExpected) lastHeight else target).toFloat()
  val isAwaited get() = isExpected

  fun expect() {
    isExpected = true
  }

  fun giveUp() {
    isExpected = false
  }

  fun hide() {
    isExpected = false
    controller?.hide()
  }

  fun onTarget(height: Int) {
    target = height
    if (height > 0) {
      lastHeight = height
      isExpected = false
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun rememberSearchKeyboard(): SearchKeyboard {
  val density = LocalDensity.current
  val controller = LocalSoftwareKeyboardController.current
  val target = WindowInsets.imeAnimationTarget
  val keyboard = remember(controller) { SearchKeyboard(with(density) { 320.dp.roundToPx() }, controller) }
  LaunchedEffect(keyboard, target, density) { snapshotFlow { target.getBottom(density) }.collect { keyboard.onTarget(it) } }
  // With a physical keyboard none ever comes.
  LaunchedEffect(keyboard, keyboard.isAwaited) {
    if (keyboard.isAwaited) {
      delay(800L)
      keyboard.giveUp()
    }
  }
  return keyboard
}

@Composable
private fun NothingFound(stack: WalletStackState, atmosphere: AnimatedAtmosphere, modifier: Modifier) {
  AnimatedVisibility(stack.isNothingFound, modifier, enter = fadeIn(CardNestMotion.defaultEffects()), exit = fadeOut(CardNestMotion.fastEffects())) {
    Text(
      text = "No matching cards",
      modifier = Modifier.padding(top = 56.dp).semantics { liveRegion = LiveRegionMode.Polite }.roomInk { atmosphere.onStageMuted.value },
      style = MaterialTheme.typography.bodyLarge,
    )
  }
}

/** Lets a vertical drag here move the stack. Used in more than one place, but only the first to begin moves it until it lets go. */
@Composable
private fun Modifier.dragsStack(stack: WalletStackState, startsAtOnce: Boolean, onSearchDrag: () -> Unit): Modifier {
  // New for a new stack, so a drag that began on the old one does not carry over.
  val hand = remember(stack) { Any() }
  return draggable(
    state = rememberDraggableState { stack.dragBy(hand, it) },
    orientation = Orientation.Vertical,
    startDragImmediately = startsAtOnce,
    onDragStarted = {
      if (stack.isSearching) onSearchDrag()
      stack.grab(hand)
    },
    onDragStopped = { velocity -> stack.release(hand, velocity) },
  )
}

@Composable
private fun BoxScope.StackedCard(card: CardRecord, spec: CardSurfaceSpec, width: Dp, height: Dp, index: Int, stack: WalletStackState, arrival: CardArrival, topOf: (Int) -> Float, scaleOf: (Int) -> Float, haze: () -> Color) {
  val shape = RoundedCornerShape(CARD_CORNER_RADIUS)
  val shaderState = rememberCardShaderState(spec = spec, animateTime = { false }, morphTransitions = false)
  val face = Modifier.cardUnifiedFaceSurface(
    state = shaderState,
    tiltProvider = { Offset.Zero },
    cornerRadius = CARD_CORNER_RADIUS,
    driftAmountProvider = { 0f },
  )

  // A hidden card only works out that it is still hidden. Its layers read nothing that moves, so they are left alone.
  val isVisible by remember(stack, index) { derivedStateOf { stack.isVisible(index) && !(index == 0 && arrival.isLanding) } }

  Box(
    Modifier
      .align(Alignment.TopCenter)
      .size(width, height)
      .graphicsLayer {
        alpha = if (isVisible) 1f else 0f
        // Parked far away, or it would still take the taps of the cards it lies over.
        translationX = if (isVisible) 0f else -size.width * 20f
        if (!isVisible) return@graphicsLayer
        val scale = scaleOf(index)
        translationY = topOf(index)
        scaleX = scale
        scaleY = scale
        transformOrigin = FROM_TOP
      }
      .focusProperties { canFocus = stack.canOpen(index) }
      .clickable(interactionSource = null, indication = null) { stack.open(index) },
  ) {
    // The finished face is kept as a picture, so moving or fading a card never draws its material again.
    Box(
      Modifier.matchParentSize().graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        val amount = if (isVisible) stack.hazeOf(index) else 0f
        colorFilter = if (amount > 0f) ColorFilter.tint(haze().copy(alpha = amount), BlendMode.SrcAtop) else null
      },
    ) {
      Box(Modifier.fillMaxSize().then(face)) { CardFrontFace(card = card, isMasked = true) }
    }

    // Where the next card rests on this one. Kept inside this card's own edges, so nothing spills onto the room.
    if (index > 0) {
      Box(
        Modifier.matchParentSize().graphicsLayer {
          clip = true
          this.shape = shape
        },
      ) {
        Spacer(
          Modifier
            .matchParentSize()
            .graphicsLayer {
              if (!isVisible) return@graphicsLayer
              val scale = scaleOf(index)
              val isUnderNew = index == 1 && arrival.isLanding
              if (isUnderNew) {
                alpha = arrival.contact
                compositingStrategy = CompositingStrategy.ModulateAlpha
              }
              translationY = (if (isUnderNew) stack.topOf(index - 1) - stack.topOf(index) else topOf(index - 1) - topOf(index)) / scale
              scaleX = scaleOf(index - 1) / scale
              transformOrigin = FROM_TOP
            }
            .dropShadow(shape, Shadow(radius = 7.dp, color = CONTACT_SHADE)),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WalletHeader(count: Int, atmosphere: AnimatedAtmosphere, onChangeCount: () -> Unit, onOpenStudio: () -> Unit, modifier: Modifier = Modifier) {
  Row(modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)).fillMaxWidth().height(HEADER_HEIGHT).padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    Text("Wallet", Modifier.weight(1f).roomInk { atmosphere.onStage.value }, style = MaterialTheme.typography.headlineSmall)
    // Only for trying things out.
    for ((label, action) in listOf("$count" to onChangeCount, "Studio" to onOpenStudio)) {
      Text(
        text = label,
        modifier = Modifier.tactilePress(onClick = action).padding(horizontal = 9.dp, vertical = 12.dp).roomInk { atmosphere.onStageMuted.value },
        style = MaterialTheme.typography.labelLarge,
      )
    }
    IconButton({}, IconButtonDefaults.shapes()) {
      Icon(rememberIcon(R.drawable.ic_lock), "Lock", Modifier.size(22.dp).roomInk { atmosphere.onStage.value })
    }
    IconButton({}, IconButtonDefaults.shapes()) {
      Icon(rememberIcon(R.drawable.ic_settings), "Settings", Modifier.size(21.dp).roomInk { atmosphere.onStage.value })
    }
  }
}

@Composable
internal fun RoomSystemBars(atmosphere: AnimatedAtmosphere) {
  val view = LocalView.current
  val isRoomLight by remember(atmosphere) { derivedStateOf { atmosphere.lightMix.value > 0.5f } }

  DisposableEffect(view, isRoomLight) {
    val controller = view.context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
    controller?.isAppearanceLightStatusBars = isRoomLight
    controller?.isAppearanceLightNavigationBars = isRoomLight
    onDispose {}
  }
}

/**
 * Swipes and taps through the stack. The whole stack always flows at one speed, and opening a card is an extra on top of that.
 * Read its values while drawing, never while composing.
 */
@Stable
private class WalletStackState(private val geometry: WalletStackGeometry, initialCard: Int, private val perCard: Float, private val density: Float, private val haptics: CardNestHaptics, private val scope: CoroutineScope) {
  // How far the stack has flowed. It can go a little past the card it lands on, or past either end.
  private var flow by mutableFloatStateOf(initialCard.toFloat())

  // Which card is open, in fractions while one takes over from the next. It never goes past either, so nothing opens by mistake.
  private var opened by mutableFloatStateOf(initialCard.toFloat())

  // How many neighbors share the opening while a long flick rolls by.
  private var spread by mutableFloatStateOf(0f)

  /** The card that is open or about to be. The room takes its color from here. */
  var openCard by mutableIntStateOf(initialCard)
    private set
  var isMoving by mutableStateOf(false)
    private set

  // How far everything was from its new place when a card was last tapped. That difference shrinks away, so the cards between move
  // as one block.
  private val liftBefore = FloatArray(geometry.count)
  private var scrollBehind = 0f
  private var tapProgress by mutableFloatStateOf(1f)

  private val scroll by derivedStateOf { geometry.scroll(flow) + scrollBehind * (1f - tapProgress) }
  private val cardAtTopLine by derivedStateOf { geometry.cardAtTopLine(scroll, ::liftOf) }

  private val lastIndex = geometry.count - 1
  private var moving: Job? = null
  private var calming: Job? = null
  private var tapping: Job? = null
  private var raw = 0f
  private var startCard = 0
  private var grabbedAt = 0f
  private var lastTicked = 0
  private var lastMoveMs = 0L

  // Whichever drag moves the stack. A second one at the same time is ignored.
  private var holder: Any? = null
  private val isDragging get() = holder != null

  // On a slow drag the room follows along. On a quick one it waits for the card that is landed on.
  private val isFast = mutableStateOf(false)
  private var swipe = newSwipe()
  private val edge = EdgePull(geometry.last, perCard, geometry.strip, reachPx = 56f * density, tickPx = 6f * density, onEdge = haptics::rowEnd)

  private fun newSwipe() = SwipeSelection(scope, fastPresetsPerSec = 5f, isFast = isFast, isActive = { isDragging }, choose = { openCard = it })

  private fun nearest(at: Float) = at.coerceIn(0f, geometry.last).roundToInt()

  private fun liftOf(index: Int): Float = lerp(liftBefore[index], geometry.lift(index, opened, spread), tapProgress)

  // While searching, the found cards lie closed up and [roll] is how far they are scrolled, in strips.
  private var results by mutableStateOf<WalletSearchLayout?>(null)
  private var roll by mutableFloatStateOf(0f)
  private var rollEdge = edge

  // An end is felt once per swipe. The keyboard leaving during one moves the ends, which would otherwise be felt anew.
  private var hasKnocked = false

  // How far every card was from its new place when the search last changed, and how fast it was going, in pixels per second. The
  // difference dies out like a spring. Typing on keeps the speed, so a card on its way never stops and starts again.
  private val topBehind = FloatArray(geometry.count)
  private val topSpeed = FloatArray(geometry.count)
  private val depthBehind = FloatArray(geometry.count)
  private val wasVisible = BooleanArray(geometry.count)
  private var shadowBefore = 1f
  private var seconds by mutableFloatStateOf(ARRANGE_SECONDS)
  private val isArranging get() = seconds < ARRANGE_SECONDS
  private var arranging: Job? = null

  // How fast a flick is carrying the whole stack or the results, in pixels per second, and the strip the results are heading for.
  private var travelSpeed = 0f
  private var rollTarget = 0f

  val isSearching get() = results != null
  val isNothingFound get() = results?.found?.isEmpty() == true

  private fun depthOf(index: Int): Float {
    val depth = results?.depth(index, roll) ?: geometry.depth(index, cardAtTopLine)
    return if (isArranging) depth + depthBehind[index] * left(seconds) else depth
  }

  private fun isPlacedInSight(index: Int) = results?.isVisible(index, roll) ?: geometry.isVisible(index, scroll, liftOf(index), cardAtTopLine)

  /** Where the open card belongs. It stays put while cards pass through it, and gives with the stack. */
  fun openPlace() = geometry.openPlace + (flow - opened) * geometry.strip

  /** The shadow lies in the open card's place, but goes along with that card when a search moves it. */
  fun shadowTop() = if (isSearching || isArranging) topOf(openCard) else openPlace()

  /** Nothing lies in the open card's place while searching. */
  fun openShadow(): Float = lerp(shadowBefore, if (isSearching) 0f else 1f, if (isArranging) 1f - left(seconds) else 1f)

  /** Reads everything that moves the cards, for a drawing that has to follow all of them. */
  fun readMotion() {
    topOf(0)
    roll
    seconds
  }

  fun topOf(index: Int): Float {
    val top = placeOf(index)
    return if (isArranging) top + topBehind[index] * left(seconds) + topSpeed[index] * seconds * exp(-ARRANGE_RATE * seconds) else top
  }

  private fun placeOf(index: Int) = results?.top(index, roll) ?: geometry.cardTop(index, scroll, liftOf(index), cardAtTopLine)

  // What is left of a distance after [time] on a spring that does not bounce.
  private fun left(time: Float) = (1f + ARRANGE_RATE * time) * exp(-ARRANGE_RATE * time)

  private fun speedOf(index: Int): Float {
    val travel = if (depthOf(index) == 0f) travelSpeed else 0f
    if (!isArranging) return travel
    val rate = ARRANGE_RATE
    return travel + exp(-rate * seconds) * (topSpeed[index] * (1f - rate * seconds) - topBehind[index] * rate * rate * seconds)
  }

  fun scaleOf(index: Int) = geometry.scale(depthOf(index))

  fun hazeOf(index: Int) = geometry.haze(depthOf(index))

  fun isVisible(index: Int): Boolean =
    if (isArranging) (wasVisible[index] || isPlacedInSight(index)) && topOf(index) < geometry.screenBottom else isPlacedInSight(index)

  /** Closes the open card and shows only the found cards. */
  fun startSearch(layout: WalletSearchLayout) = arrange {
    restAt(openCard)
    showLayout(layout)
    roll = 0f
  }

  /** What is found or how much room there is has changed. */
  fun showFound(layout: WalletSearchLayout) {
    val before = results ?: return
    if (before.found == layout.found && before.bottom == layout.bottom) return
    arrange {
      if (before.found != layout.found) {
        moving?.cancel()
        travelSpeed = 0f
        isMoving = false
        roll = 0f
      }
      showLayout(layout)
      roll = roll.coerceIn(0f, layout.last)
      raw = rollEdge.raw(roll)
    }
    // The keyboard left in the middle of a flick, and there is less to scroll than when it began.
    if (moving?.isActive == true && rollTarget > layout.last) {
      moving?.cancel()
      rollOn(0f, layout.last)
    }
  }

  /** Back to the stack, with [card] open. */
  fun closeSearch(card: Int = openCard) {
    if (!isSearching) return
    // The keyboard leaves too, so cards that sank behind it come back from below the screen.
    arrange(sunkenFrom = geometry.screenBottom) {
      results = null
      restAt(card)
    }
  }

  /** False for a card that is hidden or on its way out. */
  fun canOpen(index: Int): Boolean = isPlacedInSight(index)

  /** Ends all motion, for a stack that is no longer shown. */
  fun stop() {
    for (job in listOf(moving, calming, tapping, arranging)) job?.cancel()
    swipe.cancel()
  }

  fun openOnlyFound(): Boolean {
    val only = results?.found?.singleOrNull() ?: return false
    open(only)
    return true
  }

  private fun showLayout(layout: WalletSearchLayout) {
    results = layout
    rollEdge = EdgePull(layout.last, geometry.strip, geometry.strip, reachPx = 56f * density, tickPx = 6f * density, onEdge = ::knock)
  }

  private fun knock() {
    if (!hasKnocked) haptics.rowEnd()
    hasKnocked = true
  }

  // Drops whatever moves the stack and has it lie still.
  private fun restAt(card: Int) {
    moving?.cancel()
    calming?.cancel()
    tapping?.cancel()
    swipe.cancel()
    travelSpeed = 0f
    holder = null
    isFast.value = false
    isMoving = false
    tapProgress = 1f
    spread = 0f
    flow = card.toFloat()
    opened = card.toFloat()
    openCard = card
  }

  // Everything stays where it is on screen while [change] gives it a new place, and then goes there.
  private inline fun arrange(sunkenFrom: Float? = null, change: () -> Unit) {
    for (index in topBehind.indices) {
      val top = topOf(index)
      val speed = speedOf(index)
      val depth = depthOf(index)
      val isInSight = isVisible(index)
      val isOut = top >= geometry.screenBottom
      topBehind[index] = if (!isInSight && sunkenFrom != null && results?.isSunken(index) == true) sunkenFrom else top.coerceAtMost(geometry.screenBottom)
      topSpeed[index] = if (isInSight && !isOut) speed else 0f
      depthBehind[index] = depth
      wasVisible[index] = isInSight
    }
    shadowBefore = openShadow()
    change()
    for (index in topBehind.indices) {
      topBehind[index] -= placeOf(index)
      depthBehind[index] -= results?.depth(index, roll) ?: geometry.depth(index, cardAtTopLine)
    }
    seconds = 0f
    arranging?.cancel()
    arranging = scope.launch {
      // Counted from now, not from the next frame, or cards already on their way would stand still for one.
      val start = AnimationUtils.currentAnimationTimeMillis() * 1_000_000L
      val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
      while (isArranging) {
        withFrameNanos { now -> seconds = if (scale > 0f) ((now - start) / 1e9f / scale).coerceIn(0f, ARRANGE_SECONDS) else ARRANGE_SECONDS }
      }
    }
  }

  fun grab(hand: Any) {
    if (isDragging || isNothingFound) return
    holder = hand
    moving?.cancel()
    travelSpeed = 0f
    isMoving = false
    if (isSearching) {
      raw = rollEdge.raw(roll)
      hasKnocked = false
      lastMoveMs = SystemClock.uptimeMillis()
      return
    }
    swipe = newSwipe()
    if (tapProgress < 1f) moveFrom(geometry.positionAt(scroll))
    raw = edge.raw(flow)
    grabbedAt = flow
    lastTicked = nearest(flow)
    // Swiping again before the last swipe has settled counts on from the card it was heading for.
    startCard = if (abs(flow - openCard) <= 1f) openCard else lastTicked
    lastMoveMs = SystemClock.uptimeMillis()
    if (spread > 0f) {
      calming?.cancel()
      calming = scope.launch { AnimationState(spread).animateTo(0f, spring(Spring.DampingRatioNoBouncy, SPREAD_RATE * SPREAD_RATE, 0.002f)) { spread = value } }
    }
  }

  fun dragBy(hand: Any, delta: Float) {
    if (holder !== hand) return
    val now = SystemClock.uptimeMillis()
    val cardsPerSecond = abs(delta) / perCard / ((now - lastMoveMs).coerceAtLeast(4L) / 1000f)
    lastMoveMs = now
    if (isSearching) {
      raw += delta / geometry.strip
      roll = rollEdge.drag(raw)
      if (roll > 1f && roll < (results?.last ?: 0f) - 1f) hasKnocked = false
      return
    }
    raw += delta / perCard
    flow = edge.drag(raw)
    // Caught while giving a little past its card, the two are apart. They meet again over the first bit of the drag.
    val goal = flow.coerceIn(0f, geometry.last)
    val step = abs(delta) / perCard
    val gap = goal - opened
    opened = if (abs(gap) <= step * 1.5f) goal else opened + sign(gap) * step * 1.5f

    val card = nearest(flow)
    if (card != lastTicked) {
      lastTicked = card
      haptics.segmentTick()
    }
    swipe.onMove(card, cardsPerSecond)
  }

  fun release(hand: Any, velocityPx: Float) {
    if (holder !== hand) return
    holder = null
    swipe.cancel()
    isFast.value = false
    val isHeldStill = SystemClock.uptimeMillis() - lastMoveMs > 80L
    results?.let {
      rollOn(if (isHeldStill) 0f else velocityPx / geometry.strip, it.last)
      return
    }
    val velocity = if (isHeldStill) 0f else (velocityPx / perCard).coerceIn(-60f, 60f)
    val target = WalletFling.landing(startCard, grabbedAt, flow, velocity, lastIndex)
    openCard = target

    val isNewEnd = edge.isNewEnd(target)
    val tick: () -> Unit = when {
      target == lastTicked -> ({})
      isNewEnd -> haptics::rowEnd
      else -> haptics::segmentTick
    }
    // The next card is there almost at once, so it is felt on letting go. One further off, or an end, is felt on arrival.
    val ticksLater = isNewEnd || abs(flow - target) > 1f
    if (!ticksLater) tick()
    fly(target, velocity, if (ticksLater) tick else ({}))
  }

  // Scrolls on after a flick and comes to rest on whole strips.
  private fun rollOn(velocity: Float, last: Float) {
    val target = WalletFling.rollLanding(roll, velocity, last)
    rollTarget = target
    val throwing = WalletFling.spring(target - roll, velocity)
    val isNewEnd = rollEdge.isNewEnd(target.toInt()) && last > 0f
    isMoving = true
    moving = scope.launch {
      AnimationState(roll, throwing.velocity, lastFrameTimeNanos = AnimationUtils.currentAnimationTimeMillis() * 1_000_000L)
        .animateTo(target, spring(throwing.damping, throwing.stiffness, 0.002f), sequentialAnimation = true) {
          roll = value
          travelSpeed = this.velocity * geometry.strip
          if (abs(target - value) < 0.05f && abs(this.velocity) < 0.7f) isMoving = false
        }
      travelSpeed = 0f
      if (isNewEnd) knock()
      isMoving = false
    }
  }

  /** Opens a card where it lies. Every card between it and the last open one moves as one block. */
  fun open(index: Int) {
    // A second finger may tap while the first still drags.
    if (isDragging || (index == openCard && !isSearching) || (isSearching && !canOpen(index))) return
    haptics.segmentTick()
    if (isSearching) return closeSearch(index)
    moving?.cancel()
    isMoving = false
    moveFrom(index.toFloat())
    openCard = index
  }

  // Puts the stack at [position] without anything on screen moving yet. What differs then shrinks away.
  private fun moveFrom(position: Float) {
    calming?.cancel()
    tapping?.cancel()
    val lifts = FloatArray(liftBefore.size, ::liftOf)
    val scrollNow = scroll
    lifts.copyInto(liftBefore)
    scrollBehind = scrollNow - geometry.scroll(position)
    tapProgress = 0f
    spread = 0f
    flow = position
    opened = position.coerceIn(0f, geometry.last)
    tapping = scope.launch { AnimationState(0f).animateTo(1f, spring(Spring.DampingRatioNoBouncy, OPEN_STIFFNESS, 0.0005f)) { tapProgress = value } }
  }

  private fun fly(target: Int, velocity: Float, onArrive: () -> Unit) {
    val goal = target.toFloat()
    val distance = goal - flow
    val throwing = WalletFling.spring(distance, velocity)
    val isRolling = WalletFling.isRoll(distance)
    val spreadBefore = spread
    val gapBefore = opened - flow.coerceIn(0f, geometry.last)
    var hasArrived = false
    var hasReached = distance == 0f
    moving?.cancel()
    calming?.cancel()
    isMoving = true
    moving = scope.launch {
      // An animation normally spends its first frame at its starting point. After a drag that is a visible hitch right as the
      // finger lifts, so this one counts from about when it lifted.
      AnimationState(flow, throwing.velocity, lastFrameTimeNanos = AnimationUtils.currentAnimationTimeMillis() * 1_000_000L)
        .animateTo(goal, spring(throwing.damping, throwing.stiffness, 0.002f), sequentialAnimation = true) {
          flow = value
          travelSpeed = this.velocity * geometry.strip
          val left = goal - value
          // Once the card is reached it stays open. What is left is the stack as a whole coming to rest.
          if (left * distance <= 0f) hasReached = true
          val seconds = (lastFrameTimeNanos - startTimeNanos) / 1e9f
          val turned = 1f - (1f + SPREAD_RATE * seconds) * exp(-SPREAD_RATE * seconds)
          val towards = if (hasReached) goal else value.coerceIn(0f, geometry.last)
          opened = (towards + gapBefore * (1f - turned)).coerceIn(0f, geometry.last)
          val wanted = if (isRolling) MOST_SPREAD * smoothstep((abs(left) - 0.3f) / 1.5f) else 0f
          spread = lerp(spreadBefore, wanted, turned)

          if (!hasArrived && abs(left) < 0.18f) {
            hasArrived = true
            onArrive()
          }
          // The last few pixels take a while. A touch then is a tap on a card, not a hand stopping the stack.
          if (abs(left) < 0.05f && abs(this.velocity) < 0.7f) isMoving = false
        }
      flow = goal
      travelSpeed = 0f
      isMoving = false
      // Stopped right on a card in the middle of a roll, the flight is over before the cards that shared it have closed.
      val spreadLeft = spread
      val gapLeft = opened - goal
      if (spreadLeft > 0.005f || abs(gapLeft) > 0.002f) {
        AnimationState(1f).animateTo(0f, spring(Spring.DampingRatioNoBouncy, SPREAD_RATE * SPREAD_RATE, 0.002f)) {
          spread = spreadLeft * value
          opened = goal + gapLeft * value
        }
      }
      opened = goal
      spread = 0f
    }
  }

  private fun smoothstep(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

  private companion object {
    const val MOST_SPREAD = 1.5f
    const val SPREAD_RATE = 22f
    const val ARRANGE_RATE = 16f
    const val ARRANGE_SECONDS = 0.7f
  }
}
