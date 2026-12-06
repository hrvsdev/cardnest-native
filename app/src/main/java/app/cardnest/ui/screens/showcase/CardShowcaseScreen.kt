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
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.graphics.shapes.Morph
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
import app.cardnest.ui.components.card.cardShaderSurface
import app.cardnest.ui.motion.AnimatedMorphIcon
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.MorphPolygonShape
import app.cardnest.ui.motion.rememberCardNestHaptics
import app.cardnest.ui.motion.rememberTiltOffset
import app.cardnest.ui.motion.tactilePress
import app.cardnest.ui.theme.CardFonts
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

  val handleShuffle = {
    haptics.confirm()
    activeSeed = (activeSeed + 0.85f) % 9.5f
    scope.launch {
      shuffleRotation.animateTo(shuffleRotation.value + 180f, CardNestMotion.spatialBouncySpring())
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

      AnimatedVisibility(activeTab != StudioTab.COLORS, enter = expandVertically(CardNestMotion.spatialBouncySpring()) + fadeIn(tween(180)), exit = shrinkVertically(CardNestMotion.visualEffectSpring()) + fadeOut(tween(120))) {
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

          AnimatedVisibility(isNetworkTrayOpen && !isFlipped, enter = expandVertically(CardNestMotion.spatialBouncySpring()) + fadeIn(tween(160)), exit = shrinkVertically(CardNestMotion.visualEffectSpring()) + fadeOut(tween(110))) {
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
      surfaceSpec = surfaceSpec,
      atmosphere = atmosphere,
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
        liveDragColorsState.value = null
        activeShader = shader
        activeRecipe = activeRecipe.withShader(shader)
      },
      onSelectFinish = { finish ->
        liveDragColorsState.value = null
        activeFinish = finish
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

  val chevronRotation by animateFloatAsState(
    targetValue = if (isNetworkTrayOpen) 180f else 0f,
    animationSpec = CardNestMotion.spatialBouncySpring(),
    label = "networkChevronRotation",
  )

  val iconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = tonal,
    contentColor = onTonal,
  )

  val networkContentColor = if (isNetworkTrayOpen) onActive else onTonal
  val networkButtonColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = if (isNetworkTrayOpen) active else tonal,
    contentColor = networkContentColor,
  )

  val iconShapes = IconButtonDefaults.shapes()
  val buttonShapes = ButtonDefaults.shapes()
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
        val titleTransition: AnimatedContentTransitionScope<String>.() -> ContentTransform = {
          (fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(150, easing = FastOutSlowInEasing)))
            .using(SizeTransform(clip = false))
        }

        AnimatedContent(title, transitionSpec = titleTransition, label = "presetTitle") { label ->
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

        Text(
          text = subtitle,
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

    Spacer(Modifier.width(10.dp))

    Row(Modifier, Arrangement.Start, Alignment.CenterVertically) {
      AnimatedVisibility(showCompactRemix, enter = expandHorizontally(CardNestMotion.spatialBouncySpring()) + fadeIn(tween(160)), exit = shrinkHorizontally(CardNestMotion.visualEffectSpring()) + fadeOut(tween(110))) {
        val shuffleModifier = if (showNetworkToggle) Modifier.padding(end = 8.dp).size(44.dp) else Modifier.size(44.dp)
        FilledTonalIconButton(onShuffle, iconShapes, shuffleModifier, colors = iconButtonColors) {
          Icon(
            painter = painterResource(R.drawable.ic_shuffle),
            contentDescription = "Remix shader",
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = shuffleRotationProvider() },
          )
        }
      }

      AnimatedVisibility(showNetworkToggle, enter = expandHorizontally(CardNestMotion.spatialBouncySpring()) + fadeIn(tween(160)), exit = shrinkHorizontally(CardNestMotion.visualEffectSpring()) + fadeOut(tween(110))) {
        FilledTonalButton(onToggleNetworkTray, buttonShapes, colors = networkButtonColors, contentPadding = networkPadding) {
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

  val flipCorner by animateDpAsState(
    targetValue = if (isFlipped) 28.dp else 16.dp,
    animationSpec = CardNestMotion.spatialBouncySpring(),
    label = "heroFlipCorner",
  )

  val sideShapes = ButtonDefaults.shapes(shape = CircleShape, pressedShape = RoundedCornerShape(14.dp))
  val flipShapes = ButtonDefaults.shapes(shape = RoundedCornerShape(flipCorner), pressedShape = RoundedCornerShape(12.dp))
  val sidePadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
  val flipPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp)

  val sideColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = tonal,
    contentColor = onTonal,
  )

  val flipColors = ButtonDefaults.buttonColors(
    containerColor = active,
    contentColor = onActive,
  )

  ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    customItem(
      buttonGroupContent = {
        FilledTonalButton(onToggleMask, sideShapes, Modifier.height(54.dp).animateWidth(maskInteraction), colors = sideColors, contentPadding = sidePadding, interactionSource = maskInteraction) {
          AnimatedMorphIcon(
            active = isMasked,
            idleIconRes = R.drawable.ic_eye,
            activeIconRes = R.drawable.ic_eye_off,
            contentDescription = null,
            tint = onTonal,
            modifier = Modifier.size(18.dp),
          )

          Spacer(Modifier.width(8.dp))

          Text(
            text = if (isMasked) "Reveal" else "Mask",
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
        Button(onToggleFlip, flipShapes, Modifier.height(58.dp).animateWidth(flipInteraction), colors = flipColors, contentPadding = flipPadding, interactionSource = flipInteraction) {
          Icon(
            painter = painterResource(R.drawable.ic_flip),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )

          Spacer(Modifier.width(9.dp))

          Text(
            text = if (isFlipped) "Front" else "Flip",
            fontFamily = CardFonts.appUi,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            letterSpacing = 0.01.em,
            softWrap = false,
            maxLines = 1,
          )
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
private fun StudioDock(activeTab: StudioTab, selectedCollection: PresetCollection?, activePresetId: String?, isTintOpen: Boolean, activeShader: CardShader, activeFinish: CardFinish, activeRecipe: CardColorRecipe, surfaceSpec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, onSelectTab: (StudioTab) -> Unit, onSelectCollection: (PresetCollection?) -> Unit, onToggleTint: () -> Unit, onOpenGallery: () -> Unit, onSelectPreset: (CardPreset) -> Unit, onSelectShader: (CardShader) -> Unit, onSelectFinish: (CardFinish) -> Unit, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val dockShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
  val stageHeight by animateDpAsState(
    targetValue = when (activeTab) {
      StudioTab.PRESETS -> 174.dp
      StudioTab.COLORS -> 304.dp
      StudioTab.SHADER, StudioTab.FINISH -> 148.dp
    },
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 300f),
    label = "dockStageHeight",
  )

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
        (slideInHorizontally(CardNestMotion.visualEffectSpring()) { sign * it / 6 } + fadeIn(tween(200))) togetherWith
          (slideOutHorizontally(CardNestMotion.visualEffectSpring()) { -sign * it / 6 } + fadeOut(tween(140)))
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
            baseSpec = surfaceSpec,
            atmosphere = atmosphere,
            onSelect = onSelectShader,
          )

          StudioTab.FINISH -> FinishVisualRow(
            selectedFinish = activeFinish,
            baseSpec = surfaceSpec,
            atmosphere = atmosphere,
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
private fun ShaderVisualRail(selectedShader: CardShader, baseSpec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, onSelect: (CardShader) -> Unit) {
  val morph = remember { Morph(MaterialShapes.Square, MaterialShapes.Cookie9Sided) }
  val activeAccent = atmosphere.activeContainer.value
  val onStage = atmosphere.onStage.value
  val onStageMuted = atmosphere.onStageMuted.value

  Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    CardShader.entries.forEach { shader ->
      val selected = shader == selectedShader
      val tileSpec = remember(shader, baseSpec.color0, baseSpec.color1, baseSpec.color2, baseSpec.color3, baseSpec.colorCount, baseSpec.seed) {
        baseSpec.copy(shader = shader, finish = CardFinish.ANODIZED_GRAIN)
      }

      val morphProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = CardNestMotion.spatialBouncySpring(),
        label = "shaderMorphShape",
      )

      val scaleState = animateFloatAsState(
        targetValue = if (selected) 1.07f else 0.95f,
        animationSpec = CardNestMotion.spatialBouncySpring(),
        label = "shaderScale",
      )

      val shape = remember(morph, morphProgress) { MorphPolygonShape(morph, morphProgress) }

      val itemModifier = Modifier
        .weight(1f)
        .graphicsLayer {
          scaleX = scaleState.value
          scaleY = scaleState.value
        }
        .tactilePress(pressedScale = 0.91f, onClick = { onSelect(shader) })

      Column(itemModifier, Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).border(if (selected) 2.5.dp else 1.dp, if (selected) activeAccent else onStage.copy(alpha = 0.16f), shape).cardShaderSurface(tileSpec, { Offset.Zero }, cornerRadius = 14.dp, animateTime = false, morphTransitions = false))

        Spacer(Modifier.height(8.dp))

        Text(
          text = shader.shortLabel(),
          fontFamily = CardFonts.appUi,
          fontWeight = if (selected) CardFonts.UI_ACTIVE_WEIGHT else FontWeight.Medium,
          fontSize = 12.sp,
          letterSpacing = 0.015.em,
          color = if (selected) onStage else onStageMuted,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun FinishVisualRow(selectedFinish: CardFinish, baseSpec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, onSelect: (CardFinish) -> Unit) {
  val activeAccent = atmosphere.activeContainer.value
  val onStage = atmosphere.onStage.value
  val onStageMuted = atmosphere.onStageMuted.value

  LazyRow(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
    items(CardFinish.entries, key = { it.name }) { finish ->
      val selected = finish == selectedFinish
      val padSpec = remember(finish, baseSpec.shader, baseSpec.color0, baseSpec.color1, baseSpec.color2, baseSpec.color3, baseSpec.colorCount, baseSpec.seed) {
        baseSpec.copy(finish = finish)
      }

      val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 14.dp,
        animationSpec = CardNestMotion.spatialBouncySpring(),
        label = "finishCorner",
      )

      val scaleState = animateFloatAsState(
        targetValue = if (selected) 1.04f else 0.96f,
        animationSpec = CardNestMotion.spatialBouncySpring(),
        label = "finishScale",
      )

      val shape = RoundedCornerShape(corner)
      val innerRadius = (corner - 4.dp).coerceAtLeast(8.dp)
      val innerShape = RoundedCornerShape(innerRadius)

      val itemModifier = Modifier
        .graphicsLayer {
          scaleX = scaleState.value
          scaleY = scaleState.value
        }
        .tactilePress(pressedScale = 0.93f, onClick = { onSelect(finish) })

      Column(itemModifier, Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.size(width = 112.dp, height = 96.dp).border(if (selected) 2.5.dp else 1.dp, if (selected) activeAccent else onStage.copy(alpha = 0.14f), shape).padding(4.dp).clip(innerShape).cardShaderSurface(padSpec, { Offset.Zero }, cornerRadius = innerRadius, animateTime = false, morphTransitions = false))

        Spacer(Modifier.height(8.dp))

        Text(
          text = finish.label(),
          fontFamily = CardFonts.appUi,
          fontWeight = if (selected) CardFonts.UI_ACTIVE_WEIGHT else FontWeight.Medium,
          fontSize = 12.sp,
          letterSpacing = 0.015.em,
          color = if (selected) onStage else onStageMuted,
          maxLines = 1,
        )
      }
    }
  }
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

private fun CardShader.shortLabel(): String = when (this) {
  CardShader.MESH -> "Mesh"
  CardShader.HORIZON -> "Horizon"
  CardShader.ORBS -> "Orbs"
  CardShader.FLUID -> "Liquid"
  CardShader.METALLIC -> "Metal"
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
