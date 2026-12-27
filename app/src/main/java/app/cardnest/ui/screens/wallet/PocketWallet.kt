package app.cardnest.ui.screens.wallet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.cardnest.R
import app.cardnest.ui.components.ControlInk
import app.cardnest.ui.components.card.CARD_ASPECT_RATIO
import app.cardnest.ui.components.card.CARD_CORNER_RADIUS
import app.cardnest.ui.components.card.CardBackFace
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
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

private const val FLIGHT_MS = 1150
private val DARK_SHADE = Color(0xFF05070B).copy(alpha = 0.5f)

/**
 * The Wallet before its first card: a blank card in a pocket, which is tapped or pulled out to add one. There is no form yet, so
 * pulling it out goes straight to the Wallet as it is with that card in it: the pocket sinks away and the search pill takes its place.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PocketWallet(look: String, onChangeCount: () -> Unit, onOpenStudio: () -> Unit, onSearch: () -> Unit, onAdded: () -> Unit, modifier: Modifier = Modifier) {
  val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
  val card = remember(look) { walletSampleCards(1, look).first() }
  val spec = remember(card) { CardPresets.resolve(card.appearance) }
  val room by rememberUpdatedState(remember(spec, isLight) { CardPresets.steadyAtmosphere(spec, isLight) })
  // In a light room a shadow is only a deeper tone of the room. Black would look like dirt.
  val shade = if (isLight) lerp(room.stageBottom, room.onStage, 0.6f).copy(alpha = 0.3f) else DARK_SHADE
  val atmosphere = rememberAnimatedAtmosphere(target = { room }, isFast = { false })
  // What the room turns to under the pull, taken from the card itself: its deepest tone in a light room, its sheen in a dark one.
  val duskColor = remember(spec, isLight) {
    val tones = listOf(spec.color0, spec.color1, spec.color2).sortedBy { it.luminance() }
    if (isLight) lerp(tones[0], Color.Black, 0.14f) else lerp(tones[1], tones[2], 0.2f).richer(1.6f)
  }
  val sheen = remember(spec) { lerp(listOf(spec.color0, spec.color1, spec.color2).maxBy { it.luminance() }, Color.White, 0.3f) }
  val haptics = rememberCardNestHaptics()
  val launchReveal = LocalLaunchReveal.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val pillBottom = restingBottom(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
  RoomSystemBars(atmosphere)

  val backdrop = rememberGraphicsLayer()

  BoxWithConstraints(
    modifier.fillMaxSize().drawBehind {
      backdrop.record { drawRoom(atmosphere, bloomCenter = 0.34f) }
      drawLayer(backdrop)
    },
  ) {
    val cardWidth = maxWidth - SIDE_MARGIN * 2
    val cardHeight = cardWidth / CARD_ASPECT_RATIO
    // On a narrow window the card is lower, and enough of it has to stay in the pocket.
    val cardInSight = minOf(CARD_IN_SIGHT, cardHeight - 40.dp)
    val screenWidth = maxWidth
    val pocketTop = maxHeight - POCKET_HEIGHT
    val currentOnAdded by rememberUpdatedState(onAdded)
    // How far up the Wallet's open card lies from where this one rests.
    val wayToWallet = remember(maxWidth, maxHeight, statusBar, pillBottom, density) {
      with(density) { (pocketTop - cardInSight).toPx() - walletGeometry(1, maxHeight, cardHeight, statusBar, pillBottom).openPlace }
    }
    val pull = remember(wayToWallet, cardHeight) { PocketPull(wayToWallet, (cardHeight - cardInSight).value, density.density, haptics, scope) { currentOnAdded() } }
    LaunchedEffect(pull) { pull.beckon() }
    DisposableEffect(pull) { onDispose { pull.stop() } }
    val pocketShift = { with(density) { pull.sunk.value * POCKET_HEIGHT.toPx() } }
    val screenHeight = with(density) { maxHeight.toPx() }

    // Comes in together with the pill it belongs to.
    PillVeil(
      backdrop = backdrop,
      atmosphere = atmosphere,
      isLight = isLight,
      bottom = { screenHeight },
      onEachFrame = {},
      modifier = Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = pull.pillUp.value.coerceIn(0f, 1f) },
    )

    // The light the card sets free: it builds up under the pull, bursts out with the card and rings once more as that lands.
    Spacer(
      Modifier.fillMaxSize().drawBehind {
        val center = Offset(size.width / 2f, (pocketTop - cardInSight + cardHeight / 2).toPx() - pull.rise)
        val light = atmosphere.lightMix.value
        // The room takes on the color of the card as it is pulled, which in a light room is also what makes the light show. The
        // wave of light from the landing card clears it away.
        val wave = pull.ring.value
        val front = (wave * 1.4f).coerceAtMost(1f)
        val cleared = (wave * 1.4f - 0.4f).coerceAtLeast(0f)
        if (pull.dusk > 0.004f && wave < 1f) {
          val near = if (wave > 0f) 0f else 0.45f
          drawRect(
            Brush.radialGradient(
              cleared to duskColor.copy(alpha = near * pull.dusk),
              front to duskColor.copy(alpha = lerp(0.45f, 0.95f, front) * pull.dusk),
              1f to duskColor.copy(alpha = 0.95f * pull.dusk),
              center = center,
              radius = size.height * 0.72f,
            ),
          )
        }
        val color = lerp(atmosphere.stageGlow.value, Color.White, lerp(0.62f, 0.94f, light))
        val strength = 1.17f
        drawGlow(color, center, size.width * (0.7f + 0.7f * pull.burst), pull.glow * strength)
        val waveIn = (wave / 0.18f).coerceAtMost(1f)
        drawGlow(color, center, size.width * (0.5f + 0.9f * wave), 0.7f * strength * light * (1f - wave) * waveIn)
        // A light room stays lit behind the wave. A dark one does not, so there the wave itself has to carry the light out.
        val crest = (1f - light) * waveIn * (1f - ((wave - 0.55f) / 0.45f).coerceIn(0f, 1f))
        if (crest > 0.004f) {
          drawRect(
            Brush.radialGradient(
              0f to sheen.copy(alpha = 0.5f * crest * (1f - wave)),
              (cleared + front) / 2f to sheen.copy(alpha = 0.42f * crest),
              front to sheen.copy(alpha = 0f),
              center = center,
              radius = size.height * 0.72f,
            ),
          )
        }
      },
    )

    Box(Modifier.fillMaxWidth().height(pocketTop - cardInSight).padding(top = statusBar + HEADER_HEIGHT, bottom = 16.dp), BiasAlignment(-1f, HEADLINE_BIAS)) {
      Column(Modifier.graphicsLayer { alpha = launchReveal() }.padding(horizontal = 24.dp)) {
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
      PocketCard(
        spec = spec,
        atmosphere = atmosphere,
        // Comes to rest flat and still, as the cards in the Wallet are.
        liveAmount = { (2f - 2f * pull.flight).coerceIn(0f, 1f) },
        turn = { pull.turn },
        modifier = Modifier
          .align(Alignment.TopCenter)
          .offset(y = cardHeight - cardInSight + REACH_ABOVE)
          .size(cardWidth, cardHeight)
          .graphicsLayer {
            translationY = -pull.rise
            // Shudders in the grip of the pocket's edge, so that is what it turns about.
            transformOrigin = if (pull.flight > 0f) TransformOrigin.Center else TransformOrigin(0.5f, (cardInSight.toPx() + pull.rise) / size.height)
            rotationZ = pull.shudder
            scaleX = pull.scale
            scaleY = pull.scale
          }
          .clickable(null, indication = null, enabled = !pull.isOut, onClickLabel = "Add card", role = Role.Button) { pull.takeOut() },
        overlay = {
          // The shade the pocket's edge casts on the card. Kept inside the card, so none of it falls on the room.
          Box(Modifier.matchParentSize().clip(RoundedCornerShape(CARD_CORNER_RADIUS))) {
            Spacer(
              Modifier
                .align(Alignment.TopCenter)
                .requiredSize(screenWidth, POCKET_HEIGHT)
                .graphicsLayer { translationY = cardInSight.toPx() + pull.rise - pull.lip + pocketShift() }
                .dropShadow(PocketShape, Shadow(radius = 14.dp, color = shade)),
            )
          }
        },
        back = { Box(Modifier.fillMaxSize().clearAndSetSemantics {}) { CardBackFace(card, revealCvv = false, revealPin = false, onToggleCvv = {}, onTogglePin = {}) } },
      ) {
        // Set like the name and the contactless mark of a real card, whose places these are.
        Row(
          Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp).height(19.dp).graphicsLayer { alpha = if (pull.isFilled) 0f else 1f },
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
        // Changes while only the back is in sight.
        Box(Modifier.fillMaxSize().clearAndSetSemantics {}.graphicsLayer { alpha = if (pull.isFilled) 1f else 0f }) { CardFrontFace(card, isMasked = true) }
      }

      Box(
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
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pillBottom + 16.dp).heightIn(min = 48.dp).roomControlColors(atmosphere) { heroBackdrop(atmosphere) },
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
      onSearch = { if (pull.isOut) onSearch() },
      onClose = {},
      onEnter = {},
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pillBottom).clearAndSetSemantics {}.focusProperties { onEnter = { if (!pull.isOut) cancelFocusChange() } }.focusGroup().graphicsLayer {
        translationY = (1f - pull.pillUp.value) * (PILL_HEIGHT + pillBottom + 24.dp).toPx()
      },
    )
    WalletHeader(0, atmosphere, onChangeCount, onOpenStudio, Modifier.padding(top = statusBar))
  }
}

/** Lifted out of the way by the card as it comes past, the lines nearest to it first. */
private fun Modifier.sweptAway(pull: PocketPull, order: Int) = graphicsLayer {
  val gone = ((pull.flight * FLIGHT_MS - 40f * order) / 300f).coerceIn(0f, 1f)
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

/**
 * Pulls the card out of the pocket's grip. The moment it is loose it flies: up and towards you, once around, and down into its
 * place in the Wallet as the card that was added.
 */
@Stable
private class PocketPull(private val wayToWallet: Float, depth: Float, private val dp: Float, private val haptics: CardNestHaptics, scope: CoroutineScope, private val onAdded: () -> Unit) {
  /** How far the card is above where it rests in the pocket. */
  var rise by mutableFloatStateOf(0f)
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

  /** From 0 to 1 over the whole flight. */
  var flight by mutableFloatStateOf(0f)
    private set

  var isOut by mutableStateOf(false)
    private set

  val burst get() = if (flight > 0f) 1f - (1f - flight) * (1f - flight) else 0f
  val isFilled by derivedStateOf { turn.y >= 180f }

  /** How far the pocket has sunk out of the screen. */
  val sunk = Animatable(0f)
  val pillUp = Animatable(0f)
  val ring = Animatable(0f)

  private val scope = CoroutineScope(scope.coroutineContext + Job(scope.coroutineContext.job))
  private val grip = PocketGrip(depth)
  private var motion: Job? = null
  private var lastTickAt = 0f
  private var isCaught = true
  private var isTouched = false
  private var shudderSpeed = 0f
  private var knockSide = 1f

  /** Ends all motion, as when the screen changes size and a new pocket takes over. */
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
    if (!isOut) grip.pull(-delta / dp)
  }

  fun release() {
    // Tapped while it is also dragged, the drag ends here, but the tap still has to take it all the way out.
    if (!isOut) grip.letGo()
  }

  /** A tap: the same pull, made for you. */
  fun takeOut() {
    if (isOut) return
    grab()
    isOut = true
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
          lip = grip.lip * dp
          if (!grip.isLoose) {
            rise = grip.rise * dp
            turn = Offset(LEAN * grip.load, 0f)
            glow = 0.3f * grip.load * grip.progress
            dusk = DUSK_BEFORE * grip.progress
            feel()
          } else if (!wasLoose) {
            fly()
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

  private fun fly() {
    isOut = true
    grip.letGo()
    haptics.breakaway()
    knock(1.1f)
    val from = rise
    val lean = turn.x
    val light = glow
    val darkness = dusk
    val push = grip.speed.coerceIn(SLOWEST, FASTEST) * dp * FLIGHT_MS / 1000f
    scope.launch {
      joinAll(
        launch {
          animate(0f, 1f, animationSpec = tween(FLIGHT_MS, easing = LinearEasing)) { t, _ ->
            flight = t
            val left = 1f - t
            val arc = sin(PI.toFloat() * t)
            rise = from + (wayToWallet - from) * (1f - left * left * left) + push * t * left * left * left + ARC * dp * arc
            scale = 1f + NEARER * sin(PI.toFloat() * t.pow(0.8f))
            val before = turn.y
            val spun = 360f * SPIN.transform(((t - 0.05f) / 0.87f).coerceIn(0f, 1f))
            turn = Offset(lean * left * left - 9f * arc, spun)
            glow = light * left + (t / 0.07f).coerceAtMost(1f) * left.pow(1.7f)
            dusk = lerp(darkness, 1f, (t / 0.1f).coerceAtMost(1f)) * lerp(1f, DUSK_AT_LANDING, ((t - 0.25f) / 0.75f).coerceIn(0f, 1f))
            if ((before < 90f && spun >= 90f) || (before < 270f && spun >= 270f)) haptics.segmentTick()
          }
          haptics.confirm()
          launch { ring.animateTo(1f, tween(760, easing = WAVE)) }
          // Gives a little under its own weight.
          animate(1f, 1f, -0.55f, spring(dampingRatio = 0.5f, stiffness = 520f)) { value, _ -> scale = value }
        },
        launch { sunk.animateTo(1.2f, tween(460, delayMillis = 70, easing = FastOutLinearInEasing)) },
        launch {
          delay(PILL_AFTER_MS)
          pillUp.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = 300f, visibilityThreshold = 0.001f))
        },
      )
      onAdded()
    }
  }

  private companion object {
    const val BECKON_FIRST_MS = 1500L
    const val BECKON_EVERY_MS = 5000L
    const val BECKON_REST_MS = 260L
    const val BECKON_TUG_MS = 420
    const val BECKON_TIMES = 3

    // How far the finger would move, in dp. Little enough for the card to slide back in.
    val BECKON_TUGS = listOf(16f, 25f)

    const val TAP_PULL = 560f
    const val TICK_EVERY = 4f
    const val DUSK_BEFORE = 0.6f
    const val DUSK_AT_LANDING = 0.6f

    // About 15 swings a second, gone after two or three.
    const val SHUDDER_RATE = 95f
    const val LEAN = 5f
    const val SLOWEST = 620f
    const val FASTEST = 900f
    const val ARC = 34f
    const val NEARER = 0.17f
    val WAVE = CubicBezierEasing(0.2f, 0.3f, 0.5f, 1f)
    val SPIN = CubicBezierEasing(0.32f, 0.2f, 0.3f, 1f)
    val PILL_AFTER_MS = FLIGHT_MS - 200L
  }
}
