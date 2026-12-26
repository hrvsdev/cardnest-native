package app.cardnest.ui.screens.wallet

import android.os.SystemClock
import android.view.animation.AnimationUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import app.cardnest.R
import app.cardnest.domain.model.CardRecord
import app.cardnest.ui.components.card.CARD_ASPECT_RATIO
import app.cardnest.ui.components.card.CARD_CORNER_RADIUS
import app.cardnest.ui.components.card.CardFrontFace
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.cardUnifiedFaceSurface
import app.cardnest.ui.components.card.rememberCardShaderState
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.motion.CardNestHaptics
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
import kotlinx.coroutines.launch

private val SIDE_MARGIN = 20.dp
private val HEADER_HEIGHT = 64.dp
private val DOCK_HEIGHT = 80.dp
private val DOCK_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val CONTACT_SHADE = Color(0xFF10131A).copy(alpha = 0.26f)
private val SAMPLE_COUNTS = listOf(10, 30, 3)
private const val OPEN_STIFFNESS = 260f
private val FROM_TOP = TransformOrigin(0.5f, 0f)

/** Temporary: the wallet stack with sample cards, for trying on the phone. Opens Card Studio from its header. */
@Composable
internal fun WalletLab(studio: @Composable () -> Unit) {
  var isStudioOpen by rememberSaveable { mutableStateOf(false) }
  var count by rememberSaveable { mutableIntStateOf(SAMPLE_COUNTS.first()) }
  var openCard by rememberSaveable { mutableIntStateOf(0) }

  if (isStudioOpen) {
    BackHandler { isStudioOpen = false }
    studio()
  } else {
    WalletLabScreen(
      count = count,
      openCard = openCard,
      onChangeCount = {
        count = SAMPLE_COUNTS[(SAMPLE_COUNTS.indexOf(count) + 1) % SAMPLE_COUNTS.size]
        openCard = 0
      },
      onOpenCard = { openCard = it },
      onOpenStudio = { isStudioOpen = true },
    )
  }
}

@Composable
private fun WalletLabScreen(count: Int, openCard: Int, onChangeCount: () -> Unit, onOpenCard: (Int) -> Unit, onOpenStudio: () -> Unit) {
  val cards = remember(count) { walletSampleCards(count) }
  val specs = remember(cards) { cards.map { CardPresets.resolve(it.appearance) } }
  val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
  val rooms = remember(specs, isLight) { specs.map { CardPresets.steadyAtmosphere(it, isLight) } }
  val density = LocalDensity.current
  val haptics = rememberCardNestHaptics()
  val launchReveal = LocalLaunchReveal.current
  val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val cardWidth = maxWidth - SIDE_MARGIN * 2
    val cardHeight = cardWidth / CARD_ASPECT_RATIO
    val geometry = remember(maxWidth, maxHeight, statusBar, navigationBar, density, count) {
      with(density) {
        WalletStackGeometry(
          count = count,
          cardHeight = cardHeight.toPx(),
          top = (statusBar + HEADER_HEIGHT).toPx(),
          dockTop = (maxHeight - navigationBar - DOCK_HEIGHT).toPx(),
          dp = density.density,
        )
      }
    }
    val scope = rememberCoroutineScope()
    val perCard = with(density) { WalletFling.FINGER_PER_CARD_DP.dp.toPx() }
    val stack = remember(geometry) { WalletStackState(geometry, openCard, perCard, density.density, haptics, scope) }
    val currentOnOpenCard by rememberUpdatedState(onOpenCard)
    LaunchedEffect(stack) { snapshotFlow { stack.openCard }.collect { currentOnOpenCard(it) } }

    val room by rememberUpdatedState { rooms[stack.openCard.coerceIn(rooms.indices)] }
    val atmosphere = rememberAnimatedAtmosphere(target = { room() }, isFast = { false })
    RoomSystemBars(atmosphere)

    // The header and the dock lie next to the stack, not in it, so a tap on them works while the stack still moves.
    Box(Modifier.fillMaxSize().drawBehind { drawRoom(atmosphere, bloomCenter = 0.34f) }) {
      Box(
        Modifier
          .fillMaxSize()
          .graphicsLayer { alpha = launchReveal() }
          .draggable(
            state = rememberDraggableState { stack.dragBy(it) },
            orientation = Orientation.Vertical,
            startDragImmediately = stack.isMoving,
            onDragStarted = { stack.grab() },
            onDragStopped = { velocity -> stack.release(velocity) },
          ),
      ) {
        // The only shadow on the room is the open card's. One around every card adds up to a dirty halo down both sides.
        Box(Modifier.align(Alignment.TopCenter).size(cardWidth, cardHeight).graphicsLayer { translationY = stack.openPlace() }) {
          PresetCardShadow(RoundedCornerShape(CARD_CORNER_RADIUS), { atmosphere.lightMix.value }, sizeFactor = 2f)
        }

        // Oldest first, so newer cards lie on top.
        for (index in cards.indices.reversed()) {
          key(cards[index].id) { StackedCard(cards[index], specs[index], cardWidth, cardHeight, index, stack, haze = { atmosphere.stageTop.value }) }
        }
      }

      WalletHeader(count, atmosphere, onChangeCount, onOpenStudio, Modifier.padding(top = statusBar))
      WalletDock(atmosphere, navigationBar, Modifier.align(Alignment.BottomCenter))
    }
  }
}

