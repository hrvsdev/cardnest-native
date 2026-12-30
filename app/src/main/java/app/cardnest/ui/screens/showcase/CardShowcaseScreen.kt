package app.cardnest.ui.screens.showcase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import app.cardnest.R
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardShader
import app.cardnest.domain.model.CardType
import app.cardnest.ui.components.ControlInk
import app.cardnest.ui.components.card.CardColorRecipe
import app.cardnest.ui.components.card.CardPreset
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.CardSecrets
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.ColorHudState
import app.cardnest.ui.components.card.ColorValueHud
import app.cardnest.ui.components.card.MoodPadInstrument
import app.cardnest.ui.components.card.PaymentCard
import app.cardnest.ui.components.card.finishSpecimenSurface
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.motion.AnimatedMorphIcon
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.EdgePull
import app.cardnest.ui.motion.LocalLaunchReveal
import app.cardnest.ui.motion.MorphPolygonShape
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.motion.rememberTabArrival
import app.cardnest.ui.motion.rememberTiltOffset
import app.cardnest.ui.theme.CardFonts
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Longer than any tab takes to slide in.
private const val TAB_CHANGE_MS = 700L

private enum class StudioTab(val label: String, val stageHeight: Dp) {
  PRESETS("Presets", 166.dp),
  SHADER("Shader", 160.dp),
  FINISH("Finish", 160.dp),
  COLORS("Colors", 304.dp),
}

