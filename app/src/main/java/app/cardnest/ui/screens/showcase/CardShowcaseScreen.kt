package app.cardnest.ui.screens.showcase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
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
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import androidx.compose.ui.res.painterResource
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
import app.cardnest.ui.components.card.CardAtmosphere
import app.cardnest.ui.components.card.CardColorRecipe
import app.cardnest.ui.components.card.CardPreset
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.MoodPadInstrument
import app.cardnest.ui.components.card.PaymentCard
import app.cardnest.ui.components.card.finishSpecimenSurface
import app.cardnest.ui.motion.AnimatedMorphIcon
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.MorphPolygonShape
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.motion.rememberTiltOffset
import app.cardnest.ui.theme.CardFonts
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val TITLE_EASING = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private enum class StudioTab(val label: String) {
  PRESETS("Presets"),
  SHADER("Shader"),
  FINISH("Finish"),
  COLORS("Colors"),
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

@Stable
private class AnimatedAtmosphere(
  val stageTop: State<Color>,
  val stageBottom: State<Color>,
  val stageGlow: State<Color>,
  val dockSurface: State<Color>,
  val tonalContainer: State<Color>,
  val onTonalContainer: State<Color>,
  val activeContainer: State<Color>,
  val onActiveContainer: State<Color>,
  val onStage: State<Color>,
  val onStageMuted: State<Color>,
  val twoTone: State<Float>,
  val stageStart: State<Color>,
  val stageEnd: State<Color>,
  val dockStart: State<Color>,
  val dockEnd: State<Color>,
  val tonalStart: State<Color>,
  val tonalEnd: State<Color>,
  // 0 = dark room, 1 = light room. Anything that differs between the two blends on this instead of switching.
  val lightMix: State<Float>,
  private val isRtl: Boolean,
) {
  // The button color at a horizontal position, 0 = where the row starts and 1 = where it ends. Rows mirror in right-to-left
  // layouts but the room does not.
  fun tonalAt(position: Float): Color {
    val x = if (isRtl) 1f - position else position
    return if (x < 0.5f) lerp(tonalStart.value, tonalContainer.value, x * 2f) else lerp(tonalContainer.value, tonalEnd.value, x * 2f - 1f)
  }
}

@Composable
private fun rememberAnimatedAtmosphere(target: CardAtmosphere, isLight: Boolean, fastFollow: Boolean): AnimatedAtmosphere {
  // Every token shares one spring, so the room, dock, buttons and text change as a single light, not one after another.
  val stiffness = if (fastFollow) 850f else 240f
  val colorSpec = remember(stiffness) { spring<Color>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness) }
  val mixSpec = remember(stiffness) { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness) }
  // Text and icons hold, then swap while the room passes mid grey. Fading at the room's pace leaves them invisible halfway.
  val inkSpec = remember(fastFollow) { if (fastFollow) colorSpec else tween<Color>(durationMillis = 80, delayMillis = 70) }

  val stageTop = animateColorAsState(target.stageTop, colorSpec, label = "atStageTop")
  val stageBottom = animateColorAsState(target.stageBottom, colorSpec, label = "atStageBottom")
  val stageGlow = animateColorAsState(target.stageGlow, colorSpec, label = "atStageGlow")
  val dockSurface = animateColorAsState(target.dockSurface, colorSpec, label = "atDockSurface")
  val tonalContainer = animateColorAsState(target.tonalContainer, colorSpec, label = "atTonal")
  val onTonalContainer = animateColorAsState(target.onTonalContainer, inkSpec, label = "atOnTonal")
  val activeContainer = animateColorAsState(target.activeContainer, inkSpec, label = "atActive")
  val onActiveContainer = animateColorAsState(target.onActiveContainer, inkSpec, label = "atOnActive")
  val onStage = animateColorAsState(target.onStage, inkSpec, label = "atOnStage")
  val onStageMuted = animateColorAsState(target.onStageMuted, inkSpec, label = "atOnStageMuted")
  val twoTone = animateFloatAsState(target.twoTone, mixSpec, label = "atTwoTone")
  val stageStart = animateColorAsState(target.stageStart, colorSpec, label = "atStageStart")
  val stageEnd = animateColorAsState(target.stageEnd, colorSpec, label = "atStageEnd")
  val dockStart = animateColorAsState(target.dockStart, colorSpec, label = "atDockStart")
  val dockEnd = animateColorAsState(target.dockEnd, colorSpec, label = "atDockEnd")
  val tonalStart = animateColorAsState(target.tonalStart, colorSpec, label = "atTonalStart")
  val tonalEnd = animateColorAsState(target.tonalEnd, colorSpec, label = "atTonalEnd")
  val lightMix = animateFloatAsState(if (isLight) 1f else 0f, mixSpec, label = "atLightMix")
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

  return remember(isRtl, stageTop, stageBottom, stageGlow, dockSurface, tonalContainer, onTonalContainer, activeContainer, onActiveContainer, onStage, onStageMuted, twoTone, stageStart, stageEnd, dockStart, dockEnd, tonalStart, tonalEnd, lightMix) {
    AnimatedAtmosphere(
      stageTop = stageTop,
      stageBottom = stageBottom,
      stageGlow = stageGlow,
      dockSurface = dockSurface,
      tonalContainer = tonalContainer,
      onTonalContainer = onTonalContainer,
      activeContainer = activeContainer,
      onActiveContainer = onActiveContainer,
      onStage = onStage,
      onStageMuted = onStageMuted,
      twoTone = twoTone,
      stageStart = stageStart,
      stageEnd = stageEnd,
      dockStart = dockStart,
      dockEnd = dockEnd,
      tonalStart = tonalStart,
      tonalEnd = tonalEnd,
      lightMix = lightMix,
      isRtl = isRtl,
    )
  }
}