@Composable
private fun BoxScope.StackedCard(card: CardRecord, spec: CardSurfaceSpec, width: Dp, height: Dp, index: Int, stack: WalletStackState, haze: () -> Color) {
  val shape = RoundedCornerShape(CARD_CORNER_RADIUS)
  val shaderState = rememberCardShaderState(spec = spec, animateTime = { false }, morphTransitions = false)
  val face = Modifier.cardUnifiedFaceSurface(
    state = shaderState,
    tiltProvider = { Offset.Zero },
    cornerRadius = CARD_CORNER_RADIUS,
    driftAmountProvider = { 0f },
  )

  // A hidden card only works out that it is still hidden. Its layers read nothing that moves, so they are left alone.
  val isVisible by remember(stack, index) { derivedStateOf { stack.isVisible(index) } }

  Box(
    Modifier
      .align(Alignment.TopCenter)
      .size(width, height)
      .graphicsLayer {
        alpha = if (isVisible) 1f else 0f
        // Parked far away, or it would still take the taps of the cards it lies over.
        translationX = if (isVisible) 0f else -size.width * 20f
        if (!isVisible) return@graphicsLayer
        val scale = stack.scaleOf(index)
        translationY = stack.topOf(index)
        scaleX = scale
        scaleY = scale
        transformOrigin = FROM_TOP
      }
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
              val scale = stack.scaleOf(index)
              translationY = (stack.topOf(index - 1) - stack.topOf(index)) / scale
              scaleX = stack.scaleOf(index - 1) / scale
              transformOrigin = FROM_TOP
            }
            .dropShadow(shape, Shadow(radius = 7.dp, color = CONTACT_SHADE)),
        )
      }
    }
  }
}