private val DEMO_NETWORKS = listOf(
  CardNetwork.VISA to "4532891033414821",
  CardNetwork.MASTERCARD to "5412751234129042",
  CardNetwork.RUPAY to "6521501234567890",
  CardNetwork.AMEX to "378282246318431",
  CardNetwork.DINERS to "36001234564821",
  CardNetwork.DISCOVER to "6011111111114821",
  CardNetwork.JCB to "3528123456784821",
  CardNetwork.UNIONPAY to "6221260012344821",
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CardShowcaseScreen(onLockNow: () -> Unit) {
  val haptics = rememberCardNestHaptics()
  val scope = rememberCoroutineScope()
  val initialPreset = remember { CardPresets.all.first() }

  var activePresetId by remember { mutableStateOf<String?>(initialPreset.id) }
  var activeShader by remember { mutableStateOf(initialPreset.shader) }
  var activeFinish by remember { mutableStateOf(initialPreset.finish) }
  var activeRecipe by remember { mutableStateOf(CardColorRecipe.fromColors(initialPreset.colors, initialPreset.shader)) }
  var activeSeed by remember { mutableFloatStateOf(initialPreset.seed) }
  var activeGrain by remember { mutableFloatStateOf(initialPreset.grain) }
  var activeTab by remember { mutableStateOf(StudioTab.PRESETS) }
  var snapToken by remember { mutableIntStateOf(0) }
  var isFlipped by remember { mutableStateOf(false) }
  var isMasked by remember { mutableStateOf(false) }
  val cardSecrets = remember { CardSecrets() }
  var networkIndex by remember { mutableIntStateOf(0) }
  var isNetworkTrayOpen by remember { mutableStateOf(false) }

  // Read live during drags so both the card shader and room atmosphere track the finger in real time.
  val liveDragColorsState = remember { mutableStateOf<List<Color>?>(null) }

  // The look from before the finger came down, with any edits, for a swipe that gets taken away.
  val lookBeforeGesture = remember { arrayOfNulls<EditedLook>(1) }

  val shuffleRotation = remember { Animatable(0f) }
  val shuffleTurns = remember { mutableIntStateOf(0) }
  val tiltState = rememberTiltOffset(enabled = true)
  val presetExpandProgress = remember { Animatable(0f) }
  val presetSpans = remember { StackedDeckMath.computeFamilySpans(CardPresets.deckOrder) }
  val activePresetIdx = remember(activePresetId) {
    CardPresets.deckOrder.indexOfFirst { it.id == activePresetId }.coerceAtLeast(0)
  }
  val activePresetFamilyIdx = remember(activePresetIdx, presetSpans) {
    StackedDeckMath.familyIndexForPreset(presetSpans, activePresetIdx)
  }
  val expandedPresetPagePos = remember { Animatable(activePresetFamilyIdx.toFloat()) }
  val presetStageBoundsHolder = remember { PresetStageBoundsHolder() }
  val stageDensity = LocalDensity.current
  val tabDeparture = remember(stageDensity) { TabDeparture(StudioTab.PRESETS, restHeight = { with(stageDensity) { activeTab.stageHeight.roundToPx() } }, reopen = { scope.launch { presetExpandProgress.animateTo(1f, TabDeparture.SPRING) } }) { presetExpandProgress.value } }
  presetStageBoundsHolder.isHeld = { tabDeparture.isUnderway }
  val isPresetGestureActive = remember { mutableStateOf(false) }
  // The default threshold ends a 0..1 spring 1% early, which showed as a jump of several dp when the hero landed.
  val expandSpring = remember { spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = 0.0002f) }
  val density = LocalDensity.current

  // Closing mid-swipe lets the nearest page finish its glide. Starting from rest keeps it from crossing into the next family,
  // which would change the hero's way home halfway.
  fun finishPageGlide() {
    val page = expandedPresetPagePos.value.roundToInt().coerceIn(0, presetSpans.lastIndex).toFloat()
    scope.launch { expandedPresetPagePos.animateTo(page, expandSpring, initialVelocity = 0f) }
  }

  val gridDrag = remember { GridDrag() }

  // [feltOpen] is what a drag has already ticked for, so the same step is not felt twice.
  fun settlePresetExpand(wantsExpanded: Boolean, velocityProgressPerSec: Float = 0f, feltOpen: Boolean = presetExpandProgress.value >= 0.5f) {
    // A drag can end after its tab was left. The grid must not open again over another tab.
    val expand = wantsExpanded && activeTab == StudioTab.PRESETS
    val target = if (expand) 1f else 0f
    if (expand != feltOpen) {
      if (expand) haptics.toggleOn() else haptics.toggleOff()
    }
    if (!expand) finishPageGlide()
    scope.launch {
      presetExpandProgress.animateTo(
        targetValue = target,
        animationSpec = expandSpring,
        initialVelocity = velocityProgressPerSec.coerceIn(-12f, 12f),
      )
    }
  }

  // The way the grid opens is settled while everything is at rest and then kept, so nothing switches halfway. A card showing its
  // back, or one from another family's page, has no matching thumbnail to meet, so those just get covered.
  var openMotion by remember { mutableStateOf(OpenMotion.SEAT) }
  val currentPresetFamilyIdx by rememberUpdatedState(activePresetFamilyIdx)
  LaunchedEffect(Unit) {
    snapshotFlow {
      val p = presetExpandProgress.value
      when {
        p > 0.0005f && p < 0.9995f -> null
        p < 0.5f && isFlipped -> OpenMotion.COVER
        p > 0.5f && expandedPresetPagePos.value.roundToInt() != currentPresetFamilyIdx -> OpenMotion.COVER
        else -> OpenMotion.SEAT
      }
    }.collect { if (it != null) openMotion = it }
  }

  // Discrete threshold states (derivedStateOf) keep drag frames from recomposing CardShowcaseScreen root!
  val isCatalogOpening by remember { derivedStateOf { activeTab == StudioTab.PRESETS && presetExpandProgress.value > 0.02f } }
  // They come out from under the card in their own time once it is nearly back, as the last of the way takes it no time at all.
  val hasRoomForActions by remember { derivedStateOf { presetExpandProgress.value < 0.2f } }
  val actionsShown = animateFloatAsState(if (hasRoomForActions) 1f else 0f, if (hasRoomForActions) tween(420, easing = LinearOutSlowInEasing) else tween(140), label = "actionsShown")
  val canShowNetworkTray by remember { derivedStateOf { activeTab != StudioTab.COLORS && presetExpandProgress.value < 0.08f } }

  LaunchedEffect(isCatalogOpening) {
    if (isCatalogOpening) {
      isNetworkTrayOpen = false
      // Turn the card back only once the dock hides it, so opening the grid does not also spin the hero.
      snapshotFlow { presetExpandProgress.value > 0.985f }.first { it }
      isFlipped = false
    }
  }

  // Leaving Presets carries an open gallery away. Coming back finds it closed, or opening again if it could still be seen.
  LaunchedEffect(activeTab) {
    if (activeTab == StudioTab.PRESETS && tabDeparture.isUnderway) return@LaunchedEffect
    if (tabDeparture.isUnderway || (activeTab != StudioTab.PRESETS && presetExpandProgress.value > TabDeparture.LEAST)) {
      finishPageGlide()
      scope.launch { presetExpandProgress.animateTo(0f, TabDeparture.SPRING) }
    } else if (presetExpandProgress.value > 0f) {
      presetExpandProgress.animateTo(0f, expandSpring)
    }
  }

  PresetGridBackHandler(isEnabled = { activeTab == StudioTab.PRESETS && presetExpandProgress.value > 0.05f }) { progressFlow ->
    val startProgress = presetExpandProgress.value
    finishPageGlide()
    try {
      progressFlow.collect { event ->
        presetExpandProgress.snapTo((startProgress * (1f - event.progress * 0.85f)).coerceIn(0f, 1f))
      }
      haptics.toggleOff()
      presetExpandProgress.animateTo(0f, expandSpring)
    } catch (_: CancellationException) {
      presetExpandProgress.animateTo(1f, expandSpring)
    }
  }

  val activeColors = remember(activeRecipe) { activeRecipe.evaluateColors() }
  val isPresetEdited = remember(activePresetId, activeShader, activeFinish, activeSeed, activeRecipe) {
    val preset = activePresetId?.let { CardPresets.byId(it) } ?: return@remember false
    !activeRecipe.isAtOrigin || activeShader != preset.shader || activeFinish != preset.finish || abs(activeSeed - preset.seed) > 0.01f
  }
  // Read by the title alone, so a new name does not rebuild the bar around it.
  val lookName = {
    val preset = activePresetId?.let { CardPresets.byId(it) }
    LookName(
      preset = preset?.name ?: "Custom Look",
      change = if (preset == null || !isPresetEdited) "" else if (!activeRecipe.isAtOrigin) " · Tinted" else " · Remix",
      shader = activeShader.label(),
      finish = "  ·  ${activeFinish.label()}",
    )
  }

  val activeAppearance = remember(activeShader, activeFinish, activeColors, activeSeed, activeGrain) {
    CardAppearance.Custom(
      shader = activeShader,
      finish = activeFinish,
      colors = activeColors,
      seed = activeSeed,
      grain = activeGrain,
    )
  }

  val surfaceSpec = remember(activeAppearance) { CardPresets.resolve(activeAppearance) }
  // The selected thumbnail and grid card show the live look, edits included, so they always match the hero.
  val selectedCardSpec = remember(isPresetEdited, activePresetId, surfaceSpec) {
    if (isPresetEdited) surfaceSpec else activePresetId?.let { CardPresets.byId(it) }?.let { CardPresets.fromPreset(it) } ?: surfaceSpec
  }
  // Worked out and followed outside composition: a color drag changes it on every frame. It reads the choices themselves, not
  // surfaceSpec, which is a frame behind when a drag is let go and would pull the room back for that frame.
  val targetAtmosphere = remember {
    derivedStateOf { CardPresets.atmosphereForColors(liveDragColorsState.value ?: activeRecipe.evaluateComposeColors(), activeFinish) }
  }
  val atmosphere = rememberAnimatedAtmosphere(target = { targetAtmosphere.value }, isFast = { liveDragColorsState.value != null })

  // A drag can cross between light and dark before it is let go, and the text has to switch together with the room.
  val isTargetLight by remember { derivedStateOf { targetAtmosphere.value.isLight } }
  val heroSpec = remember(surfaceSpec, isTargetLight) {
    if (surfaceSpec.useDarkInk == isTargetLight) surfaceSpec else surfaceSpec.copy(useDarkInk = isTargetLight)
  }
  val (network, number) = DEMO_NETWORKS[networkIndex]
  val view = LocalView.current

  val shuffleSpinSpec = CardNestMotion.defaultSpatial<Float>()
  val handleShuffle = {
    haptics.segmentTick()
    val next = activeSeed + 0.85f
    // A plain metal starts well inside the range where a new seed turns its light, or the first remix would hardly show.
    activeSeed = if (activeShader == CardShader.METALLIC) next.coerceAtLeast(1.55f) else next
    // Counted from where the last turn was going, so quick taps leave the icon upright.
    shuffleTurns.intValue++
    scope.launch { shuffleRotation.animateTo(shuffleTurns.intValue * 180f, shuffleSpinSpec) }
  }

  // System icons change with the room, not ahead of it.
  val isRoomLight by remember(atmosphere) { derivedStateOf { atmosphere.lightMix.value > 0.5f } }
  DisposableEffect(view, isRoomLight) {
    val window = view.context.findActivity()?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    val previousLightStatus = controller?.isAppearanceLightStatusBars
    val previousLightNav = controller?.isAppearanceLightNavigationBars

    controller?.isAppearanceLightStatusBars = isRoomLight
    controller?.isAppearanceLightNavigationBars = isRoomLight

    onDispose {
      if (previousLightStatus != null) {
        controller.isAppearanceLightStatusBars = previousLightStatus
      }

      if (previousLightNav != null) {
        controller.isAppearanceLightNavigationBars = previousLightNav
      }
    }
  }

  // Always the same card, whatever it looks like, so a new look does not lay its text out again. Its look is passed separately.
  val demoCard = remember(network, number) {
    CardRecord(
      id = "showcase",
      number = number,
      expiryMonth = 9,
      expiryYear = 2029,
      cardholderName = "Harsh Vyas",
      network = network,
      cvv = if (network == CardNetwork.AMEX) "8421" else "492",
      pin = "4821",
      issuer = if (network == CardNetwork.AMEX) "Amex" else "HDFC",
      nickname = if (network == CardNetwork.AMEX) "Platinum" else "Millennia",
      type = CardType.CREDIT,
      appearance = CardAppearance.Custom(shader = initialPreset.shader, finish = initialPreset.finish, colors = initialPreset.colors, seed = initialPreset.seed, grain = initialPreset.grain),
      createdAt = 0L,
      modifiedAt = 0L,
    )
  }

  val backgroundModifier = Modifier
    .fillMaxSize()
    .drawBehind {
      drawRoom(atmosphere, bloomCenter = 0.34f - 0.24f * presetExpandProgress.value.coerceIn(0f, 1f))
    }

  val networkTrayExpanded = isNetworkTrayOpen && canShowNetworkTray && !isFlipped

  // Followed while measuring only: read here, they rebuilt the whole screen on every frame of a tab change.
  val baseTabHeight = animateDpAsState(
    targetValue = activeTab.stageHeight,
    animationSpec = tabSpring(),
    label = "dockStageBaseHeight",
  )
  val dockTopContentPad = animateDpAsState(
    targetValue = if (activeTab == StudioTab.PRESETS) 25.dp else 14.dp,
    animationSpec = tabSpring(),
    label = "dockTopContentPad",
  )
  var modeBarHeightPx by remember { mutableIntStateOf(with(density) { 48.dp.roundToPx() }) }
  val colorHud = remember { ColorHudState() }
  var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
  val heroFlipAngle = remember { Animatable(if (isFlipped) 180f else 0f) }
  var heroRestBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

  val tabChangedAt = remember { longArrayOf(0L) }
  LaunchedEffect(activeTab) { tabChangedAt[0] = SystemClock.uptimeMillis() }

  val launchReveal = LocalLaunchReveal.current

  // Building and compiling ahead of time happens only while nothing on screen moves.
  val isAtRest = {
    launchReveal() >= 0.999f &&
      !isPresetGestureActive.value &&
      liveDragColorsState.value == null &&
      !presetExpandProgress.isRunning &&
      !expandedPresetPagePos.isRunning &&
      !presetStageBoundsHolder.isGliding() &&
      !heroFlipAngle.isRunning &&
      !shuffleRotation.isRunning &&
      SystemClock.uptimeMillis() - tabChangedAt[0] > TAB_CHANGE_MS &&
      atmosphere.isSettled
  }

  ShaderWarmUp(surfaceSpec, isAtRest)
  BoxWithConstraints(backgroundModifier.statusBarsPadding()) {
    val expandedStageHeight = (maxHeight - 256.dp).coerceIn(430.dp, 586.dp)
    val expandDragRangePx = with(density) { (expandedStageHeight - 166.dp).toPx().coerceAtLeast(200f) }
    val densityScale = density.density
    val layoutDirection = LocalLayoutDirection.current
    val dirSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
    // On its side, the phone can have its navigation buttons next to the dock.
    val sideInsets = WindowInsets.navigationBars.asPaddingValues().let { it.calculateLeftPadding(layoutDirection) + it.calculateRightPadding(layoutDirection) }
    val heroSlotIdx = activePresetIdx - presetSpans[activePresetFamilyIdx].startIdx
    val gridGeometry = remember(maxWidth, sideInsets, expandedStageHeight) {
      ExpandedGridGeometry.compute(
        stageWidthDp = (maxWidth - sideInsets).value.coerceAtLeast(320f),
        expandedUpperHeightDp = (expandedStageHeight.value - StackedDeckMath.STAGE_RAIL_AND_CHROME_DP).coerceAtLeast(340f),
      )
    }
    fun heroPose(p: Float): HandoverPose? {
      if (openMotion == OpenMotion.COVER || heroRestBoundsInRoot.width <= 1f || !presetStageBoundsHolder.hasBounds) return null
      val slot = presetStageBoundsHolder.slotPose(gridGeometry, heroSlotIdx, densityScale, dirSign, pagesAway = activePresetFamilyIdx - expandedPresetPagePos.value)
      return presetStageBoundsHolder.heroPose(openMotion, slot, densityScale, p)
    }

    Box(
      Modifier
        .fillMaxSize()
        .onGloballyPositioned { overlayOriginInRoot = it.positionInRoot() },
    ) {
      // The hero's shadow, on the room itself: under the buttons, and still while the card tilts.
      HeroRoomShadow(
        spec = surfaceSpec,
        restBounds = { heroRestBoundsInRoot.translate(-overlayOriginInRoot.x, -overlayOriginInRoot.y) },
        flipDegrees = { heroFlipAngle.value },
        heroOffset = {
          val pose = presetExpandProgress.value.coerceIn(0f, 1f).let { p -> if (p > 0.0005f) heroPose(p) else null }
          if (pose == null) null else HandoverPose(pose.centerX - heroRestBoundsInRoot.center.x, pose.centerY - heroRestBoundsInRoot.center.y, pose.width / heroRestBoundsInRoot.width)
        },
        amount = { atmosphere.lightMix.value.coerceIn(0f, 1f) * (1f - OpeningMath.ramp(0f, 0.30f, presetExpandProgress.value)) * launchReveal().coerceIn(0f, 1f) },
      )

      // Layer 0: Top bar + resting hero layout slot + hero actions (completely stationary during Presets expand so hero never jitters).
      Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
        Box(
          Modifier.graphicsLayer {
            val r = launchReveal().coerceIn(0f, 1f)
            alpha = (r * 1.35f).coerceIn(0f, 1f)
            translationY = -8.dp.toPx() * (1f - r)
          },
        ) {
          StudioTopBar(
            lookName = lookName,
            networkLabel = network.displayName,
            isNetworkTrayOpen = networkTrayExpanded,
            showNetworkToggle = canShowNetworkTray,
            showCompactRemix = activeTab == StudioTab.COLORS,
            isAtRest = isAtRest,
            shuffleRotationProvider = { shuffleRotation.value },
            atmosphere = atmosphere,
            onLockNow = {
              haptics.confirm()
              onLockNow()
            },
            onShuffle = { handleShuffle() },
            onToggleNetworkTray = {
              if (isFlipped || !isNetworkTrayOpen) haptics.toggleOn() else haptics.toggleOff()
              if (isFlipped) {
                isFlipped = false
                isNetworkTrayOpen = true
              } else {
                isNetworkTrayOpen = !isNetworkTrayOpen
              }
            },
          )
        }

        Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
          // The hero's footprint. The card itself is drawn above the actions and below the dock.
          Box(
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp)
              .aspectRatio(1.586f)
              .onGloballyPositioned {
                heroRestBoundsInRoot = it.boundsInRoot()
                presetStageBoundsHolder.heroRest = HandoverPose(heroRestBoundsInRoot.center.x, heroRestBoundsInRoot.center.y, heroRestBoundsInRoot.width)
              },
          )

          KeptVisibility(
            visible = activeTab != StudioTab.COLORS,
            isAtRest = isAtRest,
            buildDelayMs = 0L,
            modifier = Modifier.graphicsLayer {
              val p = presetExpandProgress.value.coerceIn(0f, 1f)
              val r = launchReveal().coerceIn(0f, 1f)
              val shown = actionsShown.value
              alpha = shown * (1f - (p / 0.4f).coerceIn(0f, 1f)) * (r * 1.35f).coerceIn(0f, 1f)
              translationY = -22.dp.toPx() * (1f - shown) + 10.dp.toPx() * (1f - r)
              scaleX = 0.92f + 0.08f * shown
              scaleY = scaleX
              transformOrigin = TransformOrigin(0.5f, 0f)
            },
          ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
              Spacer(Modifier.height(18.dp))

              HeroActionCluster(
                isMasked = if (isFlipped) !cardSecrets.isAnyShown else isMasked,
                isFlipped = isFlipped,
                shuffleRotationProvider = { shuffleRotation.value },
                atmosphere = atmosphere,
                onToggleMask = {
                  // It covers what is on the side being shown: the number in front, the security codes behind.
                  // With one code showing it hides that one, rather than showing the other as well.
                  val hides = if (isFlipped) cardSecrets.isAnyShown else !isMasked
                  if (hides) haptics.toggleOff() else haptics.toggleOn()
                  if (isFlipped) cardSecrets.showBoth(!hides) else isMasked = hides
                },
                onToggleFlip = {
                  haptics.threshold()
                  isFlipped = !isFlipped
                },
                onShuffle = { handleShuffle() },
              )

              KeptVisibility(isNetworkTrayOpen && !isFlipped, isAtRest, buildDelayMs = 2_200L) {
                Column(Modifier.fillMaxWidth()) {
                  Spacer(Modifier.height(14.dp))

                  NetworkPickerRail(
                    selectedIndex = networkIndex,
                    isOpen = isNetworkTrayOpen && !isFlipped && activeTab != StudioTab.COLORS,
                    atmosphere = atmosphere,
                    onSelect = { index ->
                      haptics.segmentTick()
                      networkIndex = index
                    },
                  )
                }
              }
            }
          }
        }

        // Reserves compact dock height cleanly so Layer 0 never shifts when StudioDock expands upward over it.
        Spacer(
          Modifier.fillMaxWidth().navigationBarsPadding().layout { measurable, constraints ->
            val height = modeBarHeightPx + (dockTopContentPad.value + 14.dp + baseTabHeight.value + 14.dp).roundToPx()
            val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
          },
        )
      }

      // Layer 1: Bottom-anchored StudioDock that expands smoothly upward to reveal full-height 2x4 family pages.
      Box(
        Modifier
          .align(Alignment.BottomCenter)
          .zIndex(1f)
          .graphicsLayer {
            val r = launchReveal().coerceIn(0f, 1f)
            alpha = (r * 1.35f).coerceIn(0f, 1f)
            translationY = 18.dp.toPx() * (1f - r)
          },
      ) {
        StudioDock(
          demoCard = demoCard,
          isMasked = isMasked,
          activeTab = activeTab,
          activePresetId = activePresetId,
          selectedCardSpec = selectedCardSpec,
          isPresetEdited = isPresetEdited,
          presetExpandProgressProvider = { presetExpandProgress.value },
          baseTabHeight = { baseTabHeight.value },
          topContentPad = { dockTopContentPad.value },
          stageWidth = this@BoxWithConstraints.maxWidth - sideInsets,
          isAtRest = isAtRest,
          tabDeparture = tabDeparture,
          expandedPresetStageHeight = expandedStageHeight,
          expandedPresetPagePos = expandedPresetPagePos,
          presetStageBoundsHolder = presetStageBoundsHolder,
          openMotionProvider = { openMotion },
          activeShader = activeShader,
          activeFinish = activeFinish,
          activeRecipe = activeRecipe,
          activeSeed = activeSeed,
          surfaceSpec = surfaceSpec,
          tiltProvider = { tiltState.value },
          colorHud = colorHud,
          atmosphere = atmosphere,
          haptics = haptics,
          onModeBarHeightChange = { h -> if (h > 0 && h != modeBarHeightPx) modeBarHeightPx = h },
          onGestureActiveChange = { active ->
            isPresetGestureActive.value = active
            if (active) lookBeforeGesture[0] = EditedLook(activePresetId, activeShader, activeFinish, activeRecipe, activeSeed, activeGrain)
          },
          onExpandDragDeltaPx = { dyPx ->
            // Begins with the first move, so a grid caught on its way is taken from where it is and where it was going.
            if (!gridDrag.isRunning) gridDrag.start(presetExpandProgress.value, isHeadingOpen = presetExpandProgress.targetValue >= 0.5f)
            val willFlip = gridDrag.moveBy(-dyPx / expandDragRangePx)
            val next = gridDrag.progress
            scope.launch { presetExpandProgress.snapTo(next) }
            if (willFlip) {
              if (gridDrag.wouldOpen) haptics.toggleOn() else haptics.toggleOff()
            }
          },
          onExpandDragCancel = { wasExpanded ->
            // Taken away halfway: on to wherever the grid was going before the finger caught it.
            val goesOpen = if (gridDrag.isRunning) gridDrag.wasHeadingOpen else wasExpanded
            val feltOpen = if (gridDrag.isRunning) gridDrag.wouldOpen else wasExpanded
            gridDrag.end()
            settlePresetExpand(goesOpen, feltOpen = feltOpen)
          },
          onExpandDragEndPx = { vyPxPerSec ->
            val velocityProgress = -vyPxPerSec / expandDragRangePx
            val shouldExpand = when {
              velocityProgress > 1.25f -> true
              velocityProgress < -1.25f -> false
              else -> gridDrag.wouldOpen
            }
            gridDrag.end()
            settlePresetExpand(shouldExpand, velocityProgress, gridDrag.wouldOpen)
          },
          onTogglePresetExpand = {
            settlePresetExpand(presetExpandProgress.value < 0.5f)
          },
          onCollapsePresetExpand = {
            settlePresetExpand(false)
          },
          onSelectTab = {
            haptics.segmentTick()
            liveDragColorsState.value = null
            activeTab = it
          },
          onSelectPreset = { preset ->
            liveDragColorsState.value = null
            if (presetExpandProgress.value > 0.5f && preset.id != activePresetId) {
              // Snap hidden Hero uniforms immediately so collapse lifts the exact selected card with zero morph lag.
              snapToken++
            }
            activePresetId = preset.id
            activeShader = preset.shader
            activeFinish = preset.finish
            activeRecipe = CardColorRecipe.fromColors(preset.colors, preset.shader, fallbackHue = activeRecipe.coordinates.hue)
            activeSeed = preset.seed
            activeGrain = preset.grain
          },
          onRestoreLook = {
            lookBeforeGesture[0]?.let { look ->
              liveDragColorsState.value = null
              activePresetId = look.presetId
              activeShader = look.shader
              activeFinish = look.finish
              activeRecipe = look.recipe
              activeSeed = look.seed
              activeGrain = look.grain
            }
          },
          onResetPreset = {
            val preset = activePresetId?.let { CardPresets.byId(it) } ?: return@StudioDock
            liveDragColorsState.value = null
            activeShader = preset.shader
            activeFinish = preset.finish
            activeRecipe = CardColorRecipe.fromColors(preset.colors, preset.shader, fallbackHue = activeRecipe.coordinates.hue)
            activeSeed = preset.seed
            activeGrain = preset.grain
          },
          onSelectShader = { shader ->
            if (shader != activeShader) {
              liveDragColorsState.value = null
              activeShader = shader
              activeRecipe = activeRecipe.withShader(shader)
            }
          },
          onSelectFinish = { finish ->
            if (finish != activeFinish) {
              liveDragColorsState.value = null
              activeFinish = finish
            }
          },
          onLiveRecipeChange = { liveRecipe ->
            liveDragColorsState.value = liveRecipe.evaluateComposeColors()
          },
          onCommitRecipe = { committed, fromDrag ->
            if (fromDrag) snapToken++
            activeRecipe = committed
            liveDragColorsState.value = null
          },
          onCancelGesture = {
            liveDragColorsState.value = null
          },
        )
      }

      // Layer 0.5 or 2: the hero, under the dock when the dock covers it and above when it goes into the grid.
      Box(
        Modifier
          .zIndex(if (openMotion == OpenMotion.COVER) 0.5f else 2f)
          .layout { measurable, constraints ->
            val restW = heroRestBoundsInRoot.width.roundToInt().takeIf { it > 0 } ?: (constraints.maxWidth - 40.dp.roundToPx()).coerceAtLeast(1)
            val restH = heroRestBoundsInRoot.height.roundToInt().takeIf { it > 0 } ?: (restW / 1.586f).roundToInt().coerceAtLeast(1)
            val placeable = measurable.measure(constraints.copy(minWidth = restW, maxWidth = restW, minHeight = restH, maxHeight = restH))
            val placeX = if (heroRestBoundsInRoot.width > 0f) (heroRestBoundsInRoot.left - overlayOriginInRoot.x).roundToInt() else 20.dp.roundToPx()
            val placeY = if (heroRestBoundsInRoot.height > 0f) (heroRestBoundsInRoot.top - overlayOriginInRoot.y).roundToInt() else 0
            layout(constraints.maxWidth, constraints.maxHeight) {
              placeable.placeWithLayer(placeX, placeY) {
                val p = presetExpandProgress.value.coerceIn(0f, 1f)
                val r = launchReveal().coerceIn(0f, 1f)
                val pose = if (p > 0.0005f) heroPose(p) else null
                val revealScale = 0.945f + 0.055f * r
                if (pose == null) {
                  scaleX = StackedDeckMath.coveredHeroScale(p) * revealScale
                } else {
                  translationX = pose.centerX - heroRestBoundsInRoot.center.x
                  translationY = pose.centerY - heroRestBoundsInRoot.center.y
                  scaleX = (pose.width / heroRestBoundsInRoot.width) * revealScale
                }
                scaleY = scaleX
                alpha = OpeningMath.heroAlpha(openMotion, p, tabDeparture.isUnderway) * (r * 1.3f).coerceIn(0f, 1f)
              }
            }
          },
      ) {
        PresetCardShadow(RoundedCornerShape(22.dp), { atmosphere.lightMix.value }, sizeFactor = 2f) {
          OpeningMath.heroDockShadow(openMotion, presetExpandProgress.value.coerceIn(0f, 1f), tabDeparture.isUnderway)
        }

        PaymentCard(
          card = demoCard,
          isMasked = isMasked,
          isFlipped = isFlipped,
          secrets = cardSecrets,
          flipAngle = heroFlipAngle,
          surfaceSpec = heroSpec,
          tiltProvider = { tiltState.value },
          liveColorsProvider = { liveDragColorsState.value },
          snapToken = snapToken,
          animateSurface = { !isPresetGestureActive.value && !isCatalogOpening && activeShader != CardShader.METALLIC },
          isCoveredProvider = { presetExpandProgress.value >= 0.9995f && !tabDeparture.isUnderway },
          pxScaleProvider = {
            val p = presetExpandProgress.value.coerceIn(0f, 1f)
            (if (p > 0.0005f) heroPose(p) else null)?.let { it.width / heroRestBoundsInRoot.width } ?: 1f
          },
          dockProgressProvider = { OpeningMath.dockAmount(openMotion, presetExpandProgress.value.coerceIn(0f, 1f)) },
          dockTiltProvider = { StackedDeckMath.cardTilt(tiltState.value, heroSlotIdx, focusProx = 1f, p = presetExpandProgress.value.coerceIn(0f, 1f), onVisiblePage = true) },
          onFlipToggle = if (isCatalogOpening) null else {
            { isFlipped = !isFlipped }
          },
        )
      }

      ColorValueHud(
        state = colorHud,
        isPanelOpen = { activeTab == StudioTab.COLORS },
        overlayOriginInRoot = { overlayOriginInRoot },
        containerColor = { atmosphere.activeContainer.value },
        contentColor = { atmosphere.onActiveContainer.value },
        modifier = Modifier.zIndex(3f),
      )

    }
  }
}