// Studio controls are composed in these stand-in colours, and roomControlColors swaps in the live ones while drawing.
// Passing the animated colours to each button instead recomposes every button on every frame of a room change.
private object ControlInk {
  val TONAL = Color.Black
  val ON_TONAL = Color.Red
  val ACTIVE = Color.Green
  val ON_ACTIVE = Color.Blue
}

// Black, red, green and blue each map to one room colour, and blends between them (soft edges, ripples) map to the same blend.
// Each control stays one flat color. On a two-tone card, separate buttons pick it by where they sit on screen, while the
// dock tabs are one control and share the middle color.
private fun Modifier.roomControlColors(atmosphere: AnimatedAtmosphere, x: Float = 0.5f, backdropProvider: () -> Color): Modifier = graphicsLayer {
  // The layer keeps each pixel's own alpha, so a translucent container is flattened onto what sits behind it.
  val tonal = atmosphere.tonalAt(x).compositeOver(backdropProvider())
  colorFilter = ColorFilter.colorMatrix(
    controlColorMatrix(tonal, atmosphere.onTonalContainer.value, atmosphere.activeContainer.value, atmosphere.onActiveContainer.value),
  )
}

internal fun controlColorMatrix(tonal: Color, onTonal: Color, active: Color, onActive: Color): ColorMatrix = ColorMatrix(
  floatArrayOf(
    onTonal.red - tonal.red, active.red - tonal.red, onActive.red - tonal.red, 0f, tonal.red * 255f,
    onTonal.green - tonal.green, active.green - tonal.green, onActive.green - tonal.green, 0f, tonal.green * 255f,
    onTonal.blue - tonal.blue, active.blue - tonal.blue, onActive.blue - tonal.blue, 0f, tonal.blue * 255f,
    0f, 0f, 0f, 1f, 0f,
  ),
)

private fun Modifier.roomInk(colorProvider: () -> Color): Modifier = graphicsLayer { colorFilter = ColorFilter.tint(colorProvider()) }

