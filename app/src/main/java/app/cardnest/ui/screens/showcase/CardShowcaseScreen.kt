package app.cardnest.ui.screens.showcase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import app.cardnest.ui.components.card.ArcOrbitalColorWheel
import app.cardnest.ui.components.card.CardAtmosphere
import app.cardnest.ui.components.card.CardPreset
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.PaymentCard
import app.cardnest.ui.components.card.VerticalTonePill
import app.cardnest.ui.components.card.cardShaderSurface
import app.cardnest.ui.components.card.defaultOrbitalNodes
import app.cardnest.ui.components.card.orbitalNodesToCardColors
import app.cardnest.ui.motion.AnimatedMorphIcon
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.MorphPolygonShape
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
  CardNetwork.AMEX to "378282246318431",
  CardNetwork.MASTERCARD to "5412751234129042",
  CardNetwork.RUPAY to "6521501234567890",
  CardNetwork.DINERS to "36001234564821",
  CardNetwork.DISCOVER to "6011111111114821",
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
private fun rememberAnimatedAtmosphere(target: CardAtmosphere): AnimatedAtmosphere {
  val spec = remember { spring<Color>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 140f) }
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
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var activePresetId by remember { mutableStateOf<String?>(CardPresets.all.first().id) }
  var activeTitle by remember { mutableStateOf(CardPresets.all.first().name) }
  var activeShader by remember { mutableStateOf(CardPresets.all.first().shader) }
  var activeFinish by remember { mutableStateOf(CardPresets.all.first().finish) }
  var activeColors by remember { mutableStateOf(CardPresets.all.first().colors) }
  var activeSeed by remember { mutableFloatStateOf(CardPresets.all.first().seed) }
  var activeGrain by remember { mutableFloatStateOf(CardPresets.all.first().grain) }
  var activeTab by remember { mutableStateOf(StudioTab.PRESETS) }
  var orbitalNodeCount by remember { mutableIntStateOf(3) }
  var orbitalNodes by remember { mutableStateOf(defaultOrbitalNodes(3)) }
  var orbitalTone by remember { mutableFloatStateOf(0.45f) }
  var isFlipped by remember { mutableStateOf(false) }
  var isMasked by remember { mutableStateOf(false) }
  var networkIndex by remember { mutableIntStateOf(0) }

  val shuffleRotation = remember { Animatable(0f) }
  val tiltState = rememberTiltOffset(enabled = true)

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
  val atmosphere = rememberAnimatedAtmosphere(surfaceSpec.atmosphere)
  val (network, number) = DEMO_NETWORKS[networkIndex]
  val view = LocalView.current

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

  Column(backgroundModifier.statusBarsPadding(), Arrangement.SpaceBetween) {
    StudioTopBar(
      title = activeTitle,
      subtitle = "${activeShader.label()}  ·  ${activeFinish.label()}",
      networkLabel = network.displayName,
      atmosphere = atmosphere,
      onLockNow = onLockNow,
      onCycleNetwork = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        networkIndex = (networkIndex + 1) % DEMO_NETWORKS.size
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
          animateSurface = true,
          onFlipToggle = { isFlipped = !isFlipped },
        )
      }

      Spacer(Modifier.height(22.dp))

      HeroActionCluster(
        isMasked = isMasked,
        isFlipped = isFlipped,
        shuffleRotationProvider = { shuffleRotation.value },
        atmosphere = atmosphere,
        onToggleMask = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          isMasked = !isMasked
        },
        onToggleFlip = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          isFlipped = !isFlipped
        },
        onShuffle = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          activeSeed = (activeSeed + 0.85f) % 9.5f
          scope.launch {
            shuffleRotation.animateTo(shuffleRotation.value + 180f, CardNestMotion.spatialBouncySpring())
          }
        },
      )
    }

    StudioDock(
      activeTab = activeTab,
      activePresetId = activePresetId,
      activeShader = activeShader,
      activeFinish = activeFinish,
      orbitalNodeCount = orbitalNodeCount,
      orbitalNodes = orbitalNodes,
      orbitalTone = orbitalTone,
      surfaceSpec = surfaceSpec,
      atmosphere = atmosphere,
      onSelectTab = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activeTab = it
      },
      onSelectPreset = { preset ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activePresetId = preset.id
        activeTitle = preset.name
        activeShader = preset.shader
        activeFinish = preset.finish
        activeColors = preset.colors
        activeSeed = preset.seed
        activeGrain = preset.grain
      },
      onSelectShader = { shader ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activeShader = shader
        if (activePresetId != null) {
          val preset = CardPresets.byId(activePresetId!!)
          if (preset.shader != shader) activeTitle = "Custom Look"
        }
      },
      onSelectFinish = { finish ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activeFinish = finish
        if (activePresetId != null) {
          val preset = CardPresets.byId(activePresetId!!)
          if (preset.finish != finish) activeTitle = "Custom Look"
        }
      },
      onSelectNodeCount = { count ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        orbitalNodeCount = count
        val updated = defaultOrbitalNodes(count)
        orbitalNodes = updated
        activeColors = orbitalNodesToCardColors(updated, orbitalTone)
        activePresetId = null
        activeTitle = if (count == 1) "Monochrome" else "Custom Blend"
      },
      onOrbitalNodesChange = { updatedNodes ->
        orbitalNodes = updatedNodes
        activeColors = orbitalNodesToCardColors(updatedNodes, orbitalTone)
        activePresetId = null
        activeTitle = if (updatedNodes.size == 1) "Monochrome" else "Custom Blend"
      },
      onOrbitalToneChange = { newTone ->
        orbitalTone = newTone
        activeColors = orbitalNodesToCardColors(orbitalNodes, newTone)
        activePresetId = null
        activeTitle = if (orbitalNodes.size == 1) "Monochrome" else "Custom Blend"
      },
    )
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioTopBar(title: String, subtitle: String, networkLabel: String, atmosphere: AnimatedAtmosphere, onLockNow: () -> Unit, onCycleNetwork: () -> Unit) {
  val tonal = atmosphere.tonalContainer.value
  val onTonal = atmosphere.onTonalContainer.value
  val onStage = atmosphere.onStage.value
  val onStageMuted = atmosphere.onStageMuted.value

  val iconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = tonal,
    contentColor = onTonal,
  )

  val networkButtonColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = tonal,
    contentColor = onTonal,
  )

  val iconShapes = IconButtonDefaults.shapes()
  val buttonShapes = ButtonDefaults.shapes()
  val networkPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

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
            fontFamily = CardFonts.brandDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            letterSpacing = (-0.3).sp,
            color = onStage,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Text(
          text = subtitle,
          fontFamily = CardFonts.brandDisplay,
          fontWeight = FontWeight.Medium,
          fontSize = 12.sp,
          color = onStageMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(Modifier.width(10.dp))

    FilledTonalButton(onCycleNetwork, buttonShapes, colors = networkButtonColors, contentPadding = networkPadding) {
      Text(
        text = networkLabel,
        fontFamily = CardFonts.brandDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        maxLines = 1,
      )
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
            fontFamily = CardFonts.brandDisplay,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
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
            fontFamily = CardFonts.brandDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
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
            fontFamily = CardFonts.brandDisplay,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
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
private fun StudioDock(activeTab: StudioTab, activePresetId: String?, activeShader: CardShader, activeFinish: CardFinish, orbitalNodeCount: Int, orbitalNodes: List<Offset>, orbitalTone: Float, surfaceSpec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, onSelectTab: (StudioTab) -> Unit, onSelectPreset: (CardPreset) -> Unit, onSelectShader: (CardShader) -> Unit, onSelectFinish: (CardFinish) -> Unit, onSelectNodeCount: (Int) -> Unit, onOrbitalNodesChange: (List<Offset>) -> Unit, onOrbitalToneChange: (Float) -> Unit) {
  val dockShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
  val stageHeight by animateDpAsState(
    targetValue = if (activeTab == StudioTab.COLORS) 186.dp else 152.dp,
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 300f),
    label = "dockStageHeight",
  )

  Surface(color = atmosphere.dockSurface.value, shape = dockShape, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 16.dp, bottom = 18.dp)) {
      StudioModeButtonGroup(
        activeTab = activeTab,
        atmosphere = atmosphere,
        onSelectTab = onSelectTab,
      )

      Spacer(Modifier.height(16.dp))

      val tabTransition: AnimatedContentTransitionScope<StudioTab>.() -> ContentTransform = {
        val forward = targetState.ordinal >= initialState.ordinal
        val sign = if (forward) 1 else -1
        (slideInHorizontally(CardNestMotion.visualEffectSpring()) { sign * it / 6 } + fadeIn(tween(200))) togetherWith
          (slideOutHorizontally(CardNestMotion.visualEffectSpring()) { -sign * it / 6 } + fadeOut(tween(140)))
      }

      AnimatedContent(activeTab, Modifier.fillMaxWidth().height(stageHeight), tabTransition, label = "studioDockStage") { tab ->
        when (tab) {
          StudioTab.PRESETS -> PresetCardRail(
            presets = CardPresets.all,
            selectedId = activePresetId,
            atmosphere = atmosphere,
            onSelect = onSelectPreset,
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

          StudioTab.COLORS -> OrbitalColorPanel(
            nodeCount = orbitalNodeCount,
            nodes = orbitalNodes,
            tone = orbitalTone,
            accentColor = surfaceSpec.color1,
            atmosphere = atmosphere,
            onSelectNodeCount = onSelectNodeCount,
            onNodesChange = onOrbitalNodesChange,
            onToneChange = onOrbitalToneChange,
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
              fontFamily = CardFonts.brandDisplay,
              fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
              fontSize = 13.sp,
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

@Composable
private fun PresetCardRail(presets: List<CardPreset>, selectedId: String?, atmosphere: AnimatedAtmosphere, onSelect: (CardPreset) -> Unit) {
  val activeAccent = atmosphere.activeContainer.value
  val onStage = atmosphere.onStage.value
  val onStageMuted = atmosphere.onStageMuted.value

  LazyRow(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
    items(presets, key = { it.id }) { preset ->
      val selected = preset.id == selectedId
      val spec = remember(preset) { CardPresets.fromPreset(preset) }

      val scaleState = animateFloatAsState(
        targetValue = if (selected) 1.04f else 0.96f,
        animationSpec = CardNestMotion.spatialBouncySpring(),
        label = "presetScale",
      )

      val ringAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = CardNestMotion.visualEffectSpring(),
        label = "presetRing",
      )

      val outerShape = RoundedCornerShape(18.dp)
      val innerShape = RoundedCornerShape(14.dp)

      val itemModifier = Modifier
        .graphicsLayer {
          scaleX = scaleState.value
          scaleY = scaleState.value
        }
        .tactilePress(pressedScale = 0.93f, onClick = { onSelect(preset) })

      Column(itemModifier, Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.border(2.dp, activeAccent.copy(alpha = ringAlpha), outerShape).padding(4.dp).size(width = 142.dp, height = 90.dp).clip(innerShape).cardShaderSurface(spec, { Offset.Zero }, cornerRadius = 14.dp, animateTime = false, morphTransitions = false))

        Spacer(Modifier.height(8.dp))

        Text(
          text = preset.name,
          fontFamily = CardFonts.brandDisplay,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          fontSize = 11.5.sp,
          color = if (selected) onStage else onStageMuted,
          maxLines = 1,
        )
      }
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
          fontFamily = CardFonts.brandDisplay,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          fontSize = 11.5.sp,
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

  Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    CardFinish.entries.forEach { finish ->
      val selected = finish == selectedFinish
      val padSpec = remember(finish, baseSpec.shader, baseSpec.color0, baseSpec.color1, baseSpec.color2, baseSpec.color3, baseSpec.colorCount, baseSpec.seed) {
        baseSpec.copy(finish = finish)
      }

      val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 14.dp,
        animationSpec = CardNestMotion.spatialBouncySpring(),
        label = "finishCorner",
      )

      val shape = RoundedCornerShape(corner)
      val innerRadius = (corner - 4.dp).coerceAtLeast(8.dp)
      val innerShape = RoundedCornerShape(innerRadius)

      Column(Modifier.weight(1f).tactilePress(pressedScale = 0.94f, onClick = { onSelect(finish) }), Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(98.dp).border(if (selected) 2.5.dp else 1.dp, if (selected) activeAccent else onStage.copy(alpha = 0.14f), shape).padding(4.dp).clip(innerShape).cardShaderSurface(padSpec, { Offset.Zero }, cornerRadius = innerRadius, animateTime = false, morphTransitions = false))

        Spacer(Modifier.height(8.dp))

        Text(
          text = finish.label(),
          fontFamily = CardFonts.brandDisplay,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          fontSize = 12.sp,
          color = if (selected) onStage else onStageMuted,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OrbitalColorPanel(nodeCount: Int, nodes: List<Offset>, tone: Float, accentColor: Color, atmosphere: AnimatedAtmosphere, onSelectNodeCount: (Int) -> Unit, onNodesChange: (List<Offset>) -> Unit, onToneChange: (Float) -> Unit) {
  val counts = remember { listOf(1, 2, 3) }
  val interactions = remember { List(3) { MutableInteractionSource() } }
  val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
  val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
  val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
  val countPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)

  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = atmosphere.tonalContainer.value,
    contentColor = atmosphere.onTonalContainer.value,
    checkedContainerColor = atmosphere.activeContainer.value,
    checkedContentColor = atmosphere.onActiveContainer.value,
  )

  val borderColor = atmosphere.onStage.value.copy(alpha = 0.18f)

  Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) {
    ArcOrbitalColorWheel(
      nodes = nodes,
      tone = tone,
      borderColor = borderColor,
      modifier = Modifier.size(168.dp),
      onNodesChange = onNodesChange,
    )

    VerticalTonePill(
      tone = tone,
      accentColor = accentColor,
      borderColor = borderColor,
      modifier = Modifier.width(34.dp).height(152.dp),
      onToneChange = onToneChange,
    )

    Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp), Alignment.Start) {
      Text(
        text = "SHADES",
        fontFamily = CardFonts.brandDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        letterSpacing = 1.6.sp,
        color = atmosphere.onStageMuted.value,
      )

      ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        counts.forEachIndexed { index, count ->
          val shapes = when (index) {
            0 -> leadingShapes
            counts.lastIndex -> trailingShapes
            else -> middleShapes
          }

          customItem(
            buttonGroupContent = {
              ToggleButton(nodeCount == count, { if (it) onSelectNodeCount(count) }, Modifier.weight(1f).height(42.dp).animateWidth(interactions[index]), shapes = shapes, colors = toggleColors, contentPadding = countPadding, interactionSource = interactions[index]) {
                Text(
                  text = "$count",
                  fontFamily = CardFonts.cardNumerals,
                  fontWeight = if (nodeCount == count) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 14.sp,
                  softWrap = false,
                  maxLines = 1,
                )
              }
            },
            menuContent = { state ->
              DropdownMenuItem(
                text = { Text("$count shades") },
                onClick = {
                  onSelectNodeCount(count)
                  state.dismiss()
                },
              )
            },
          )
        }
      }

      Text(
        text = if (nodeCount == 1) "Single tone metal & matte" else "Drag $nodeCount points to blend",
        fontFamily = CardFonts.brandDisplay,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        color = atmosphere.onStageMuted.value,
      )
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
  CardShader.SILK -> "Silk"
  CardShader.ORBS -> "Orbs"
  CardShader.FLUID -> "Fluid"
  CardShader.METALLIC -> "Metallic"
}

private fun CardShader.shortLabel(): String = when (this) {
  CardShader.MESH -> "Mesh"
  CardShader.SILK -> "Silk"
  CardShader.ORBS -> "Orbs"
  CardShader.FLUID -> "Fluid"
  CardShader.METALLIC -> "Metal"
}

private fun CardFinish.label(): String = when (this) {
  CardFinish.ANODIZED_GRAIN -> "Anodized"
  CardFinish.FLUTED_GLASS -> "Fluted"
  CardFinish.SATIN_MATTE -> "Satin Matte"
}