/** One finger pulling the preset grid open or closed. A third of the way counts, whichever way it is going. */
internal class GridDrag {
  private var openLine = 0f
  private var closeLine = 0f
  var isRunning = false
    private set
  var wasHeadingOpen = false
    private set
  var progress = 0f
    private set
  var wouldOpen = false
    private set

  fun start(from: Float, isHeadingOpen: Boolean) {
    isRunning = true
    progress = from
    wouldOpen = isHeadingOpen
    wasHeadingOpen = isHeadingOpen
    // A grid caught halfway still needs a clear pull before it changes its mind.
    val line = if (isHeadingOpen) (from - CLEAR_PULL).coerceIn(0.01f, 1f - COMMIT_SHARE) else (from + CLEAR_PULL).coerceIn(COMMIT_SHARE, 0.99f)
    openLine = if (isHeadingOpen) line + STEADY else line
    closeLine = if (isHeadingOpen) line else line - STEADY
  }

  /** True when letting go now would end differently than a moment ago. */
  fun moveBy(delta: Float): Boolean {
    progress = (progress + delta).coerceIn(0f, 1f)
    // Two lines a little apart, so a finger resting on one does not tick back and forth.
    val opens = if (wouldOpen) progress > closeLine else progress >= openLine
    if (opens == wouldOpen) return false
    wouldOpen = opens
    return true
  }