@Composable
private fun WalletHeader(count: Int, atmosphere: AnimatedAtmosphere, onChangeCount: () -> Unit, onOpenStudio: () -> Unit, modifier: Modifier = Modifier) {
  Row(modifier.fillMaxWidth().height(HEADER_HEIGHT).padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    Text("Wallet", Modifier.weight(1f).roomInk { atmosphere.onStage.value }, style = MaterialTheme.typography.headlineSmall)
    for ((label, action) in listOf("$count cards" to onChangeCount, "Studio" to onOpenStudio)) {
      Text(
        text = label,
        modifier = Modifier.tactilePress(onClick = action).padding(12.dp).roomInk { atmosphere.onStageMuted.value },
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

// Cards slide down behind it, like into a pocket. Its buttons do nothing yet.
@Composable
private fun WalletDock(atmosphere: AnimatedAtmosphere, navigationBar: Dp, modifier: Modifier = Modifier) {
  Row(
    modifier
      .fillMaxWidth()
      .height(DOCK_HEIGHT + navigationBar)
      .clip(DOCK_SHAPE)
      .drawBehind { drawRect(atmosphere.dockSurface.value) }
      .pointerInput(Unit) { detectTapGestures {} }
      .padding(start = 16.dp, top = 14.dp, end = 16.dp),
    Arrangement.spacedBy(10.dp),
  ) {
    Row(
      Modifier
        .weight(1f)
        .height(52.dp)
        .tactilePress(pressedScale = 0.98f) {}
        .drawBehind { drawRoundRect(atmosphere.tonalContainer.value, cornerRadius = CornerRadius(size.height / 2f)) }
        .padding(horizontal = 18.dp),
      Arrangement.spacedBy(12.dp),
      Alignment.CenterVertically,
    ) {
      Icon(rememberIcon(R.drawable.ic_search), null, Modifier.size(20.dp).roomInk { atmosphere.onTonalContainer.value })
      Text("Search cards", Modifier.roomInk { atmosphere.onTonalContainer.value }, style = MaterialTheme.typography.bodyLarge)
    }

    Box(
      Modifier
        .size(64.dp, 52.dp)
        .tactilePress {}
        .drawBehind { drawRoundRect(atmosphere.activeContainer.value, cornerRadius = CornerRadius(size.height / 2f)) },
      Alignment.Center,
    ) {
      Icon(rememberIcon(R.drawable.ic_add), "Add card", Modifier.size(24.dp).roomInk { atmosphere.onActiveContainer.value })
    }
  }
}

@Composable
private fun RoomSystemBars(atmosphere: AnimatedAtmosphere) {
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
private class WalletStackState(private val geometry: WalletStackGeometry, initialCard: Int, private val perCard: Float, density: Float, private val haptics: CardNestHaptics, private val scope: CoroutineScope) {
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

  // On a slow drag the room follows along. On a quick one it waits for the card that is landed on.
  private var isDragging = false
  private val isFast = mutableStateOf(false)
  private var swipe = newSwipe()
  private val edge = EdgePull(geometry.last, perCard, geometry.strip, reachPx = 56f * density, tickPx = 6f * density, onEdge = haptics::rowEnd)

  private fun newSwipe() = SwipeSelection(scope, fastPresetsPerSec = 5f, isFast = isFast, isActive = { isDragging }, choose = { openCard = it })

  private fun nearest(at: Float) = at.coerceIn(0f, geometry.last).roundToInt()

  private fun liftOf(index: Int): Float = lerp(liftBefore[index], geometry.lift(index, opened, spread), tapProgress)

  private fun depthOf(index: Int) = geometry.depth(index, cardAtTopLine)

  /** Where the open card belongs. It stays put while cards pass through it, and gives with the stack. */
  fun openPlace() = geometry.openPlace + (flow - opened) * geometry.strip

  fun topOf(index: Int) = geometry.cardTop(index, scroll, liftOf(index), cardAtTopLine)

  fun scaleOf(index: Int) = geometry.scale(depthOf(index))

  fun hazeOf(index: Int) = geometry.haze(depthOf(index))

  fun isVisible(index: Int) = geometry.isVisible(index, scroll, liftOf(index), cardAtTopLine)

  fun grab() {
    moving?.cancel()
    isMoving = false
    isDragging = true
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

  fun dragBy(delta: Float) {
    val now = SystemClock.uptimeMillis()
    val cardsPerSecond = abs(delta) / perCard / ((now - lastMoveMs).coerceAtLeast(4L) / 1000f)
    lastMoveMs = now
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

  fun release(velocityPx: Float) {
    swipe.cancel()
    isDragging = false
    isFast.value = false
    val isHeldStill = SystemClock.uptimeMillis() - lastMoveMs > 80L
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

  /** Opens a card where it lies. Every card between it and the last open one moves as one block. */
  fun open(index: Int) {
    // A second finger may tap while the first still drags.
    if (index == openCard || isDragging) return
    haptics.segmentTick()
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
  }
}
