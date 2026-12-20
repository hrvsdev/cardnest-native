package app.cardnest.ui.screens.showcase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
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
import app.cardnest.ui.components.card.PresetCollection
import app.cardnest.ui.components.card.finishSpecimenSurface
import app.cardnest.ui.motion.AnimatedMorphIcon
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.MorphPolygonShape
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.motion.rememberTiltOffset
import app.cardnest.ui.theme.CardFonts
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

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
)

@Composable
private fun rememberAnimatedAtmosphere(target: CardAtmosphere, fastFollow: Boolean): AnimatedAtmosphere {
  val spec = remember(fastFollow) {
    spring<Color>(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = if (fastFollow) 850f else 140f,
    )
  }

  val stageTop = animateColorAsState(target.stageTop, spec, label = "atStageTop")
  val stageBottom = animateColorAsState(target.stageBottom, spec, label = "atStageBottom")
  val stageGlow = animateColorAsState(target.stageGlow, spec, label = "atStageGlow")
  val dockSurface = animateColorAsState(target.dockSurface, spec, label = "atDockSurface")
  val tonalContainer = animateColorAsState(target.tonalContainer, spec, label = "atTonal")
  val onTonalContainer = animateColorAsState(target.onTonalContainer, spec, label = "atOnTonal")
  val activeContainer = animateColorAsState(target.activeContainer, spec, label = "atActive")
  val onActiveContainer = animateColorAsState(target.onActiveContainer, spec, label = "atOnActive")
  val onStage = animateColorAsState(target.onStage, spec, label = "atOnStage")
  val onStageMuted = animateColorAsState(target.onStageMuted, spec, label = "atOnStageMuted")

  return remember(stageTop, stageBottom, stageGlow, dockSurface, tonalContainer, onTonalContainer, activeContainer, onActiveContainer, onStage, onStageMuted) {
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
    )
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CardShowcaseScreen(onLockNow: () -> Unit) {
  val haptics = rememberCardNestHaptics()
  val scope = rememberCoroutineScope()
  val initialPreset = remember { CardPresets.all.first() }

  var activePresetId by remember { mutableStateOf<String?>(initialPreset.id) }
  var selectedCollection by remember { mutableStateOf<PresetCollection?>(null) }
  var isTintOpen by remember { mutableStateOf(false) }
  var isGalleryOpen by remember { mutableStateOf(false) }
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

  val activeColors = remember(activeRecipe) { activeRecipe.evaluateColors() }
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
  val liveDragColors = liveDragColorsState.value
  val targetAtmosphere = remember(liveDragColors, surfaceSpec.atmosphere) {
    if (liveDragColors != null) CardPresets.atmosphereForColors(liveDragColors) else surfaceSpec.atmosphere
  }

  val atmosphere = rememberAnimatedAtmosphere(targetAtmosphere, fastFollow = liveDragColors != null)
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

  DisposableEffect(view, surfaceSpec.useDarkInk) {
    val window = view.context.findActivity()?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    val previousLightStatus = controller?.isAppearanceLightStatusBars
    val previousLightNav = controller?.isAppearanceLightNavigationBars

    controller?.isAppearanceLightStatusBars = surfaceSpec.useDarkInk
    controller?.isAppearanceLightNavigationBars = surfaceSpec.useDarkInk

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

      val stageBloom = Brush.radialGradient(
        colors = listOf(
          atmosphere.stageGlow.value.copy(alpha = 0.20f),
          atmosphere.stageGlow.value.copy(alpha = 0.06f),
          Color.Transparent,
        ),
        center = Offset(size.width * 0.5f, size.height * 0.34f),
        radius = size.width * 0.85f,
      )

      drawRect(bgBrush)
      drawRect(stageBloom)
    }

  val stageSizeSpec = CardNestMotion.defaultSpatial<IntSize>()
  val stageFadeSpec = CardNestMotion.fastEffects<Float>()
  val canShowNetworkTray = activeTab != StudioTab.COLORS
  val networkTrayExpanded = isNetworkTrayOpen && canShowNetworkTray && !isFlipped

  Column(backgroundModifier.statusBarsPadding(), Arrangement.SpaceBetween) {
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
      Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        PaymentCard(
          card = demoCard,
          isMasked = isMasked,
          isFlipped = isFlipped,
          surfaceSpec = surfaceSpec,
          tiltProvider = { tiltState.value },
          liveColorsProvider = { liveDragColorsState.value },
          snapToken = snapToken,
          animateSurface = true,
          onFlipToggle = { isFlipped = !isFlipped },
        )
      }

      AnimatedVisibility(activeTab != StudioTab.COLORS, enter = expandVertically(stageSizeSpec) + fadeIn(stageFadeSpec), exit = shrinkVertically(stageSizeSpec) + fadeOut(stageFadeSpec)) {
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

    StudioDock(
      activeTab = activeTab,
      selectedCollection = selectedCollection,
      activePresetId = activePresetId,
      isTintOpen = isTintOpen,
      activeShader = activeShader,
      activeFinish = activeFinish,
      activeRecipe = activeRecipe,
      activeSeed = activeSeed,
      surfaceSpec = surfaceSpec,
      atmosphere = atmosphere,
      haptics = haptics,
      onSelectTab = {
        haptics.toggleOn()
        liveDragColorsState.value = null
        activeTab = it
      },
      onSelectCollection = { selectedCollection = it },
      onToggleTint = {
        liveDragColorsState.value = null
        isTintOpen = !isTintOpen
      },
      onOpenGallery = {
        liveDragColorsState.value = null
        isGalleryOpen = true
      },
      onSelectPreset = { preset ->
        liveDragColorsState.value = null
        activePresetId = preset.id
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

  if (isGalleryOpen) {
    PresetGallerySheet(
      selectedPresetId = activePresetId,
      dockSurface = atmosphere.dockSurface.value,
      tonalContainer = atmosphere.tonalContainer.value,
      onTonalContainer = atmosphere.onTonalContainer.value,
      activeContainer = atmosphere.activeContainer.value,
      onActiveContainer = atmosphere.onActiveContainer.value,
      onStage = atmosphere.onStage.value,
      onStageMuted = atmosphere.onStageMuted.value,
      finishLabel = { it.label() },
      shaderLabel = { it.label() },
      onSelectPreset = { preset ->
        liveDragColorsState.value = null
        activePresetId = preset.id
        selectedCollection = preset.collection
        activeShader = preset.shader
        activeFinish = preset.finish
        activeRecipe = CardColorRecipe.fromColors(preset.colors, preset.shader, fallbackHue = activeRecipe.coordinates.hue)
        activeSeed = preset.seed
        activeGrain = preset.grain
      },
      onDismiss = { isGalleryOpen = false },
    )
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioTopBar(title: String, subtitle: String, networkLabel: String, isNetworkTrayOpen: Boolean, showNetworkToggle: Boolean, showCompactRemix: Boolean, shuffleRotationProvider: () -> Float, atmosphere: AnimatedAtmosphere, onLockNow: () -> Unit, onShuffle: () -> Unit, onToggleNetworkTray: () -> Unit) {
  val tonal = atmosphere.tonalContainer.value
  val onTonal = atmosphere.onTonalContainer.value
  val active = atmosphere.activeContainer.value
  val onActive = atmosphere.onActiveContainer.value
  val onStage = atmosphere.onStage.value
  val onStageMuted = atmosphere.onStageMuted.value

  val topBarSizeSpec = CardNestMotion.defaultSpatial<IntSize>()
  val topBarFadeSpec = CardNestMotion.fastEffects<Float>()
  val textFadeSpec = CardNestMotion.defaultEffects<Float>()

  val chevronRotation by animateFloatAsState(
    targetValue = if (isNetworkTrayOpen) 180f else 0f,
    animationSpec = CardNestMotion.fastSpatial(),
    label = "networkChevronRotation",
  )

  val iconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = tonal,
    contentColor = onTonal,
  )

  val networkContentColor = if (isNetworkTrayOpen) onActive else onTonal
  val networkToggleColors = ToggleButtonDefaults.colors(
    containerColor = tonal,
    contentColor = onTonal,
    checkedContainerColor = active,
    checkedContentColor = onActive,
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
      FilledTonalIconButton(onLockNow, iconShapes, Modifier.size(44.dp), colors = iconButtonColors) {
        Icon(
          painter = painterResource(R.drawable.ic_lock),
          contentDescription = "Lock vault",
          modifier = Modifier.size(18.dp),
        )
      }

      Column(Modifier.weight(1f)) {
        val textTransition: AnimatedContentTransitionScope<String>.() -> ContentTransform = {
          (fadeIn(textFadeSpec) togetherWith fadeOut(topBarFadeSpec)).using(SizeTransform(clip = false))
        }

        AnimatedContent(title, transitionSpec = textTransition, label = "presetTitle") { label ->
          Text(
            text = label,
            fontFamily = CardFonts.appUi,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            letterSpacing = 0.sp,
            color = onStage,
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
            color = onStageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(Modifier.width(10.dp))

    Row(Modifier, Arrangement.Start, Alignment.CenterVertically) {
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
    containerColor = atmosphere.tonalContainer.value,
    contentColor = atmosphere.onTonalContainer.value,
    checkedContainerColor = atmosphere.activeContainer.value,
    checkedContentColor = atmosphere.onActiveContainer.value,
  )

  val toggleShapes = ToggleButtonShapes(
    shape = CircleShape,
    pressedShape = RoundedCornerShape(12.dp),
    checkedShape = RoundedCornerShape(12.dp),
  )

  val chipPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)

  LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

  val tonal = atmosphere.tonalContainer.value
  val onTonal = atmosphere.onTonalContainer.value
  val active = atmosphere.activeContainer.value
  val onActive = atmosphere.onActiveContainer.value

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
    containerColor = tonal,
    contentColor = onTonal,
    checkedContainerColor = active,
    checkedContentColor = onActive,
  )

  val flipColors = ToggleButtonDefaults.colors(
    containerColor = active,
    contentColor = onActive,
    checkedContainerColor = active,
    checkedContentColor = onActive,
  )

  val sideColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = tonal,
    contentColor = onTonal,
  )

  val labelTransition: AnimatedContentTransitionScope<String>.() -> ContentTransform = {
    (fadeIn(labelFadeSpec) togetherWith fadeOut(labelFadeSpec)).using(SizeTransform(clip = false))
  }

  ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    customItem(
      buttonGroupContent = {
        val maskModifier = Modifier.height(54.dp).animateWidth(maskInteraction).semantics { stateDescription = if (isMasked) "Card numbers masked" else "Card numbers visible" }
        ToggleButton(isMasked, { onToggleMask() }, maskModifier, shapes = maskShapes, colors = maskColors, contentPadding = sidePadding, interactionSource = maskInteraction) {
          AnimatedMorphIcon(
            active = isMasked,
            idleIconRes = R.drawable.ic_eye,
            activeIconRes = R.drawable.ic_eye_off,
            contentDescription = null,
            tint = if (isMasked) onActive else onTonal,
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
        val flipModifier = Modifier.height(58.dp).animateWidth(flipInteraction).semantics { stateDescription = if (isFlipped) "Showing card back" else "Showing card front" }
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
        FilledTonalButton(onShuffle, sideShapes, Modifier.height(54.dp).animateWidth(shuffleInteraction), colors = sideColors, contentPadding = sidePadding, interactionSource = shuffleInteraction) {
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
private fun StudioDock(activeTab: StudioTab, selectedCollection: PresetCollection?, activePresetId: String?, isTintOpen: Boolean, activeShader: CardShader, activeFinish: CardFinish, activeRecipe: CardColorRecipe, activeSeed: Float, surfaceSpec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics, onSelectTab: (StudioTab) -> Unit, onSelectCollection: (PresetCollection?) -> Unit, onToggleTint: () -> Unit, onOpenGallery: () -> Unit, onSelectPreset: (CardPreset) -> Unit, onSelectShader: (CardShader) -> Unit, onSelectFinish: (CardFinish) -> Unit, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val dockShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
  val stageHeight by animateDpAsState(
    targetValue = when (activeTab) {
      StudioTab.PRESETS -> 174.dp
      StudioTab.COLORS -> 304.dp
      StudioTab.SHADER, StudioTab.FINISH -> 160.dp
    },
    animationSpec = CardNestMotion.defaultSpatial<Dp>(),
    label = "dockStageHeight",
  )

  val tabSlideSpec = CardNestMotion.defaultSpatial<IntOffset>()
  val tabFadeSpec = CardNestMotion.fastEffects<Float>()

  Surface(color = atmosphere.dockSurface.value, shape = dockShape, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 14.dp, bottom = 16.dp)) {
      StudioModeButtonGroup(
        activeTab = activeTab,
        atmosphere = atmosphere,
        onSelectTab = onSelectTab,
      )

      Spacer(Modifier.height(14.dp))

      val tabTransition: AnimatedContentTransitionScope<StudioTab>.() -> ContentTransform = {
        val forward = targetState.ordinal >= initialState.ordinal
        val sign = if (forward) 1 else -1
        (slideInHorizontally(tabSlideSpec) { sign * it / 8 } + fadeIn(tabFadeSpec)) togetherWith
          (slideOutHorizontally(tabSlideSpec) { -sign * it / 8 } + fadeOut(tabFadeSpec))
      }

      AnimatedContent(activeTab, Modifier.fillMaxWidth().height(stageHeight), tabTransition, label = "studioDockStage") { tab ->
        when (tab) {
          StudioTab.PRESETS -> PresetStudioStage(
            selectedCollection = selectedCollection,
            selectedPresetId = activePresetId,
            isTintOpen = isTintOpen,
            recipe = activeRecipe,
            tonalContainer = atmosphere.tonalContainer.value,
            onTonalContainer = atmosphere.onTonalContainer.value,
            activeContainer = atmosphere.activeContainer.value,
            onActiveContainer = atmosphere.onActiveContainer.value,
            onStage = atmosphere.onStage.value,
            onStageMuted = atmosphere.onStageMuted.value,
            onSelectCollection = onSelectCollection,
            onSelectPreset = onSelectPreset,
            onToggleTint = onToggleTint,
            onOpenGallery = onOpenGallery,
            onLiveRecipeChange = onLiveRecipeChange,
            onCommitRecipe = onCommitRecipe,
            onCancelGesture = onCancelGesture,
          )

          StudioTab.SHADER -> ShaderVisualRail(
            selectedShader = activeShader,
            activeRecipe = activeRecipe,
            seed = activeSeed,
            useDarkInk = surfaceSpec.useDarkInk,
            atmosphere = atmosphere,
            haptics = haptics,
            onSelect = onSelectShader,
          )

          StudioTab.FINISH -> FinishTactileRuler(
            selectedFinish = activeFinish,
            baseSpec = surfaceSpec,
            atmosphere = atmosphere,
            haptics = haptics,
            onSelect = onSelectFinish,
          )

          StudioTab.COLORS -> MoodPadInstrument(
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
    containerColor = atmosphere.tonalContainer.value,
    contentColor = atmosphere.onTonalContainer.value,
    checkedContainerColor = atmosphere.activeContainer.value,
    checkedContentColor = atmosphere.onActiveContainer.value,
  )

  ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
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

private fun deriveThemedSelectionAccent(glow: Color, useDarkInk: Boolean): Color {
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