  fun end() {
    isRunning = false
  }

  private companion object {
    const val COMMIT_SHARE = 0.35f
    const val CLEAR_PULL = 0.1f
    const val STEADY = 0.04f
  }
}

// On its own, so that switching it on mid-gesture does not rebuild the screen.
@Composable
internal fun PresetGridBackHandler(isEnabled: () -> Boolean, onBack: suspend (Flow<BackEventCompat>) -> Unit) {
  val enabled by remember { derivedStateOf { isEnabled() } }
  PredictiveBackHandler(enabled = enabled, onBack = onBack)
}

// Just enough shade to lift a light card off the room. Its reach stays inside the gap above the buttons, so they are never
// shaded. Dark rooms have none: there it only looks like dirt.
@Composable
private fun HeroRoomShadow(spec: CardSurfaceSpec, restBounds: () -> Rect, flipDegrees: () -> Float, heroOffset: () -> HandoverPose?, amount: () -> Float) {
  val shade = remember(spec) { lerp(lerp(lerp(spec.color0, spec.color1, 0.5f), spec.color2, 0.33f), Color(0xFF2B2018), 0.62f) }
  val currentShade by rememberUpdatedState(shade)
  val blurred = rememberGraphicsLayer()

  Spacer(
    Modifier
      .layout { measurable, constraints ->
        val rest = restBounds()
        val placeable = measurable.measure(Constraints.fixed(rest.width.roundToInt(), rest.height.roundToInt()))
        layout(constraints.maxWidth, constraints.maxHeight) {
          placeable.placeWithLayer(rest.left.roundToInt(), rest.top.roundToInt()) {
            val facing = abs(cos(flipDegrees() * (PI.toFloat() / 180f)))
            // An offscreen layer would clip the blur at the card's edge.
            compositingStrategy = CompositingStrategy.ModulateAlpha
            // The far side of a turning card shrinks with distance. The shade pulls in with it and thins out, or it would show
            // beside the card as a gray slab.
            val turn = 1f - facing * facing
            val offset = heroOffset()
            val size = offset?.width ?: 1f
            translationX = offset?.centerX ?: 0f
            translationY = offset?.centerY ?: 0f
            scaleX = size * (facing * (1f - 0.24f * turn)).coerceAtLeast(0.02f)
            scaleY = size * (1f - 0.13f * turn)
            alpha = amount() * (0.10f + 0.90f * facing * facing * facing)
          }
        }
      }
      // Blurred once and then only tinted. Blurring it again for every new card color took longer than a whole frame.
      .drawWithContent {
        val room = 32.dp.roundToPx()
        blurred.record(size = IntSize(size.width.roundToInt() + room * 2, size.height.roundToInt() + room * 2)) {
          translate(room.toFloat(), room.toFloat()) { this@drawWithContent.drawContent() }
        }
        blurred.topLeft = IntOffset(-room, -room)
        blurred.colorFilter = ColorFilter.tint(currentShade)
        drawLayer(blurred)
      }
      .dropShadow(RoundedCornerShape(22.dp), Shadow(radius = 13.dp, spread = (-1).dp, color = Color.Black.copy(alpha = 0.20f), offset = DpOffset(0.dp, 4.dp))),
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioTopBar(lookName: () -> LookName, networkLabel: String, isNetworkTrayOpen: Boolean, showNetworkToggle: Boolean, showCompactRemix: Boolean, isAtRest: () -> Boolean, shuffleRotationProvider: () -> Float, atmosphere: AnimatedAtmosphere, onLockNow: () -> Unit, onShuffle: () -> Unit, onToggleNetworkTray: () -> Unit) {
  val lockColors = Modifier.roomControlColors(atmosphere, x = 0.09f) { atmosphere.stageTop.value }
  val networkColors = Modifier.roomControlColors(atmosphere, x = 0.86f) { atmosphere.stageTop.value }

  val chevronRotation by animateFloatAsState(
    targetValue = if (isNetworkTrayOpen) 180f else 0f,
    animationSpec = CardNestMotion.fastSpatial(),
    label = "networkChevronRotation",
  )

  val iconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
  )

  val networkContentColor = if (isNetworkTrayOpen) ControlInk.ON_ACTIVE else ControlInk.ON_TONAL
  val networkToggleColors = ToggleButtonDefaults.colors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
    checkedContainerColor = ControlInk.ACTIVE,
    checkedContentColor = ControlInk.ON_ACTIVE,
  )

  val networkToggleShapes = ToggleButtonShapes(
    shape = CircleShape,
    pressedShape = RoundedCornerShape(12.dp),
    checkedShape = RoundedCornerShape(14.dp),
  )

  val iconShapes = IconButtonDefaults.shapes()
  val networkLabelStyle = remember { TextStyle(fontFamily = CardFonts.appUi, fontWeight = CardFonts.UI_ACTIVE_WEIGHT, fontSize = 13.sp, letterSpacing = 0.015.em) }
  val networkPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)

  // As high as its highest button, so nothing moves when that one goes.
  Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp).heightIn(min = 48.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Row(Modifier.weight(1f), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
      FilledTonalIconButton(onLockNow, iconShapes, lockColors.size(44.dp), colors = iconButtonColors) {
        Icon(
          painter = rememberIcon(R.drawable.ic_lock),
          contentDescription = "Lock vault",
          modifier = Modifier.size(18.dp),
        )
      }

      StudioTitle(lookName, atmosphere, Modifier.weight(1f))
    }

    Spacer(Modifier.width(10.dp))

    // Never both at once, so they share a place and fade into each other.
    Box(networkColors, Alignment.CenterEnd) {
      KeptVisibility(showCompactRemix, isAtRest, buildDelayMs = 2_000L, opensSpace = false) {
        FilledTonalIconButton(onShuffle, iconShapes, Modifier.size(44.dp), colors = iconButtonColors) {
          Icon(
            painter = rememberIcon(R.drawable.ic_shuffle),
            contentDescription = "Remix shader",
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = shuffleRotationProvider() },
          )
        }
      }

      KeptVisibility(showNetworkToggle, isAtRest, buildDelayMs = 0L, opensSpace = false) {
        ToggleButton(isNetworkTrayOpen, { onToggleNetworkTray() }, shapes = networkToggleShapes, colors = networkToggleColors, contentPadding = networkPadding) {
          SwapText(networkLabel, networkLabelStyle, color = LocalContentColor.current)

          Spacer(Modifier.width(6.dp))

          Canvas(Modifier.size(10.dp).graphicsLayer { rotationZ = chevronRotation }) {
            val path = Path().apply {
              moveTo(size.width * 0.16f, size.height * 0.34f)
              lineTo(size.width * 0.50f, size.height * 0.68f)
              lineTo(size.width * 0.84f, size.height * 0.34f)
            }
            drawPath(
              path = path,
              color = networkContentColor,
              style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }
        }
      }
    }
  }
}

private class EditedLook(val presetId: String?, val shader: CardShader, val finish: CardFinish, val recipe: CardColorRecipe, val seed: Float, val grain: Float)

// Each part changes on its own, so a new finish leaves the name, and the shader next to it, standing still.
internal data class LookName(val preset: String, val change: String, val shader: String, val finish: String)

@Composable
internal fun StudioTitle(lookName: () -> LookName, atmosphere: AnimatedAtmosphere, modifier: Modifier = Modifier) {
  val name = nextFrame(lookName())
  val titleStyle = remember { TextStyle(fontFamily = CardFonts.appUi, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = 0.sp) }
  val subtitleStyle = remember { TextStyle(fontFamily = CardFonts.appUi, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, letterSpacing = 0.005.em) }

  Column(modifier) {
    // Names are Latin in every language, so their parts keep their order.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Row(Modifier.roomInk { atmosphere.onStage.value }.semantics(mergeDescendants = true) {}) {
        // The name comes first when there is no room for both.
        SwapText(name.preset, titleStyle)
        SwapText(name.change, titleStyle, Modifier.weight(1f, fill = false))
      }

      Row(Modifier.roomInk { atmosphere.onStageMuted.value }.semantics(mergeDescendants = true) {}) {
        SwapText(name.shader, subtitleStyle)
        SwapText(name.finish, subtitleStyle, Modifier.weight(1f, fill = false))
      }
    }
  }
}