private fun heroBackdrop(atmosphere: AnimatedAtmosphere): Color = lerp(atmosphere.stageTop.value, atmosphere.stageBottom.value, 0.56f)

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
  var networkIndex by remember { mutableIntStateOf(0) }
  var isNetworkTrayOpen by remember { mutableStateOf(false) }

  // Read live during drags so both the card shader and room atmosphere track the finger in real time.
  val liveDragColorsState = remember { mutableStateOf<List<Color>?>(null) }

  val shuffleRotation = remember { Animatable(0f) }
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

  fun settlePresetExpand(expand: Boolean, velocityProgressPerSec: Float = 0f) {
    val target = if (expand) 1f else 0f
    val crossing = (expand && presetExpandProgress.value < 0.5f) || (!expand && presetExpandProgress.value >= 0.5f)
    if (crossing) {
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
  val isBackHandlerEnabled by remember { derivedStateOf { activeTab == StudioTab.PRESETS && presetExpandProgress.value > 0.05f } }
  val canShowNetworkTray by remember { derivedStateOf { activeTab != StudioTab.COLORS && presetExpandProgress.value < 0.08f } }

  LaunchedEffect(isCatalogOpening) {
    if (isCatalogOpening) {
      isNetworkTrayOpen = false
      // Turn the card back only once the dock hides it, so opening the grid does not also spin the hero.
      snapshotFlow { presetExpandProgress.value > 0.985f }.first { it }
      isFlipped = false
    }
  }

  // Leaving Presets closes an open gallery. Coming back mid-close finishes the close instead of stopping halfway.
  LaunchedEffect(activeTab) {
    if (presetExpandProgress.value > 0f) presetExpandProgress.animateTo(0f, expandSpring)
  }

  PredictiveBackHandler(enabled = isBackHandlerEnabled) { progressFlow ->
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
  val activeTitle = remember(activePresetId, activeShader, activeFinish, activeRecipe) {
    val preset = activePresetId?.let { CardPresets.byId(it) }
    when {
      preset == null -> "Custom Look"
      activeRecipe.isAtOrigin && activeShader == preset.shader && activeFinish == preset.finish -> preset.name
      !activeRecipe.isAtOrigin -> "${preset.name} · Tinted"
      else -> "${preset.name} · Remix"
    }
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
  val liveDragColors = liveDragColorsState.value
  val targetAtmosphere = remember(liveDragColors, surfaceSpec.atmosphere) {
    if (liveDragColors != null) CardPresets.atmosphereForColors(liveDragColors, surfaceSpec.finish) else surfaceSpec.atmosphere
  }

  val atmosphere = rememberAnimatedAtmosphere(targetAtmosphere, isLight = targetAtmosphere.isLight, fastFollow = liveDragColors != null)
  // A drag can cross between light and dark before it is let go, and the text has to switch together with the room.
  val heroSpec = remember(surfaceSpec, targetAtmosphere.isLight) {
    if (surfaceSpec.useDarkInk == targetAtmosphere.isLight) surfaceSpec else surfaceSpec.copy(useDarkInk = targetAtmosphere.isLight)
  }
  val (network, number) = DEMO_NETWORKS[networkIndex]
  val view = LocalView.current

  val shuffleSpinSpec = CardNestMotion.defaultSpatial<Float>()
  val handleShuffle = {
    haptics.confirm()
    activeSeed = (activeSeed + 0.85f) % 9.5f
    scope.launch {
      shuffleRotation.animateTo(shuffleRotation.value + 180f, shuffleSpinSpec)
    }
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

  val demoCard = remember(network, number, activeAppearance) {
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
      appearance = activeAppearance,
      createdAt = 0L,
      modifiedAt = 0L,
    )
  }

  val backgroundModifier = Modifier
    .fillMaxSize()
    .drawBehind {
      val bgBrush = Brush.verticalGradient(
        colors = listOf(atmosphere.stageTop.value, atmosphere.stageBottom.value),
      )

      val p = presetExpandProgress.value.coerceIn(0f, 1f)
      val bloomY = size.height * (0.34f - 0.24f * p)
      val stageBloom = Brush.radialGradient(
        colors = listOf(
          atmosphere.stageGlow.value.copy(alpha = 0.22f),
          atmosphere.stageGlow.value.copy(alpha = 0.07f),
          Color.Transparent,
        ),
        center = Offset(size.width * 0.5f, bloomY),
        radius = size.width * 0.85f,
      )

      drawRect(bgBrush)
      val twoTone = atmosphere.twoTone.value.coerceIn(0f, 1f)
      if (twoTone > 0.001f) {
        val start = atmosphere.stageStart.value
        val end = atmosphere.stageEnd.value
        drawRect(
          Brush.horizontalGradient(
            0f to start,
            0.5f to start.copy(alpha = 0f),
            0.5f to end.copy(alpha = 0f),
            1f to end,
          ),
          alpha = twoTone,
        )
      }
      drawRect(stageBloom)
    }

  val stageSizeSpec = CardNestMotion.defaultSpatial<IntSize>()
  val stageFadeSpec = CardNestMotion.fastEffects<Float>()
  val networkTrayExpanded = isNetworkTrayOpen && canShowNetworkTray && !isFlipped

  val baseTabHeight by animateDpAsState(
    targetValue = when (activeTab) {
      StudioTab.COLORS -> 304.dp
      StudioTab.PRESETS -> 166.dp
      StudioTab.SHADER, StudioTab.FINISH -> 160.dp
    },
    animationSpec = CardNestMotion.defaultSpatial<Dp>(),
    label = "dockStageBaseHeight",
  )
  val dockTopContentPad by animateDpAsState(
    targetValue = if (activeTab == StudioTab.PRESETS) 25.dp else 14.dp,
    animationSpec = CardNestMotion.defaultSpatial<Dp>(),
    label = "dockTopContentPad",
  )
  var modeBarHeightPx by remember { mutableIntStateOf(with(density) { 48.dp.roundToPx() }) }
  var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
  val heroFlipAngle = remember { Animatable(if (isFlipped) 180f else 0f) }
  var heroRestBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

  BoxWithConstraints(backgroundModifier.statusBarsPadding()) {
    val expandedStageHeight = (maxHeight - 256.dp).coerceIn(430.dp, 586.dp)
    val expandDragRangePx = with(density) { (expandedStageHeight - 166.dp).toPx().coerceAtLeast(200f) }
    val densityScale = density.density
    val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val heroSlotIdx = activePresetIdx - presetSpans[activePresetFamilyIdx].startIdx
    val gridGeometry = remember(maxWidth, expandedStageHeight) {
      ExpandedGridGeometry.compute(
        stageWidthDp = maxWidth.value.coerceAtLeast(320f),
        expandedUpperHeightDp = (expandedStageHeight.value - StackedDeckMath.STAGE_RAIL_AND_CHROME_DP).coerceAtLeast(340f),
      )
    }
    fun heroPose(p: Float): HandoverPose? {
      if (openMotion == OpenMotion.COVER || heroRestBoundsInRoot.width <= 1f || !presetStageBoundsHolder.hasBounds) return null
      val slot = presetStageBoundsHolder.slotPose(gridGeometry, heroSlotIdx, densityScale, dirSign)
      return presetStageBoundsHolder.heroPose(openMotion, slot, densityScale, p)
    }

    val compactDockNonNavHeightDp = dockTopContentPad + with(density) { modeBarHeightPx.toDp() } + 14.dp + baseTabHeight + 14.dp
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
        amount = { atmosphere.lightMix.value.coerceIn(0f, 1f) * (1f - OpeningMath.ramp(0f, 0.30f, presetExpandProgress.value)) },
      )

      // Layer 0: Top bar + resting hero layout slot + hero actions (completely stationary during Presets expand so hero never jitters).
      Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
        StudioTopBar(
          title = activeTitle,
          subtitle = "${activeShader.label()}  ·  ${activeFinish.label()}",
          networkLabel = network.displayName,
          isNetworkTrayOpen = networkTrayExpanded,
          showNetworkToggle = canShowNetworkTray,
          showCompactRemix = activeTab == StudioTab.COLORS,
          shuffleRotationProvider = { shuffleRotation.value },
          atmosphere = atmosphere,
          onLockNow = onLockNow,
          onShuffle = { handleShuffle() },
          onToggleNetworkTray = {
            haptics.segmentTick()
            if (isFlipped) {
              isFlipped = false
              isNetworkTrayOpen = true
            } else {
              isNetworkTrayOpen = !isNetworkTrayOpen
            }
          },
        )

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

          AnimatedVisibility(
            visible = activeTab != StudioTab.COLORS,
            modifier = Modifier.graphicsLayer {
              val p = presetExpandProgress.value.coerceIn(0f, 1f)
              alpha = (1f - (p / 0.25f).coerceIn(0f, 1f))
              translationY = -16.dp.toPx() * p
            },
            enter = expandVertically(stageSizeSpec) + fadeIn(stageFadeSpec),
            exit = shrinkVertically(stageSizeSpec) + fadeOut(stageFadeSpec),
          ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
              Spacer(Modifier.height(18.dp))

              HeroActionCluster(
                isMasked = isMasked,
                isFlipped = isFlipped,
                shuffleRotationProvider = { shuffleRotation.value },
                atmosphere = atmosphere,
                onToggleMask = {
                  if (isMasked) haptics.toggleOff() else haptics.toggleOn()
                  isMasked = !isMasked
                },
                onToggleFlip = {
                  haptics.threshold()
                  isFlipped = !isFlipped
                },
                onShuffle = { handleShuffle() },
              )

              AnimatedVisibility(isNetworkTrayOpen && !isFlipped, enter = expandVertically(stageSizeSpec) + fadeIn(stageFadeSpec), exit = shrinkVertically(stageSizeSpec) + fadeOut(stageFadeSpec)) {
                Column(Modifier.fillMaxWidth()) {
                  Spacer(Modifier.height(14.dp))

                  NetworkPickerRail(
                    selectedIndex = networkIndex,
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
        Spacer(Modifier.fillMaxWidth().navigationBarsPadding().height(compactDockNonNavHeightDp))
      }

      // Layer 1: Bottom-anchored StudioDock that expands smoothly upward to reveal full-height 2x4 family pages.
      Box(Modifier.align(Alignment.BottomCenter).zIndex(1f)) {
        StudioDock(
          demoCard = demoCard,
          isMasked = isMasked,
          activeTab = activeTab,
          activePresetId = activePresetId,
          selectedCardSpec = selectedCardSpec,
          isPresetEdited = isPresetEdited,
          presetExpandProgressProvider = { presetExpandProgress.value },
          baseTabHeight = baseTabHeight,
          topContentPad = dockTopContentPad,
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
          atmosphere = atmosphere,
          haptics = haptics,
          onModeBarHeightChange = { h -> if (h > 0 && h != modeBarHeightPx) modeBarHeightPx = h },
          onGestureActiveChange = { active -> isPresetGestureActive.value = active },
          onExpandDragDeltaPx = { dyPx ->
            val next = (presetExpandProgress.value - dyPx / expandDragRangePx).coerceIn(0f, 1f)
            scope.launch { presetExpandProgress.snapTo(next) }
          },
          onExpandDragEndPx = { vyPxPerSec ->
            val velocityProgress = -vyPxPerSec / expandDragRangePx
            val shouldExpand = when {
              velocityProgress > 1.25f -> true
              velocityProgress < -1.25f -> false
              else -> presetExpandProgress.value >= 0.35f
            }
            settlePresetExpand(shouldExpand, velocityProgress)
          },
          onTogglePresetExpand = {
            settlePresetExpand(presetExpandProgress.value < 0.5f)
          },
          onCollapsePresetExpand = {
            settlePresetExpand(false)
          },
          onSelectTab = {
            haptics.toggleOn()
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
              haptics.segmentTick()
              liveDragColorsState.value = null
              activeShader = shader
              activeRecipe = activeRecipe.withShader(shader)
            }
          },
          onSelectFinish = { finish ->
            if (finish != activeFinish) {
              haptics.segmentTick()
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
                val pose = if (p > 0.0005f) heroPose(p) else null
                if (pose == null) {
                  scaleX = StackedDeckMath.coveredHeroScale(p)
                } else {
                  translationX = pose.centerX - heroRestBoundsInRoot.center.x
                  translationY = pose.centerY - heroRestBoundsInRoot.center.y
                  scaleX = pose.width / heroRestBoundsInRoot.width
                }
                scaleY = scaleX
                alpha = OpeningMath.heroAlpha(openMotion, p)
              }
            }
          },
      ) {
        PresetCardShadow(RoundedCornerShape(22.dp), { atmosphere.lightMix.value }, sizeFactor = 2f) {
          OpeningMath.heroDockShadow(openMotion, presetExpandProgress.value.coerceIn(0f, 1f))
        }

        PaymentCard(
          card = demoCard,
          isMasked = isMasked,
          isFlipped = isFlipped,
          flipAngle = heroFlipAngle,
          surfaceSpec = heroSpec,
          tiltProvider = { tiltState.value },
          liveColorsProvider = { liveDragColorsState.value },
          snapToken = snapToken,
          animateSurface = !isPresetGestureActive.value && !isCatalogOpening && activeShader != CardShader.METALLIC,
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

    }
  }
}

// Just enough shade to lift a light card off the room. Its reach stays inside the gap above the buttons, so they are never
// shaded. Dark rooms have none: there it only looks like dirt.
@Composable
private fun HeroRoomShadow(spec: CardSurfaceSpec, restBounds: () -> Rect, flipDegrees: () -> Float, heroOffset: () -> HandoverPose?, amount: () -> Float) {
  val shade = remember(spec) { lerp(lerp(lerp(spec.color0, spec.color1, 0.5f), spec.color2, 0.33f), Color(0xFF2B2018), 0.62f) }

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
      .dropShadow(RoundedCornerShape(22.dp), Shadow(radius = 13.dp, spread = (-1).dp, color = shade.copy(alpha = 0.20f), offset = DpOffset(0.dp, 4.dp))),
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioTopBar(title: String, subtitle: String, networkLabel: String, isNetworkTrayOpen: Boolean, showNetworkToggle: Boolean, showCompactRemix: Boolean, shuffleRotationProvider: () -> Float, atmosphere: AnimatedAtmosphere, onLockNow: () -> Unit, onShuffle: () -> Unit, onToggleNetworkTray: () -> Unit) {
  val lockColors = Modifier.roomControlColors(atmosphere, x = 0.09f) { atmosphere.stageTop.value }
  val networkColors = Modifier.roomControlColors(atmosphere, x = 0.86f) { atmosphere.stageTop.value }

  val topBarSizeSpec = CardNestMotion.defaultSpatial<IntSize>()
  val topBarFadeSpec = CardNestMotion.fastEffects<Float>()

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
  val networkPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)

  Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Row(Modifier.weight(1f), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
      FilledTonalIconButton(onLockNow, iconShapes, lockColors.size(44.dp), colors = iconButtonColors) {
        Icon(
          painter = painterResource(R.drawable.ic_lock),
          contentDescription = "Lock vault",
          modifier = Modifier.size(18.dp),
        )
      }

      Column(Modifier.weight(1f)) {
        // The old line clears before the new one rises in, so two names never overlap.
        val textTransition: AnimatedContentTransitionScope<String>.() -> ContentTransform = {
          val enter = fadeIn(tween(190, delayMillis = 70)) + slideInVertically(tween(260, delayMillis = 70, easing = TITLE_EASING)) { it / 4 }
          val exit = fadeOut(tween(90)) + slideOutVertically(tween(90)) { -it / 8 }
          (enter togetherWith exit).using(SizeTransform(clip = false))
        }

        AnimatedContent(title, transitionSpec = textTransition, label = "presetTitle") { label ->
          Text(
            text = label,
            fontFamily = CardFonts.appUi,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            letterSpacing = 0.sp,
            color = Color.White,
            modifier = Modifier.roomInk { atmosphere.onStage.value },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        AnimatedContent(subtitle, transitionSpec = textTransition, label = "presetSubtitle") { sub ->
          Text(
            text = sub,
            fontFamily = CardFonts.appUi,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            letterSpacing = 0.005.em,
            color = Color.White,
            modifier = Modifier.roomInk { atmosphere.onStageMuted.value },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(Modifier.width(10.dp))

    Row(networkColors, Arrangement.Start, Alignment.CenterVertically) {
      AnimatedVisibility(showCompactRemix, enter = expandHorizontally(topBarSizeSpec) + fadeIn(topBarFadeSpec), exit = shrinkHorizontally(topBarSizeSpec) + fadeOut(topBarFadeSpec)) {
        val shuffleModifier = if (showNetworkToggle) Modifier.padding(end = 8.dp).size(44.dp) else Modifier.size(44.dp)
        FilledTonalIconButton(onShuffle, iconShapes, shuffleModifier, colors = iconButtonColors) {
          Icon(
            painter = painterResource(R.drawable.ic_shuffle),
            contentDescription = "Remix shader",
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = shuffleRotationProvider() },
          )
        }
      }

      AnimatedVisibility(showNetworkToggle, enter = expandHorizontally(topBarSizeSpec) + fadeIn(topBarFadeSpec), exit = shrinkHorizontally(topBarSizeSpec) + fadeOut(topBarFadeSpec)) {
        ToggleButton(isNetworkTrayOpen, { onToggleNetworkTray() }, shapes = networkToggleShapes, colors = networkToggleColors, contentPadding = networkPadding) {
          Text(
            text = networkLabel,
            fontFamily = CardFonts.appUi,
            fontWeight = CardFonts.UI_ACTIVE_WEIGHT,
            fontSize = 13.sp,
            letterSpacing = 0.015.em,
            maxLines = 1,
          )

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NetworkPickerRail(selectedIndex: Int, atmosphere: AnimatedAtmosphere, onSelect: (Int) -> Unit) {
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

  LazyRow(Modifier.fillMaxWidth().roomControlColors(atmosphere) { heroBackdrop(atmosphere) }, contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
  val maskInteraction = remember { MutableInteractionSource() }
  val flipInteraction = remember { MutableInteractionSource() }
  val shuffleInteraction = remember { MutableInteractionSource() }

  val labelFadeSpec = CardNestMotion.fastEffects<Float>()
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

  val labelTransition: AnimatedContentTransitionScope<String>.() -> ContentTransform = {
    (fadeIn(labelFadeSpec) togetherWith fadeOut(labelFadeSpec)).using(SizeTransform(clip = false))
  }

  ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    customItem(
      buttonGroupContent = {
        val maskModifier = Modifier.height(54.dp).animateWidth(maskInteraction).roomControlColors(atmosphere, x = 0.24f) { heroBackdrop(atmosphere) }.semantics { stateDescription = if (isMasked) "Card numbers masked" else "Card numbers visible" }
        ToggleButton(isMasked, { onToggleMask() }, maskModifier, shapes = maskShapes, colors = maskColors, contentPadding = sidePadding, interactionSource = maskInteraction) {
          AnimatedMorphIcon(
            active = isMasked,
            idleIconRes = R.drawable.ic_eye,
            activeIconRes = R.drawable.ic_eye_off,
            contentDescription = null,
            tint = if (isMasked) ControlInk.ON_ACTIVE else ControlInk.ON_TONAL,
            modifier = Modifier.size(18.dp),
          )

          Spacer(Modifier.width(8.dp))

          AnimatedContent(if (isMasked) "Reveal" else "Mask", transitionSpec = labelTransition, label = "maskLabel") { label ->
            Text(
              text = label,
              fontFamily = CardFonts.appUi,
              fontWeight = CardFonts.UI_ACTIVE_WEIGHT,
              fontSize = 13.5.sp,
              letterSpacing = 0.015.em,
              softWrap = false,
              maxLines = 1,
            )
          }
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
        val flipModifier = Modifier.height(58.dp).animateWidth(flipInteraction).roomControlColors(atmosphere) { heroBackdrop(atmosphere) }.semantics { stateDescription = if (isFlipped) "Showing card back" else "Showing card front" }
        ToggleButton(isFlipped, { onToggleFlip() }, flipModifier, shapes = flipShapes, colors = flipColors, contentPadding = flipPadding, interactionSource = flipInteraction) {
          Icon(
            painter = painterResource(R.drawable.ic_flip),
            contentDescription = null,
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = flipIconRotation },
          )

          Spacer(Modifier.width(9.dp))

          AnimatedContent(if (isFlipped) "Front" else "Flip", transitionSpec = labelTransition, label = "flipLabel") { label ->
            Text(
              text = label,
              fontFamily = CardFonts.appUi,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              letterSpacing = 0.01.em,
              softWrap = false,
              maxLines = 1,
            )
          }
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
        FilledTonalButton(onShuffle, sideShapes, Modifier.height(54.dp).animateWidth(shuffleInteraction).roomControlColors(atmosphere, x = 0.76f) { heroBackdrop(atmosphere) }, colors = sideColors, contentPadding = sidePadding, interactionSource = shuffleInteraction) {
          Icon(
            painter = painterResource(R.drawable.ic_shuffle),
            contentDescription = "Remix shader",
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = shuffleRotationProvider() },
          )

          Spacer(Modifier.width(8.dp))

          Text(
            text = "Remix",
            fontFamily = CardFonts.appUi,
            fontWeight = CardFonts.UI_ACTIVE_WEIGHT,
            fontSize = 13.5.sp,
            letterSpacing = 0.015.em,
            softWrap = false,
            maxLines = 1,
          )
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioDock(demoCard: CardRecord, isMasked: Boolean, activeTab: StudioTab, activePresetId: String?, selectedCardSpec: CardSurfaceSpec, isPresetEdited: Boolean, presetExpandProgressProvider: () -> Float, baseTabHeight: Dp, topContentPad: Dp, expandedPresetStageHeight: Dp, expandedPresetPagePos: Animatable<Float, AnimationVector1D>, presetStageBoundsHolder: PresetStageBoundsHolder, openMotionProvider: () -> OpenMotion, activeShader: CardShader, activeFinish: CardFinish, activeRecipe: CardColorRecipe, activeSeed: Float, surfaceSpec: CardSurfaceSpec, tiltProvider: () -> Offset, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, onModeBarHeightChange: (Int) -> Unit, onGestureActiveChange: (Boolean) -> Unit, onExpandDragDeltaPx: (Float) -> Unit, onExpandDragEndPx: (Float) -> Unit, onTogglePresetExpand: () -> Unit, onCollapsePresetExpand: () -> Unit, onSelectTab: (StudioTab) -> Unit, onSelectPreset: (CardPreset) -> Unit, onResetPreset: () -> Unit, onSelectShader: (CardShader) -> Unit, onSelectFinish: (CardFinish) -> Unit, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val dockShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

  val tabSlideSpec = CardNestMotion.defaultSpatial<IntOffset>()
  val tabFadeSpec = CardNestMotion.fastEffects<Float>()
  val viewConfig = LocalViewConfiguration.current
  val density = LocalDensity.current
  val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
  val scope = rememberCoroutineScope()
  val currentOnExpandDelta by rememberUpdatedState(onExpandDragDeltaPx)
  val currentOnExpandEnd by rememberUpdatedState(onExpandDragEndPx)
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
      val targetH = (baseTabHeight.toPx() + extraExpandPx).roundToInt().coerceAtLeast(1)
      val childConstraints = constraints.copy(minHeight = targetH, maxHeight = targetH)
      val placeable = measurable.measure(childConstraints)
      layout(placeable.width, targetH) {
        placeable.place(0, 0)
      }
    }

  val dockTopInRootY = remember { mutableFloatStateOf(0f) }
  val dockChromeVerticalDragModifier = if (activeTab == StudioTab.PRESETS) {
    Modifier.pointerInput(Unit) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val expandedAtStart = presetExpandProgressProvider() >= 0.5f
        val startX = down.position.x
        val startScreenY = dockTopInRootY.floatValue + down.position.y
        var prevScreenY = startScreenY
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, startScreenY))
        var verticalMorphMode = false
        var completedCleanly = false

        try {
          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            val curScreenY = dockTopInRootY.floatValue + change.position.y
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
              val validDirection = if (expandedAtStart) dyFromStart > 0f else dyFromStart < 0f
              if (validDirection && abs(dyFromStart) >= viewConfig.touchSlop && abs(dyFromStart) > totalDx * 1.15f) {
                verticalMorphMode = true
                currentOnGestureActive(true)
              } else if (totalDx >= viewConfig.touchSlop && totalDx > abs(dyFromStart)) {
                break
              }
            }

            if (verticalMorphMode) {
              velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, curScreenY))
              currentOnExpandDelta(dyScreen)
              change.consume()
            }
          }
        } finally {
          if (verticalMorphMode) {
            currentOnGestureActive(false)
            val vy = if (completedCleanly) velocityTracker.calculateVelocity().y else 0f
            currentOnExpandEnd(vy)
          }
        }
      }
    }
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
      Column(Modifier.fillMaxWidth().padding(top = topContentPad, bottom = 14.dp)) {
        Box(Modifier.fillMaxWidth().onSizeChanged { onModeBarHeightChange(it.height) }) {
          StudioModeButtonGroup(
            activeTab = activeTab,
            atmosphere = atmosphere,
            onSelectTab = onSelectTab,
          )
        }

        Spacer(Modifier.height(14.dp))

        val tabTransition: AnimatedContentTransitionScope<StudioTab>.() -> ContentTransform = {
          val leavingExpandedPresets = initialState == StudioTab.PRESETS && presetExpandProgressProvider() > 0.05f
          val contentTransform = if (leavingExpandedPresets) {
            fadeIn(tween(150)) togetherWith fadeOut(tween(90))
          } else {
            val forward = targetState.ordinal >= initialState.ordinal
            val sign = if (forward) 1 else -1
            (slideInHorizontally(tabSlideSpec) { sign * it / 8 } + fadeIn(tabFadeSpec)) togetherWith
              (slideOutHorizontally(tabSlideSpec) { -sign * it / 8 } + fadeOut(tabFadeSpec))
          }
          // Disable AnimatedContent's default SizeTransform so it never fights dynamicStageHeightModifier or centers oversized children over the tabs!
          contentTransform.using(null)
        }

        AnimatedContent(activeTab, dynamicStageHeightModifier, tabTransition, label = "studioDockStage") { tab ->
          when (tab) {
            StudioTab.PRESETS -> PresetStudioStage(
              demoCard = demoCard,
              isMasked = isMasked,
              selectedPresetId = activePresetId,
              selectedSpec = selectedCardSpec,
              isEdited = isPresetEdited,
              expandProgressProvider = presetExpandProgressProvider,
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
              onCollapseExpand = onCollapsePresetExpand,
              onSelectPreset = onSelectPreset,
              onResetPreset = onResetPreset,
            )

            StudioTab.SHADER -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
              Box(
                Modifier
                  .fillMaxWidth()
                  .height(160.dp)
                  .graphicsLayer { alpha = 1f - (presetExpandProgressProvider() / 0.35f).coerceIn(0f, 1f) },
              ) {
                ShaderVisualRail(
                  selectedShader = activeShader,
                  activeRecipe = activeRecipe,
                  seed = activeSeed,
                  useDarkInk = surfaceSpec.useDarkInk,
                  atmosphere = atmosphere,
                  haptics = haptics,
                  onSelect = onSelectShader,
                )
              }
            }

            StudioTab.FINISH -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
              Box(
                Modifier
                  .fillMaxWidth()
                  .height(160.dp)
                  .graphicsLayer { alpha = 1f - (presetExpandProgressProvider() / 0.35f).coerceIn(0f, 1f) },
              ) {
                FinishTactileRuler(
                  selectedFinish = activeFinish,
                  baseSpec = surfaceSpec,
                  atmosphere = atmosphere,
                  haptics = haptics,
                  onSelect = onSelectFinish,
                )
              }
            }

            StudioTab.COLORS -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
              Box(
                Modifier
                  .fillMaxWidth()
                  .height(304.dp)
                  .graphicsLayer { alpha = 1f - (presetExpandProgressProvider() / 0.35f).coerceIn(0f, 1f) },
              ) {
                MoodPadInstrument(
                  recipe = activeRecipe,
                  tonalContainer = atmosphere.tonalContainer.value,
                  onTonalContainer = atmosphere.onTonalContainer.value,
                  activeContainer = atmosphere.activeContainer.value,
                  onActiveContainer = atmosphere.onActiveContainer.value,
                  onStage = atmosphere.onStage.value,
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
                  currentOnGestureActive(false)
                  if (moved) {
                    val vy = if (completedCleanly) velocityTracker.calculateVelocity().y else 0f
                    currentOnExpandEnd(vy)
                  } else if (completedCleanly) {
                    currentOnToggleExpand()
                  }
                }
              }
            },
          contentAlignment = Alignment.TopCenter,
        ) {
          Spacer(
            Modifier
              .padding(top = 10.dp)
              .size(width = 36.dp, height = 3.5.dp)
              .graphicsLayer {
                alpha = 0.26f + 0.14f * presetExpandProgressProvider()
              }
              .clip(CircleShape)
              .drawBehind { drawRect(atmosphere.onStageMuted.value) },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioModeButtonGroup(activeTab: StudioTab, atmosphere: AnimatedAtmosphere, onSelectTab: (StudioTab) -> Unit) {
  val tabs = StudioTab.entries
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
              text = tab.label,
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
            text = { Text(tab.label) },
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
private fun ShaderVisualRail(selectedShader: CardShader, activeRecipe: CardColorRecipe, seed: Float, useDarkInk: Boolean, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, onSelect: (CardShader) -> Unit) {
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
    onSelect = onSelect,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinishTactileRuler(selectedFinish: CardFinish, baseSpec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, onSelect: (CardFinish) -> Unit) {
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
    onSelect = onSelect,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> CalibratedSpecimenRuler(items: List<T>, selectedItem: T, specimenSpecs: List<CardSurfaceSpec>, labelOf: (T) -> String, selectedPolygon: RoundedPolygon, useDarkInk: Boolean, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, restingTilt: Offset, magnify: Float, semanticCategory: String, onSelect: (T) -> Unit) {
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
  val viewConfig = LocalViewConfiguration.current
  val textMeasurer = rememberTextMeasurer()
  val morph = remember(selectedPolygon) { Morph(MaterialShapes.Square, selectedPolygon) }
  val restingShape = remember(morph) { MorphPolygonShape(morph, 0f) }

  val onStage = atmosphere.onStage.value
  val onStageMuted = atmosphere.onStageMuted.value
  val themedAccent = deriveThemedSelectionAccent(atmosphere.stageGlow.value, useDarkInk)
  val restingHairline = if (useDarkInk) Color.Black.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.10f)
  val activeBorderWidth = 1.5.dp

  val currentSelected by rememberUpdatedState(selectedItem)
  val currentOnSelect by rememberUpdatedState(onSelect)
  val snapSpec = CardNestMotion.defaultSpatial<Float>()

  val scrollIndex = remember(items.size) { Animatable(items.indexOf(selectedItem).coerceAtLeast(0).toFloat()) }
  val isDragging = remember { mutableStateOf(false) }

  LaunchedEffect(selectedItem) {
    val target = items.indexOf(selectedItem).coerceAtLeast(0).toFloat()
    if (!isDragging.value && abs(scrollIndex.targetValue - target) > 0.01f) {
      scrollIndex.animateTo(target, snapSpec)
    }
  }

  val majorStepPx = with(density) { 98.dp.toPx() }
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
            onSelect(items[selectedIdx - 1])
            true
          },
        )
      }
      if (selectedIdx < items.lastIndex) {
        add(
          CustomAccessibilityAction("Next") {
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
        var lastDispatched = currentSelected
        var lastQuarter = (scrollIndex.value * 4f).roundToInt()
        var lastMajor = scrollIndex.value.roundToInt().coerceIn(0, items.lastIndex)
        var rawPosition = scrollIndex.value
        val startX = down.position.x
        val startY = down.position.y
        val trackWidth = size.width.toFloat().coerceAtLeast(1f)

        isDragging.value = true
        scope.launch { scrollIndex.stop() }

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
              }
            }

            if (moved) {
              velocityTracker.addPointerInputChange(change)
              if (abs(dx) > 0.5f) {
                lastMoveUptimeMillis = change.uptimeMillis
              }
              rawPosition -= (dx * dirSign) / majorStepPx
              val clamped = when {
                rawPosition < 0f -> rawPosition * 0.22f
                rawPosition > items.lastIndex.toFloat() -> items.lastIndex.toFloat() + (rawPosition - items.lastIndex.toFloat()) * 0.22f
                else -> rawPosition
              }
              scope.launch { scrollIndex.snapTo(clamped) }

              val bounded = clamped.coerceIn(0f, items.lastIndex.toFloat())
              val nextQuarter = (bounded * 4f).roundToInt()
              val nextMajor = bounded.roundToInt().coerceIn(0, items.lastIndex)

              if (nextMajor != lastMajor) {
                lastMajor = nextMajor
                lastQuarter = nextQuarter
                val nextItem = items[nextMajor]
                if (nextItem != lastDispatched) {
                  lastDispatched = nextItem
                  currentOnSelect(nextItem)
                }
              } else if (nextQuarter != lastQuarter) {
                lastQuarter = nextQuarter
                haptics.sliderTick(progress = 0.08f, velocityFactor = 0.08f)
              }

              change.consume()
            }
          }
        } finally {
          isDragging.value = false
          val targetIdx = if (!completedCleanly || cancelledByVertical) {
            items.indexOf(lastDispatched).coerceIn(0, items.lastIndex)
          } else if (!moved) {
            val offsetFromCenter = ((startX - trackWidth * 0.5f) * dirSign) / majorStepPx
            (scrollIndex.value + offsetFromCenter).roundToInt().coerceIn(0, items.lastIndex)
          } else {
            val heldStill = releaseUptimeMillis - lastMoveUptimeMillis > 80L
            val vx = if (heldStill) 0f else velocityTracker.calculateVelocity().x
            val projected = scrollIndex.value - ((vx * dirSign) / majorStepPx) * 0.16f
            projected.roundToInt().coerceIn(0, items.lastIndex)
          }

          if (completedCleanly && !cancelledByVertical) {
            val nextItem = items[targetIdx]
            if (nextItem != lastDispatched) {
              lastDispatched = nextItem
              currentOnSelect(nextItem)
            }
          }
          scope.launch { scrollIndex.animateTo(targetIdx.toFloat(), snapSpec) }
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
                val scale = 1f + easedProx * 0.13f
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
                  val strokeColor = lerp(restingHairline, themedAccent, easedProx)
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
        color = themedAccent,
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

private fun CardShader.label(): String = when (this) {
  CardShader.MESH -> "Mesh"
  CardShader.HORIZON -> "Horizon"
  CardShader.ORBS -> "Orbs"
  CardShader.FLUID -> "Liquid"
  CardShader.METALLIC -> "Metallic"
}

private fun CardFinish.label(): String = when (this) {
  CardFinish.ANODIZED_GRAIN -> "Anodized"
  CardFinish.SATIN_MATTE -> "Satin Matte"
  CardFinish.BRUSHED_METAL -> "Brushed"
  CardFinish.SUNBURST -> "Sunburst"
  CardFinish.LIQUID_GLASS -> "Crystal"
  CardFinish.FROSTED_GLASS -> "Frosted"
  CardFinish.FROSTED_PEARL -> "Pearl"
  CardFinish.MICRO_WEAVE -> "Weave"
}