/** Text that changes calmly: the old clears before the new comes in, so the two never overlap, and what follows glides over. */
@Composable
internal fun SwapText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.White) {
  AnimatedContent(text, modifier, transitionSpec = { swapTransition() }, contentAlignment = Alignment.CenterStart, label = "swapText") { shown ->
    Text(text = shown, color = color, style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
  }
}

private fun swapTransition() = ContentTransform(
  targetContentEnter = fadeIn(tween(120, delayMillis = 65)),
  initialContentExit = fadeOut(tween(55)),
  // Quick, so the room for a longer word is there before the word.
  sizeTransform = SizeTransform(clip = false) { _, _ -> spring(Spring.DampingRatioNoBouncy, stiffness = 1200f) },
)

// The same value one frame later. A tap has the most to do on its first frame, and nobody can tell when a slow fade starts there.
@Composable
private fun <T> nextFrame(value: T): T {
  val shown = remember { mutableStateOf(value) }
  LaunchedEffect(value) {
    if (shown.value == value) return@LaunchedEffect
    withFrameNanos {}
    shown.value = value
  }
  return shown.value
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NetworkPickerRail(selectedIndex: Int, isOpen: Boolean, atmosphere: AnimatedAtmosphere, onSelect: (Int) -> Unit) {
  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
    checkedContainerColor = ControlInk.ACTIVE,
    checkedContentColor = ControlInk.ON_ACTIVE,
  )

  val toggleShapes = ToggleButtonShapes(
    shape = CircleShape,
    pressedShape = RoundedCornerShape(12.dp),
    checkedShape = RoundedCornerShape(12.dp),
  )

  val chipPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)

  // Opens at its start, unless the chosen network would be out of sight there.
  val listState = rememberLazyListState()
  LaunchedEffect(isOpen) {
    if (isOpen) return@LaunchedEffect
    delay(500L)
    val lastInView = listState.layoutInfo.visibleItemsInfo.size - 2
    listState.scrollToItem(if (selectedIndex <= lastInView) 0 else (selectedIndex - 1).coerceAtLeast(0))
  }

  LazyRow(Modifier.fillMaxWidth().roomControlColors(atmosphere) { heroBackdrop(atmosphere) }, listState, contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    items(DEMO_NETWORKS.size) { index ->
      val network = DEMO_NETWORKS[index].first
      val checked = index == selectedIndex

      ToggleButton(checked, { if (it) onSelect(index) }, Modifier.height(34.dp), shapes = toggleShapes, colors = toggleColors, contentPadding = chipPadding) {
        Text(
          text = network.displayName,
          fontFamily = CardFonts.appUi,
          fontWeight = if (checked) CardFonts.UI_ACTIVE_WEIGHT else FontWeight.Medium,
          fontSize = 12.5.sp,
          letterSpacing = 0.01.em,
          softWrap = false,
          maxLines = 1,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroActionCluster(isMasked: Boolean, isFlipped: Boolean, shuffleRotationProvider: () -> Float, atmosphere: AnimatedAtmosphere, onToggleMask: () -> Unit, onToggleFlip: () -> Unit, onShuffle: () -> Unit) {
  val sideLabelStyle = remember { TextStyle(fontFamily = CardFonts.appUi, fontWeight = CardFonts.UI_ACTIVE_WEIGHT, fontSize = 13.5.sp, letterSpacing = 0.015.em) }
  val flipLabelStyle = remember { TextStyle(fontFamily = CardFonts.appUi, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.01.em) }

  val flipIconRotation by animateFloatAsState(
    targetValue = if (isFlipped) 180f else 0f,
    animationSpec = CardNestMotion.defaultSpatial(),
    label = "heroFlipIconRotation",
  )

  val maskShapes = ToggleButtonShapes(
    shape = CircleShape,
    pressedShape = RoundedCornerShape(14.dp),
    checkedShape = RoundedCornerShape(16.dp),
  )

  val flipShapes = ToggleButtonShapes(
    shape = RoundedCornerShape(18.dp),
    pressedShape = RoundedCornerShape(12.dp),
    checkedShape = CircleShape,
  )

  val sideShapes = ButtonDefaults.shapes(shape = CircleShape, pressedShape = RoundedCornerShape(14.dp))
  val sidePadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
  val flipPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp)

  val maskColors = ToggleButtonDefaults.colors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
    checkedContainerColor = ControlInk.ACTIVE,
    checkedContentColor = ControlInk.ON_ACTIVE,
  )

  val flipColors = ToggleButtonDefaults.colors(
    containerColor = ControlInk.ACTIVE,
    contentColor = ControlInk.ON_ACTIVE,
    checkedContainerColor = ControlInk.ACTIVE,
    checkedContentColor = ControlInk.ON_ACTIVE,
  )

  val sideColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
  )

  ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    customItem(
      buttonGroupContent = {
        val maskModifier = Modifier.height(54.dp).roomControlColors(atmosphere, x = 0.24f) { heroBackdrop(atmosphere) }.semantics { stateDescription = "${if (isFlipped) "Security codes" else "Card number"} ${if (isMasked) "hidden" else "visible"}" }
        ToggleButton(isMasked, { onToggleMask() }, maskModifier, shapes = maskShapes, colors = maskColors, contentPadding = sidePadding) {
          AnimatedMorphIcon(
            active = isMasked,
            idleIconRes = R.drawable.ic_eye,
            activeIconRes = R.drawable.ic_eye_off,
            contentDescription = null,
            tint = if (isMasked) ControlInk.ON_ACTIVE else ControlInk.ON_TONAL,
            modifier = Modifier.size(18.dp),
          )

          Spacer(Modifier.width(8.dp))

          SwapText(if (isMasked) "Reveal" else "Mask", sideLabelStyle, color = LocalContentColor.current)
        }
      },
      menuContent = { state ->
        DropdownMenuItem(
          text = { Text(if (isMasked) "Reveal" else "Mask") },
          onClick = {
            onToggleMask()
            state.dismiss()
          },
        )
      },
    )

    customItem(
      buttonGroupContent = {
        val flipModifier = Modifier.height(58.dp).roomControlColors(atmosphere) { heroBackdrop(atmosphere) }.semantics { stateDescription = if (isFlipped) "Showing card back" else "Showing card front" }
        ToggleButton(isFlipped, { onToggleFlip() }, flipModifier, shapes = flipShapes, colors = flipColors, contentPadding = flipPadding) {
          Icon(
            painter = rememberIcon(R.drawable.ic_flip),
            contentDescription = null,
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = flipIconRotation },
          )

          Spacer(Modifier.width(9.dp))

          SwapText(if (isFlipped) "Front" else "Flip", flipLabelStyle, color = LocalContentColor.current)
        }
      },
      menuContent = { state ->
        DropdownMenuItem(
          text = { Text(if (isFlipped) "Front" else "Flip") },
          onClick = {
            onToggleFlip()
            state.dismiss()
          },
        )
      },
    )

    customItem(
      buttonGroupContent = {
        FilledTonalButton(onShuffle, sideShapes, Modifier.height(54.dp).roomControlColors(atmosphere, x = 0.76f) { heroBackdrop(atmosphere) }, colors = sideColors, contentPadding = sidePadding) {
          Icon(
            painter = rememberIcon(R.drawable.ic_shuffle),
            contentDescription = "Remix shader",
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = shuffleRotationProvider() },
          )

          Spacer(Modifier.width(8.dp))

          Text(text = "Remix", style = sideLabelStyle, softWrap = false, maxLines = 1)
        }
      },
      menuContent = { state ->
        DropdownMenuItem(
          text = { Text("Remix") },
          onClick = {
            onShuffle()
            state.dismiss()
          },
        )
      },
    )
  }
}

/** Pulls the preset grid open or closed from the dock around it. Followed in the root, as the dock moves under the finger. */
internal fun Modifier.presetGridDrag(progress: () -> Float, bounds: PresetStageBoundsHolder, topInRoot: () -> Float, onDelta: (Float) -> Unit, onEnd: (Float) -> Unit, onCancel: (Boolean) -> Unit, onGestureActive: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
  awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val expandedAtStart = progress() >= 0.5f
    val isCaughtMoving = StackedDeckMath.isGridMoving(progress())
    val startX = down.position.x
    val startScreenY = topInRoot() + down.position.y
    var prevScreenY = startScreenY
    val velocityTracker = VelocityTracker()
    velocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, startScreenY))
    var verticalMorphMode = false
    var completedCleanly = false

    try {
      while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id } ?: break
        val curScreenY = topInRoot() + change.position.y
        if (!change.pressed) {
          if (!change.isConsumed) {
            velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
            completedCleanly = true
          }
          break
        }
        if (change.isConsumed) break

        val dyScreen = curScreenY - prevScreenY
        prevScreenY = curScreenY

        if (!verticalMorphMode) {
          val totalDx = abs(change.position.x - startX)
          val dyFromStart = curScreenY - startScreenY
          val validDirection = isCaughtMoving || if (expandedAtStart) dyFromStart > 0f else dyFromStart < 0f
          if (validDirection && abs(dyFromStart) >= viewConfiguration.touchSlop && abs(dyFromStart) > totalDx * 1.15f) {
            if (bounds.gestureOwner.value != null) break
            bounds.gestureOwner.value = down
            verticalMorphMode = true
            onGestureActive(true)
          } else if (totalDx >= viewConfiguration.touchSlop && totalDx > abs(dyFromStart)) {
            break
          }
        }

        if (verticalMorphMode) {
          velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
          onDelta(dyScreen)
          change.consume()
        }
      }
    } finally {
      if (verticalMorphMode) {
        bounds.gestureOwner.value = null
        onGestureActive(false)
        if (completedCleanly) onEnd(velocityTracker.calculateVelocity().y) else onCancel(expandedAtStart)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioDock(demoCard: CardRecord, isMasked: Boolean, activeTab: StudioTab, activePresetId: String?, selectedCardSpec: CardSurfaceSpec, isPresetEdited: Boolean, presetExpandProgressProvider: () -> Float, baseTabHeight: () -> Dp, topContentPad: () -> Dp, stageWidth: Dp, isAtRest: () -> Boolean, tabDeparture: TabDeparture<StudioTab>, expandedPresetStageHeight: Dp, expandedPresetPagePos: Animatable<Float, AnimationVector1D>, presetStageBoundsHolder: PresetStageBoundsHolder, openMotionProvider: () -> OpenMotion, activeShader: CardShader, activeFinish: CardFinish, activeRecipe: CardColorRecipe, activeSeed: Float, surfaceSpec: CardSurfaceSpec, tiltProvider: () -> Offset, colorHud: ColorHudState, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, onModeBarHeightChange: (Int) -> Unit, onGestureActiveChange: (Boolean) -> Unit, onExpandDragDeltaPx: (Float) -> Unit, onExpandDragEndPx: (Float) -> Unit, onExpandDragCancel: (Boolean) -> Unit, onTogglePresetExpand: () -> Unit, onCollapsePresetExpand: () -> Unit, onSelectTab: (StudioTab) -> Unit, onSelectPreset: (CardPreset) -> Unit, onRestoreLook: () -> Unit, onResetPreset: () -> Unit, onSelectShader: (CardShader) -> Unit, onSelectFinish: (CardFinish) -> Unit, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val dockShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

  val viewConfig = LocalViewConfiguration.current
  val density = LocalDensity.current
  val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
  val scope = rememberCoroutineScope()
  val currentOnExpandDelta by rememberUpdatedState(onExpandDragDeltaPx)
  val currentOnExpandEnd by rememberUpdatedState(onExpandDragEndPx)
  val currentOnExpandCancel by rememberUpdatedState(onExpandDragCancel)
  val currentOnToggleExpand by rememberUpdatedState(onTogglePresetExpand)
  val currentOnGestureActive by rememberUpdatedState(onGestureActiveChange)
  val isExpandedLabel by remember { derivedStateOf { presetExpandProgressProvider() > 0.5f } }

  // Read presetExpandProgress ONLY inside layout and clip strictly below the tabs so incoming controls can NEVER paint over StudioModeButtonGroup!
  val dynamicStageHeightModifier = Modifier
    .fillMaxWidth()
    .clipToBounds()
    .layout { measurable, constraints ->
      val p = presetExpandProgressProvider().coerceIn(0f, 1f)
      val extraExpandPx = (expandedPresetStageHeight - 166.dp).toPx() * p
      val targetH = (baseTabHeight().toPx() + extraExpandPx).roundToInt().coerceAtLeast(1)
      val childConstraints = constraints.copy(minHeight = targetH, maxHeight = targetH)
      val placeable = measurable.measure(childConstraints)
      layout(placeable.width, targetH) {
        placeable.place(0, 0)
      }
    }

  val dockTopInRootY = remember { mutableFloatStateOf(0f) }
  val dockChromeVerticalDragModifier = if (activeTab == StudioTab.PRESETS) {
    Modifier.presetGridDrag(presetExpandProgressProvider, presetStageBoundsHolder, { dockTopInRootY.floatValue }, { currentOnExpandDelta(it) }, { currentOnExpandEnd(it) }, { currentOnExpandCancel(it) }, { currentOnGestureActive(it) })
  } else {
    Modifier
  }

  // Read in the draw phase so a room change never recomposes the dock.
  val dockAtmosphereModifier = Modifier.drawBehind {
    if (atmosphere.twoTone.value > 0.001f) {
      drawRect(Brush.horizontalGradient(listOf(atmosphere.dockStart.value, atmosphere.dockSurface.value, atmosphere.dockEnd.value)))
    } else {
      drawRect(atmosphere.dockSurface.value)
    }
  }

  Surface(
    color = Color.Transparent,
    shape = dockShape,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    modifier = Modifier.fillMaxWidth().graphicsLayer {
      val light = atmosphere.lightMix.value.coerceIn(0f, 1f)
      shadowElevation = 10.dp.toPx() * light
      shape = dockShape
      clip = false
    },
  ) {
    Box(
      Modifier
        .fillMaxWidth()
        .then(dockAtmosphereModifier)
        .navigationBarsPadding()
        .onGloballyPositioned { coords ->
          dockTopInRootY.floatValue = coords.positionInRoot().y
          presetStageBoundsHolder.dockTopInRootY = dockTopInRootY.floatValue
        }
        .then(dockChromeVerticalDragModifier),
    ) {
      Column(
        Modifier.fillMaxWidth().padding(bottom = 14.dp).layout { measurable, constraints ->
          val top = topContentPad().roundToPx()
          val placeable = measurable.measure(constraints.offset(vertical = -top))
          layout(placeable.width, placeable.height + top) { placeable.place(0, top) }
        },
      ) {
        Box(Modifier.fillMaxWidth().onSizeChanged { onModeBarHeightChange(it.height) }) {
          DockTabs(
            tabs = StudioTab.entries,
            labelOf = { it.label },
            activeTab = activeTab,
            atmosphere = atmosphere,
            onSelectTab = onSelectTab,
          )
        }

        Spacer(Modifier.height(14.dp))

        StudioTabStage(
          tabs = StudioTab.entries,
          activeTab = activeTab,
          isAtRest = isAtRest,
          departure = tabDeparture,
          modifier = dynamicStageHeightModifier,
        ) { tab, isActive ->
          when (tab) {
            StudioTab.PRESETS -> PresetStudioStage(
              demoCard = demoCard,
              isMasked = isMasked,
              isActive = isActive,
              selectedPresetId = activePresetId,
              selectedSpec = selectedCardSpec,
              isEdited = isPresetEdited,
              expandProgressProvider = { tabDeparture.pageOpenness },
              stageWidthDp = stageWidth.value.coerceAtLeast(320f),
              expandedStageHeightDp = expandedPresetStageHeight.value,
              expandedPagePos = expandedPresetPagePos,
              stageBoundsHolder = presetStageBoundsHolder,
              openMotionProvider = openMotionProvider,
              lightMixProvider = { atmosphere.lightMix.value },
              dockSurfaceProvider = { atmosphere.dockSurface.value },
              stageGlowProvider = { atmosphere.stageGlow.value },
              onStageProvider = { atmosphere.onStage.value },
              onStageMutedProvider = { atmosphere.onStageMuted.value },
              tiltProvider = tiltProvider,
              haptics = haptics,
              onGestureActiveChange = onGestureActiveChange,
              onExpandDragDeltaPx = onExpandDragDeltaPx,
              onExpandDragEndPx = onExpandDragEndPx,
              onExpandDragCancel = onExpandDragCancel,
              onCollapseExpand = onCollapsePresetExpand,
              onSelectPreset = onSelectPreset,
              onRestoreLook = onRestoreLook,
              onResetPreset = onResetPreset,
            )

            StudioTab.SHADER -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
              Box(
                Modifier
                  .fillMaxWidth()
                  .height(160.dp),
              ) {
                ShaderVisualRail(
                  selectedShader = heldWhileHidden(isActive) { activeShader },
                  activeRecipe = heldWhileHidden(isActive) { activeRecipe },
                  seed = heldWhileHidden(isActive) { activeSeed },
                  useDarkInk = heldWhileHidden(isActive) { surfaceSpec.useDarkInk },
                  atmosphere = atmosphere,
                  haptics = haptics,
                  isActive = isActive,
                  onSelect = onSelectShader,
                )
              }
            }

            StudioTab.FINISH -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
              Box(
                Modifier
                  .fillMaxWidth()
                  .height(160.dp),
              ) {
                FinishTactileRuler(
                  selectedFinish = heldWhileHidden(isActive, catchUpDelayMs = 800L) { activeFinish },
                  baseSpec = heldWhileHidden(isActive, catchUpDelayMs = 800L) { surfaceSpec },
                  atmosphere = atmosphere,
                  haptics = haptics,
                  isActive = isActive,
                  onSelect = onSelectFinish,
                )
              }
            }

            StudioTab.COLORS -> Box(Modifier.fillMaxSize().wrapContentHeight(Alignment.Top, unbounded = true)) {
              Box(
                Modifier
                  .fillMaxWidth()
                  .height(304.dp),
              ) {
                MoodPadInstrument(
                  recipe = heldWhileHidden(isActive, catchUpDelayMs = 950L) { activeRecipe },
                  isActive = isActive,
                  tonalContainer = { atmosphere.tonalContainer.value },
                  onTonalContainer = { atmosphere.onTonalContainer.value },
                  activeContainer = { atmosphere.activeContainer.value },
                  onStage = { atmosphere.onStage.value },
                  buttonColors = remember(atmosphere) { Modifier.roomControlColors(atmosphere) { atmosphere.dockSurface.value } },
                  hud = colorHud,
                  onLiveRecipeChange = onLiveRecipeChange,
                  onCommitRecipe = onCommitRecipe,
                  onCancelGesture = onCancelGesture,
                )
              }
            }
          }
        }
      }

      // Airy centered pull/tap handle at the top of the dock on the Presets tab (never overlaps the visible mode buttons below).
      if (activeTab == StudioTab.PRESETS) {
        val handleLabel = if (isExpandedLabel) "Collapse preset gallery" else "Expand preset gallery"
        val handleTopInRootY = remember { mutableFloatStateOf(0f) }
        Box(
          modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(25.dp)
            .onGloballyPositioned { handleTopInRootY.floatValue = it.positionInRoot().y }
            .semantics {
              role = Role.Button
              contentDescription = handleLabel
              onClick(label = handleLabel) {
                currentOnToggleExpand()
                true
              }
            }
            .pointerInput(Unit) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (presetStageBoundsHolder.gestureOwner.value != null) return@awaitEachGesture
                presetStageBoundsHolder.gestureOwner.value = down
                val expandedAtStart = presetExpandProgressProvider() >= 0.5f
                val velocityTracker = VelocityTracker()
                val startScreenY = handleTopInRootY.floatValue + down.position.y
                var prevScreenY = startScreenY
                velocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, startScreenY))
                var moved = false
                var completedCleanly = false
                currentOnGestureActive(true)

                try {
                  while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val curScreenY = handleTopInRootY.floatValue + change.position.y
                    if (!change.pressed) {
                      if (!change.isConsumed) {
                        velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
                        completedCleanly = true
                      }
                      break
                    }
                    if (change.isConsumed) break

                    val dyScreen = curScreenY - prevScreenY
                    prevScreenY = curScreenY
                    if (!moved && abs(curScreenY - startScreenY) >= viewConfig.touchSlop * 0.6f) {
                      moved = true
                    }
                    if (moved) {
                      velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
                      currentOnExpandDelta(dyScreen)
                      change.consume()
                    }
                  }
                } finally {
                  presetStageBoundsHolder.gestureOwner.value = null
                  currentOnGestureActive(false)
                  if (moved) {
                    if (completedCleanly) currentOnExpandEnd(velocityTracker.calculateVelocity().y) else currentOnExpandCancel(expandedAtStart)
                  } else if (completedCleanly) {
                    currentOnToggleExpand()
                  }
                }
              }
            },
        )
      }

      val handleAlpha = animateFloatAsState(if (activeTab == StudioTab.PRESETS) 1f else 0f, tween(110), label = "dockHandleAlpha")
      Spacer(
        Modifier
          .align(Alignment.TopCenter)
          .padding(top = 10.dp)
          .size(width = 36.dp, height = 3.5.dp)
          .graphicsLayer {
            alpha = (0.26f + 0.14f * presetExpandProgressProvider()) * handleAlpha.value
          }
          .clip(CircleShape)
          .drawBehind { drawRect(atmosphere.onStageMuted.value) },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <T> DockTabs(tabs: List<T>, labelOf: (T) -> String, activeTab: T, atmosphere: AnimatedAtmosphere, onSelectTab: (T) -> Unit) {
  val interactions = remember { List(tabs.size) { MutableInteractionSource() } }
  val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
  val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
  val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
  val tabPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)

  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = ControlInk.TONAL,
    contentColor = ControlInk.ON_TONAL,
    checkedContainerColor = ControlInk.ACTIVE,
    checkedContentColor = ControlInk.ON_ACTIVE,
  )

  ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.roomControlColors(atmosphere) { atmosphere.dockSurface.value }.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
    tabs.forEachIndexed { index, tab ->
      val shapes = when (index) {
        0 -> leadingShapes
        tabs.lastIndex -> trailingShapes
        else -> middleShapes
      }

      customItem(
        buttonGroupContent = {
          ToggleButton(activeTab == tab, { if (it) onSelectTab(tab) }, Modifier.weight(1f).animateWidth(interactions[index]), shapes = shapes, colors = toggleColors, contentPadding = tabPadding, interactionSource = interactions[index]) {
            Text(
              text = labelOf(tab),
              fontFamily = CardFonts.appUi,
              fontWeight = if (activeTab == tab) CardFonts.UI_ACTIVE_WEIGHT else FontWeight.Medium,
              fontSize = 13.sp,
              letterSpacing = 0.015.em,
              softWrap = false,
              maxLines = 1,
            )
          }
        },
        menuContent = { state ->
          DropdownMenuItem(
            text = { Text(labelOf(tab)) },
            onClick = {
              onSelectTab(tab)
              state.dismiss()
            },
          )
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShaderVisualRail(selectedShader: CardShader, activeRecipe: CardColorRecipe, seed: Float, useDarkInk: Boolean, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, isActive: Boolean, onSelect: (CardShader) -> Unit) {
  val shaders = CardShader.entries
  val specs = remember(activeRecipe, seed) {
    shaders.map { shader ->
      val candidateRecipe = activeRecipe.withShader(shader)
      CardPresets.resolve(
        CardAppearance.Custom(
          shader = shader,
          finish = CardFinish.ANODIZED_GRAIN,
          colors = candidateRecipe.evaluateColors(),
          seed = seed,
          grain = 0.22f,
        ),
      )
    }
  }

  CalibratedSpecimenRuler(
    items = shaders,
    selectedItem = selectedShader,
    specimenSpecs = specs,
    labelOf = { it.label() },
    selectedPolygon = MaterialShapes.Cookie9Sided,
    useDarkInk = useDarkInk,
    atmosphere = atmosphere,
    haptics = haptics,
    restingTilt = Offset(0.08f, -0.06f),
    magnify = 0.45f,
    semanticCategory = "Card shader",
    isActive = isActive,
    onSelect = onSelect,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinishTactileRuler(selectedFinish: CardFinish, baseSpec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, isActive: Boolean, onSelect: (CardFinish) -> Unit) {
  val finishes = CardFinish.entries
  val specs = remember(baseSpec.shader, baseSpec.color0, baseSpec.color1, baseSpec.color2, baseSpec.color3, baseSpec.colorCount, baseSpec.seed, baseSpec.grain) {
    finishes.map { finish -> baseSpec.copy(finish = finish) }
  }

  CalibratedSpecimenRuler(
    items = finishes,
    selectedItem = selectedFinish,
    specimenSpecs = specs,
    labelOf = { it.label() },
    selectedPolygon = MaterialShapes.Cookie12Sided,
    useDarkInk = baseSpec.useDarkInk,
    atmosphere = atmosphere,
    haptics = haptics,
    restingTilt = Offset.Zero,
    magnify = 1f,
    semanticCategory = "Card finish",
    isActive = isActive,
    onSelect = onSelect,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> CalibratedSpecimenRuler(items: List<T>, selectedItem: T, specimenSpecs: List<CardSurfaceSpec>, labelOf: (T) -> String, selectedPolygon: RoundedPolygon, useDarkInk: Boolean, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, restingTilt: Offset, magnify: Float, semanticCategory: String, isActive: Boolean, onSelect: (T) -> Unit) {
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
  val viewConfig = LocalViewConfiguration.current
  val textMeasurer = rememberTextMeasurer()
  val morph = remember(selectedPolygon) { Morph(MaterialShapes.Square, selectedPolygon) }
  val restingShape = remember(morph) { MorphPolygonShape(morph, 0f) }

  // Read only while drawing, so a changing room redraws the ruler without rebuilding it.
  val accentState = remember(atmosphere, useDarkInk) { derivedStateOf { deriveThemedSelectionAccent(atmosphere.stageGlow.value, useDarkInk) } }
  val restingHairline = if (useDarkInk) Color.Black.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.10f)
  val activeBorderWidth = 1.5.dp

  val currentSelected by rememberUpdatedState(selectedItem)
  val currentOnSelect by rememberUpdatedState(onSelect)
  val currentIsActive by rememberUpdatedState(isActive)
  val snapSpec = CardNestMotion.layoutSpring(0.001f)
  val isRushing = remember { mutableStateOf(false) }
  // Counts gestures, so a late choice of one that is over is dropped.
  val gestureCount = remember { intArrayOf(0) }

  val scrollIndex = remember(items.size) { Animatable(items.indexOf(selectedItem).coerceAtLeast(0).toFloat()) }
  val isDragging = remember { mutableStateOf(false) }

  val arrival = rememberTabArrival(isActive)
  LaunchedEffect(selectedItem) {
    val target = items.indexOf(selectedItem).coerceAtLeast(0).toFloat()
    if (!isDragging.value && abs(scrollIndex.targetValue - target) > 0.01f) {
      if (isActive && !arrival.isArriving) scrollIndex.animateTo(target, snapSpec) else scrollIndex.snapTo(target)
    }
  }
  LaunchedEffect(arrival) { arrival.isArriving = false }

  val majorStepPx = with(density) { 98.dp.toPx() }
  val swatchTopPx = with(density) { 11.dp.toPx() }
  val swatchBottomPx = with(density) { 91.dp.toPx() }
  val visit = remember(isActive) { Any() }
  val currentVisit by rememberUpdatedState(visit)
  val swatchHalfWidthPx = with(density) { 44.dp.toPx() }
  val pressAmounts = remember(items.size) { List(items.size) { Animatable(0f) } }
  val pressSpec = remember { spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 900f, visibilityThreshold = 0.002f) }
  fun tappedIdx(x: Float, trackWidth: Float): Int = (scrollIndex.value + ((x - trackWidth * 0.5f) * dirSign) / majorStepPx).roundToInt().coerceIn(0, items.lastIndex)
  val fadeWidthPx = with(density) { 44.dp.toPx() }
  val liftPx = with(density) { 2.5.dp.toPx() }
  val labelStyle = remember {
    TextStyle(
      fontFamily = CardFonts.appUi,
      fontWeight = FontWeight.Medium,
      fontSize = 13.5.sp,
      letterSpacing = 0.01.em,
    )
  }
  val labelLayouts = remember(items, labelStyle, density) {
    items.map { textMeasurer.measure(labelOf(it), style = labelStyle) }
  }

  val selectedIdx = items.indexOf(selectedItem).coerceAtLeast(0)
  val rulerSemantics = Modifier.semantics {
    contentDescription = "$semanticCategory ruler, ${labelOf(selectedItem)}"
    customActions = buildList {
      if (selectedIdx > 0) {
        add(
          CustomAccessibilityAction("Previous") {
            haptics.segmentTick()
            onSelect(items[selectedIdx - 1])
            true
          },
        )
      }
      if (selectedIdx < items.lastIndex) {
        add(
          CustomAccessibilityAction("Next") {
            haptics.segmentTick()
            onSelect(items[selectedIdx + 1])
            true
          },
        )
      }
    }
  }

  val gestureModifier = Modifier
    .fillMaxSize()
    .then(rulerSemantics)
    .pointerInput(items, majorStepPx, dirSign) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val velocityTracker = VelocityTracker()
        velocityTracker.addPointerInputChange(down)
        var moved = false
        var completedCleanly = false
        var cancelledByVertical = false
        var lastMoveUptimeMillis = down.uptimeMillis
        var releaseUptimeMillis = down.uptimeMillis
        var prevSampleMillis = down.uptimeMillis
        val startIdx = items.indexOf(currentSelected).coerceAtLeast(0)
        var chosenIdx = startIdx
        var lastQuarter = (scrollIndex.value * 4f).roundToInt()
        var lastMajor = scrollIndex.value.roundToInt().coerceIn(0, items.lastIndex)
        val pull = EdgePull(items.lastIndex.toFloat(), majorStepPx, majorStepPx, reachPx = 56.dp.toPx(), tickPx = 6.dp.toPx(), onEdge = haptics::rowEnd)
        var rawPosition = pull.raw(scrollIndex.value)
        val startX = down.position.x
        val startY = down.position.y
        val trackWidth = size.width.toFloat().coerceAtLeast(1f)
        val gesture = ++gestureCount[0]

        fun choose(idx: Int) {
          if (idx == chosenIdx) return
          chosenIdx = idx
          currentOnSelect(items[idx])
        }
        val swipe = SwipeSelection(scope, fastPresetsPerSec = 4.5f, isFast = isRushing, isActive = { gestureCount[0] == gesture }, choose = ::choose)

        isDragging.value = true
        isRushing.value = false
        scope.launch { scrollIndex.stop() }
        val touchedIdx = tappedIdx(startX, trackWidth)
        val touchedX = trackWidth * 0.5f + (touchedIdx - scrollIndex.value) * majorStepPx * dirSign
        val pressAmount = if (startY in swatchTopPx..swatchBottomPx && abs(startX - touchedX) < swatchHalfWidthPx) pressAmounts[touchedIdx] else null
        scope.launch { pressAmount?.animateTo(1f, pressSpec) }

        try {
          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
              if (!change.isConsumed) {
                velocityTracker.addPointerInputChange(change)
                releaseUptimeMillis = change.uptimeMillis
                completedCleanly = true
              }
              break
            }
            if (change.isConsumed) break

            val dx = change.position.x - change.previousPosition.x
            if (!moved) {
              val totalDx = abs(change.position.x - startX)
              val totalDy = abs(change.position.y - startY)
              if (totalDy >= viewConfig.touchSlop && totalDy > totalDx) {
                cancelledByVertical = true
                break
              }
              if (totalDx >= viewConfig.touchSlop) {
                moved = true
                scope.launch { pressAmount?.animateTo(0f, pressSpec) }
              }
            }

            if (moved) {
              velocityTracker.addPointerInputChange(change)
              if (abs(dx) > 0.5f) {
                lastMoveUptimeMillis = change.uptimeMillis
              }
              rawPosition -= (dx * dirSign) / majorStepPx
              val clamped = pull.drag(rawPosition)
              scope.launch { scrollIndex.snapTo(clamped) }

              val bounded = clamped.coerceIn(0f, items.lastIndex.toFloat())
              val nextQuarter = (bounded * 4f).roundToInt()
              val nextMajor = bounded.roundToInt().coerceIn(0, items.lastIndex)

              if (nextMajor != lastMajor) {
                lastMajor = nextMajor
                lastQuarter = nextQuarter
                haptics.rulerTick()
              } else if (nextQuarter != lastQuarter) {
                lastQuarter = nextQuarter
                if (!pull.isAtTickedEnd(rawPosition)) haptics.sliderTick(progress = 0.08f, velocityFactor = 0.08f)
              }

              val dtSec = (change.uptimeMillis - prevSampleMillis).coerceAtLeast(4L) / 1000f
              prevSampleMillis = change.uptimeMillis
              swipe.onMove(nextMajor, abs(dx) / majorStepPx / dtSec)
              change.consume()
            }
          }
        } finally {
          swipe.cancel()
          gestureCount[0]++
          scope.launch { pressAmount?.animateTo(0f, pressSpec) }
          isDragging.value = false
          val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
          val vx = if (moved && completedCleanly && !heldStill) velocityTracker.calculateVelocity().x else 0f
          val velocity = -(vx * dirSign) / majorStepPx
          val targetIdx = if (!completedCleanly || cancelledByVertical) {
            // Taken away halfway: back to what was chosen before the finger came down. If the tab was left, the card stays as it is.
            if (currentIsActive) startIdx else items.indexOf(currentSelected).coerceAtLeast(0)
          } else if (!moved) {
            tappedIdx(startX, trackWidth)
          } else {
            (scrollIndex.value + velocity * 0.16f).roundToInt().coerceIn(0, items.lastIndex)
          }

          var tickOnArrival: (() -> Unit)? = null
          if (completedCleanly && targetIdx != (if (moved) lastMajor else chosenIdx)) {
            val isEnd = moved && pull.isNewEnd(targetIdx)
            tickOnArrival = { if (isEnd) haptics.rowEnd() else haptics.rulerTick() }
            // A swatch next to the needle is there almost at once. One further off, or an end, is felt when it arrives.
            if (!moved || (!isEnd && abs(scrollIndex.value - targetIdx) <= 1f)) {
              tickOnArrival?.invoke()
              tickOnArrival = null
            }
          }
          if (currentIsActive) choose(targetIdx)
          val releaseVelocity = pull.release(velocity.coerceIn(-14f, 14f), scrollIndex.value, targetIdx.toFloat(), snapSpec.stiffness)
          val startedIn = currentVisit
          scope.launch {
            scrollIndex.animateTo(targetIdx.toFloat(), snapSpec, releaseVelocity) {
              if (tickOnArrival != null && abs(value - targetIdx) < 0.18f) {
                if (currentIsActive && currentVisit === startedIn) tickOnArrival?.invoke()
                tickOnArrival = null
              }
            }
          }
        }
      }
    }

  val edgeFadeModifier = Modifier
    .fillMaxSize()
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
      drawContent()
      if (size.width > fadeWidthPx * 2f) {
        drawRect(
          brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fadeWidthPx),
          topLeft = Offset.Zero,
          size = Size(fadeWidthPx, size.height),
          blendMode = BlendMode.DstIn,
        )
        drawRect(
          brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fadeWidthPx, endX = size.width),
          topLeft = Offset(size.width - fadeWidthPx, 0f),
          size = Size(fadeWidthPx, size.height),
          blendMode = BlendMode.DstIn,
        )
      }
    }

  Box(gestureModifier.padding(top = 6.dp, bottom = 8.dp)) {
    Column(edgeFadeModifier, Arrangement.Top, Alignment.CenterHorizontally) {
      Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
        items.forEachIndexed { index, _ ->
          val spec = specimenSpecs[index]
          val borderPath = remember { Path() }
          val borderMatrix = remember { Matrix() }

          Box(
            Modifier
              .size(72.dp)
              .graphicsLayer {
                val offsetIndex = index - scrollIndex.value
                val prox = (1f - abs(offsetIndex) / 0.80f).coerceIn(0f, 1f)
                val easedProx = prox * prox * (3f - 2f * prox)
                val bezelRotation = -offsetIndex * dirSign * prox * 26f
                translationX = offsetIndex * majorStepPx * dirSign
                translationY = -easedProx * liftPx
                val scale = (1f + easedProx * 0.13f) * (1f - 0.038f * pressAmounts[index].value)
                scaleX = scale
                scaleY = scale
                clip = true
                shape = if (easedProx < 0.001f) restingShape else MorphPolygonShape(morph, easedProx, bezelRotation)
              },
          ) {
            Spacer(
              Modifier
                .fillMaxSize()
                .finishSpecimenSurface(spec, { restingTilt }, cornerRadius = 16.dp, magnify = magnify, showRim = false),
            )

            Spacer(
              Modifier
                .fillMaxSize()
                .drawBehind {
                  val offsetIndex = index - scrollIndex.value
                  val prox = (1f - abs(offsetIndex) / 0.80f).coerceIn(0f, 1f)
                  val easedProx = prox * prox * (3f - 2f * prox)
                  val bezelRotation = -offsetIndex * dirSign * prox * 26f
                  val strokePx = lerpDp(0.75.dp, activeBorderWidth, easedProx).toPx()
                  val strokeColor = lerp(restingHairline, accentState.value, easedProx)
                  borderPath.rewind()
                  morph.toPath(easedProx, borderPath)
                  borderMatrix.reset()
                  borderMatrix.scale(size.width, size.height)
                  if (bezelRotation != 0f) {
                    borderMatrix.translate(0.5f, 0.5f)
                    borderMatrix.rotateZ(bezelRotation)
                    borderMatrix.translate(-0.5f, -0.5f)
                  }
                  borderPath.transform(borderMatrix)
                  drawPath(path = borderPath, color = strokeColor, style = Stroke(width = strokePx * 2f))
                },
            )
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      Canvas(Modifier.fillMaxWidth().height(48.dp)) {
        val onStage = atmosphere.onStage.value
        val onStageMuted = atmosphere.onStageMuted.value
        val themedAccent = accentState.value
        val centerX = size.width * 0.5f
        val currentPos = scrollIndex.value
        val tickCenterY = 9.dp.toPx()
        val labelBaseY = 33.5.dp.toPx()
        val labelSettlePx = 1.5.dp.toPx()
        val minorBaseHalfH = 2.dp.toPx()
        val minorWaveHalfH = 1.5.dp.toPx()
        val majorBaseHalfH = 4.25.dp.toPx()
        val majorWaveHalfH = 2.dp.toPx()
        val minorStroke = 1.dp.toPx()
        val majorStroke = 1.5.dp.toPx()

        val totalQuarters = items.lastIndex * 4
        for (q in 0..totalQuarters) {
          val pos = q / 4f
          val x = centerX + (pos - currentPos) * majorStepPx * dirSign
          if (x < -56f || x > size.width + 56f) continue

          val dist = abs(pos - currentPos)
          val rawWave = (1f - dist / 0.65f).coerceIn(0f, 1f)
          val wave = rawWave * rawWave * (3f - 2f * rawWave)

          if (q % 4 == 0) {
            val halfH = majorBaseHalfH + wave * majorWaveHalfH
            val tickColor = lerp(onStage.copy(alpha = 0.28f), themedAccent.copy(alpha = 0.85f), wave)
            drawLine(
              color = tickColor,
              start = Offset(x, tickCenterY - halfH),
              end = Offset(x, tickCenterY + halfH),
              strokeWidth = majorStroke,
              cap = StrokeCap.Round,
            )

            // Single continuous gliding label per detent: smoothly scales, brightens, and settles into center.
            val edgeAlpha = 1f - ((dist - 1.28f) / 0.36f).coerceIn(0f, 1f)
            if (edgeAlpha > 0.01f) {
              val rawProx = (1f - dist / 0.85f).coerceIn(0f, 1f)
              val easedProx = rawProx * rawProx * (3f - 2f * rawProx)
              val labelScale = 0.79f + easedProx * 0.21f
              val labelCenterY = labelBaseY + easedProx * labelSettlePx
              val baseColor = lerp(onStageMuted.copy(alpha = 0.50f), onStage, easedProx)
              val layout = labelLayouts[q / 4]
              withTransform({ scale(labelScale, labelScale, pivot = Offset(x, labelCenterY)) }) {
                drawText(
                  textLayoutResult = layout,
                  color = baseColor.copy(alpha = baseColor.alpha * edgeAlpha),
                  topLeft = Offset(x - layout.size.width * 0.5f, labelCenterY - layout.size.height * 0.5f),
                )
              }
            }
          } else {
            val halfH = minorBaseHalfH + wave * minorWaveHalfH
            val alpha = 0.14f + wave * 0.26f
            drawLine(
              color = onStage.copy(alpha = alpha),
              start = Offset(x, tickCenterY - halfH),
              end = Offset(x, tickCenterY + halfH),
              strokeWidth = minorStroke,
              cap = StrokeCap.Round,
            )
          }
        }
      }
    }

    // Minimal stationary center needle sits cleanly outside the horizontal fade mask.
    Canvas(Modifier.align(Alignment.TopCenter).padding(top = 98.dp).fillMaxWidth().height(18.dp)) {
      val centerX = size.width * 0.5f
      val tickCenterY = 9.dp.toPx()
      val needleHalfH = 7.5.dp.toPx()
      drawLine(
        color = accentState.value,
        start = Offset(centerX, tickCenterY - needleHalfH),
        end = Offset(centerX, tickCenterY + needleHalfH),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }
  }
}

internal fun deriveThemedSelectionAccent(glow: Color, useDarkInk: Boolean): Color {
  val ok = CardColorRecipe.packedArgbToOklch(glow.toArgb().toLong() and 0xFFFFFFFFL)
  val targetL = if (useDarkInk) 0.52f else 0.80f
  val desiredC = when {
    ok.c < 0.01f -> ok.c
    useDarkInk -> (ok.c * 1.45f).coerceIn(0.035f, 0.13f)
    else -> (ok.c * 1.35f).coerceIn(0.030f, 0.14f)
  }
  val gamutCap = CardColorRecipe.maxChromaInSrgb(targetL, ok.h) * 0.90f
  val clampedC = minOf(desiredC, gamutCap)
  return Color(CardColorRecipe.oklchToPackedArgb(targetL, clampedC, ok.h))
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

internal fun CardShader.label(): String = when (this) {
  CardShader.MESH -> "Mesh"
  CardShader.HORIZON -> "Horizon"
  CardShader.ORBS -> "Orbs"
  CardShader.FLUID -> "Liquid"
  CardShader.METALLIC -> "Metallic"
}

internal fun CardFinish.label(): String = when (this) {
  CardFinish.ANODIZED_GRAIN -> "Anodized"
  CardFinish.SATIN_MATTE -> "Satin Matte"
  CardFinish.BRUSHED_METAL -> "Brushed"
  CardFinish.SUNBURST -> "Sunburst"
  CardFinish.LIQUID_GLASS -> "Crystal"
  CardFinish.FROSTED_GLASS -> "Frosted"
  CardFinish.FROSTED_PEARL -> "Pearl"
  CardFinish.MICRO_WEAVE -> "Weave"
}
