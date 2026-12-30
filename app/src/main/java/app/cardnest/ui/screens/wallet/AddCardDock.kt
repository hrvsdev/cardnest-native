package app.cardnest.ui.screens.wallet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.cardnest.domain.model.CardRecord
import app.cardnest.ui.components.ControlInk
import app.cardnest.ui.components.card.CardPreset
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.staticCardShaderSurface
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.DockTabs
import app.cardnest.ui.screens.showcase.DraftPrint
import app.cardnest.ui.screens.showcase.LookName
import app.cardnest.ui.screens.showcase.PresetGrid
import app.cardnest.ui.screens.showcase.PresetStudioStage
import app.cardnest.ui.screens.showcase.StudioTabStage
import app.cardnest.ui.screens.showcase.StudioTitle
import app.cardnest.ui.screens.showcase.TabDeparture
import app.cardnest.ui.screens.showcase.label
import app.cardnest.ui.screens.showcase.presetGridDrag
import app.cardnest.ui.screens.showcase.roomControlColors
import app.cardnest.ui.screens.showcase.tabSpring
import app.cardnest.ui.theme.CardFonts
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

internal enum class DockPage(val label: String) { LOOK("Look"), DETAILS("Details") }

private val TOP_PAD = 16.dp
private val TITLE_HEIGHT = 46.dp
private val TITLE_GAP = 10.dp

// Room for the looks to breathe. The grid needs it for itself. Above it is just enough for the title to be as far from the top as from the side, and for the
// button as well.
private val AIR_ABOVE = 1.5.dp
private val AIR_BELOW = 18.dp

private val STRIP_HEIGHT = 166.dp
private val TABS_GAP = 14.dp
private val TABS_HEIGHT = 48.dp
private val LOWER_PAD = 14.dp

// Between the card and the dock at its highest, and between the notes and the keyboard.
private val CARD_GAP = 20.dp
private val NOTES_GAP = 16.dp
// It arrives, about when the keyboard does. The end of a spring would creep on for as long again.
private val CLEARING = tween<Float>(340, easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f))
private const val BUILD_AFTER_MS = 500L
private const val KEYBOARD_WAIT_MS = 1200L
private val DOCK_SHAPE = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

/**
 * Where the dock is. It is one solid piece that never fades: it waits behind the keyboard and comes and goes with that. While notes are written it
 * stands above the keyboard instead, and never higher than the card at its highest allows.
 */
@Stable
internal class DockPlace(private val density: Density, reopenGrid: () -> Unit) {
  var page by mutableStateOf(DockPage.LOOK)

  val departure = TabDeparture(DockPage.LOOK, reopen = reopenGrid) { gridProgress() }

  /** From the looks to the details. */
  val turned = Animatable(0f)

  /** From its place to below the screen. */
  val gone = Animatable(1f)
  var noting: () -> Float = { 0f }
  var clearing: () -> Float = { 0f }
  var keyboard: () -> Int = { 0 }
  var gridProgress: () -> Float = { 0f }
  var screen by mutableFloatStateOf(0f)
  var cardBottom by mutableFloatStateOf(0f)
  var navigationBar by mutableFloatStateOf(0f)
  var gridExtra by mutableFloatStateOf(0f)
  var fontScale by mutableFloatStateOf(1f)
  var detailsHeight by mutableIntStateOf(0)
  var notesHeight by mutableIntStateOf(0)

  /** How much of the details is above its top edge. Below 0 there is air above them. */
  var detailsLost by mutableFloatStateOf(0f)

  /** Both of them on their way there, as a note goes on in another line. */
  var detailsEased: () -> Float = { 0f }
  var notesEased: () -> Float = { 0f }

  /** The lowest and the last keyboard there was, as one for digits is not as high as one for letters. */
  var lowestKeyboard by mutableIntStateOf(0)
  var lastKeyboard by mutableIntStateOf(0)

  private fun px(dp: Dp) = with(density) { dp.toPx() }
  private val below get() = px(TABS_GAP + TABS_HEIGHT + LOWER_PAD) + navigationBar
  private val highest get() = cardBottom + px(CARD_GAP)
  val topPad get() = px(TOP_PAD)
  val titleHeight get() = px(TITLE_HEIGHT) * fontScale

  private val airShare get() = (1f - departure.pageOpenness).coerceIn(0f, 1f)
  val airAbove get() = px(AIR_ABOVE) * airShare
  val lookGap get() = px(TITLE_GAP) + px(AIR_BELOW) * airShare
  private fun lookHeight(progress: Float) = titleHeight + px(TITLE_GAP + STRIP_HEIGHT) + lerp(px(AIR_ABOVE + AIR_BELOW), gridExtra, progress)
  val lookHeight get() = lookHeight(departure.pageOpenness)
  val listHeight get() = (if (detailsHeight > 0) detailsEased() else px(DETAILS_HEIGHT) * fontScale).coerceAtMost(listRoom)

  /** The most there is for the details, and for the notes alone above the keyboard. */
  val listRoom get() = screen - highest - px(TOP_PAD) - below
  val notesRoom get() = screen - highest - px(TOP_PAD) - maxOf(lastKeyboard + px(NOTES_GAP), below)

  /** The top edge with the keyboard and the grid away, on either page. */
  val lookTop get() = screen - below - px(TOP_PAD) - lookHeight(0f)
  val detailsTop get() = screen - below - px(TOP_PAD) - listHeight

  /** How far it is on its way to being nothing but the notes, above the keyboard. In its own time, as all of the rows would shoot past at the keyboard's. */
  val notesOnly get() = clearing().coerceIn(0f, 1f) * turned.value

  private fun shareOf(full: Int) = if (full == 0) 0f else (keyboard() / full.toFloat()).coerceIn(0f, 1f)

  /** Behind the keyboard. */
  val isHidden get() = lowestKeyboard > 0 && shareOf(lowestKeyboard) > 0.98f

  /** Its top edge while it is in sight. */
  private val top: Float
    get() {
      val resting = screen - below - px(TOP_PAD) - lerp(lookHeight(gridProgress()), listHeight, turned.value)
      val written = screen - maxOf(lastKeyboard + px(NOTES_GAP), below) - px(TOP_PAD) - notesEased()
      val natural = lerp(resting, written, notesOnly)
      return natural + (highest - natural).coerceAtLeast(0f) * turned.value
    }

  /** The lowest the card may reach. Only notes of many lines come up far enough to push it. */
  val cardLimit get() = if (notesOnly > 0f) top - px(CARD_GAP) else Float.MAX_VALUE

  /** Its top edge and height. It always stands on the bottom of the screen, and the keyboard comes and goes in front of it. */
  fun measure(): Pair<Int, Int> {
    val height = screen - top
    val hidden = (height - lowestKeyboard + px(16.dp)).coerceAtLeast(0f) * shareOf(lowestKeyboard) * (1f - noting())
    val down = maxOf(hidden, (height + px(24.dp)) * gone.value)
    return (top + down).roundToInt() to height.roundToInt()
  }
}

/** Comes in once the keyboard is there to hide behind, or by itself where there is none, and drops out when the form is left. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun rememberDockPlace(isFormOpen: Boolean, form: CardFormState, grid: PresetGrid, screen: Dp, cardBottom: Dp, navigationBar: Dp, gridExtra: Dp): DockPlace {
  val density = LocalDensity.current
  val place = remember(density) { DockPlace(density, grid::comeBack) }
  val keyboard = WindowInsets.ime
  val target = WindowInsets.imeAnimationTarget
  val isNoting = form.active == CardField.NOTES || (form.active == null && form.last == CardField.NOTES)
  // With the keyboard away there is nothing to glide between, and it comes up with the notes right on it.
  val noting = animateFloatAsState(if (isNoting) 1f else 0f, if (place.keyboard() == 0) snap() else spring(dampingRatio = 1f, stiffness = 500f), label = "noting")
  place.noting = { noting.value }
  val isClearing by remember(target, density) { derivedStateOf { target.getBottom(density) > 0 } }
  val clearing = animateFloatAsState(if (isNoting && isClearing) 1f else 0f, CLEARING, label = "clearing")
  place.clearing = { clearing.value }
  val eased = spring<Float>(dampingRatio = 1f, stiffness = 600f)
  val details = remember(place) { Animatable(0f) }
  val notes = remember(place) { Animatable(0f) }
  LaunchedEffect(place, place.detailsHeight) { if (details.value == 0f) details.snapTo(place.detailsHeight.toFloat()) else details.animateTo(place.detailsHeight.toFloat(), eased) }
  LaunchedEffect(place, place.notesHeight) { if (notes.value == 0f) notes.snapTo(place.notesHeight.toFloat()) else notes.animateTo(place.notesHeight.toFloat(), eased) }
  place.detailsEased = { if (details.value > 0f) details.value else place.detailsHeight.toFloat() }
  place.notesEased = { if (notes.value > 0f) notes.value else place.notesHeight.toFloat() }
  place.keyboard = { keyboard.getBottom(density) }
  place.gridProgress = { grid.progress }
  grid.bounds.isHeld = { place.departure.isUnderway }
  with(density) {
    place.screen = screen.toPx()
    place.cardBottom = cardBottom.toPx()
    place.navigationBar = navigationBar.toPx()
    place.gridExtra = gridExtra.toPx()
    place.fontScale = fontScale.coerceIn(1f, 1.5f)
    grid.reach = (gridExtra - AIR_ABOVE - AIR_BELOW).toPx().coerceAtLeast(1f)
  }
  LaunchedEffect(place, target) {
    snapshotFlow { target.getBottom(density) }.collect { height ->
      if (height == 0) return@collect
      place.lastKeyboard = height
      if (place.lowestKeyboard == 0 || height < place.lowestKeyboard) place.lowestKeyboard = height
    }
  }
  LaunchedEffect(place, isFormOpen) {
    if (isFormOpen) {
      withTimeoutOrNull(KEYBOARD_WAIT_MS) { snapshotFlow { place.isHidden }.first { it } }
      if (place.isHidden) place.gone.snapTo(0f) else place.gone.animateTo(0f, spring(dampingRatio = 1f, stiffness = 260f))
    } else {
      if (place.isHidden) place.gone.snapTo(1f) else place.gone.animateTo(1f, tween(220, easing = FastOutLinearInEasing))
      place.page = DockPage.LOOK
    }
  }
  LaunchedEffect(place, place.page) {
    val isDetails = place.page == DockPage.DETAILS
    val isLeavingGrid = isDetails && grid.progress > TabDeparture.LEAST
    if (isLeavingGrid) grid.leave()
    place.turned.animateTo(if (isDetails) 1f else 0f, if (isLeavingGrid || place.departure.isUnderway) TabDeparture.SPRING else tabSpring(0.0005f))
  }
  return place
}

/** The Studio's own dock, under the card that is being added: its looks on one page, what else there is to know about it on the other. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AddCardDock(
  place: DockPlace,
  form: CardFormState,
  isFormOpen: Boolean,
  isAtRest: () -> Boolean,
  grid: PresetGrid,
  look: CardPreset,
  spec: CardSurfaceSpec,
  onLook: (CardPreset) -> Unit,
  print: CardRecord,
  printFace: @Composable () -> Unit,
  stageWidth: Dp,
  gridExtra: Dp,
  tilt: () -> Offset,
  atmosphere: AnimatedAtmosphere,
  haptics: CardNestHaptics,
) {
  // Built behind the keyboard, once the card lies still.
  var isBuilt by remember { mutableStateOf(false) }
  LaunchedEffect(isFormOpen) {
    if (!isFormOpen || isBuilt) return@LaunchedEffect
    delay(BUILD_AFTER_MS)
    isBuilt = true
  }
  if (!isBuilt) return
  val topInRoot = remember { mutableFloatStateOf(0f) }
  val isNoting = form.active == CardField.NOTES

  Box(
    Modifier
      .outOfReach(!isFormOpen || (form.active != null && !isNoting))
      .fillMaxWidth()
      .layout { measurable, constraints ->
        val (top, height) = place.measure()
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height.coerceAtLeast(0)))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, top) }
      }
      .graphicsLayer {
        shadowElevation = 10.dp.toPx() * atmosphere.lightMix.value.coerceIn(0f, 1f)
        shape = DOCK_SHAPE
        clip = true
      }
      .drawBehind {
        if (atmosphere.twoTone.value > 0.001f) drawRect(Brush.horizontalGradient(listOf(atmosphere.dockStart.value, atmosphere.dockSurface.value, atmosphere.dockEnd.value)))
        else drawRect(atmosphere.dockSurface.value)
      }
      .onGloballyPositioned { topInRoot.floatValue = it.positionInRoot().y }
      .then(
        if (place.page != DockPage.LOOK) Modifier
        else Modifier.presetGridDrag({ grid.progress }, grid.bounds, { topInRoot.floatValue }, grid::dragBy, grid::letGo, grid::cancelDrag) { grid.isTouched = it },
      ),
  ) {
    val bottom = with(LocalDensity.current) { place.navigationBar.toDp() } + LOWER_PAD
    Column(Modifier.fillMaxSize().padding(bottom = bottom)) {
      StudioTabStage(
        tabs = DockPage.entries,
        activeTab = place.page,
        isAtRest = isAtRest,
        departure = place.departure,
        modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
      ) { page, isActive ->
        when (page) {
          DockPage.LOOK -> Column(Modifier.standing { place.lookHeight + place.topPad }.padding(top = TOP_PAD)) {
            Air { place.airAbove }
            Row(Modifier.fillMaxWidth().height(with(LocalDensity.current) { place.titleHeight.toDp() }).padding(start = 24.dp, end = 18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
              // Its letters lie a little low in their lines. This puts them level with the button.
              StudioTitle({ LookName(look.name, "", look.shader.label(), "  ·  ${look.finish.label()}") }, atmosphere, Modifier.weight(1f).offset(y = (-1).dp))
              Spacer(Modifier.width(12.dp))
              CustomizeButton(spec, atmosphere, onClick = haptics::segmentTick)
            }
            Air { place.lookGap }
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
              PresetStudioStage(
                demoCard = print,
                draftFace = remember(form.draft) { DraftPrint(form.draft, printFace) },
                isMasked = false,
                isActive = isActive,
                selectedPresetId = look.id,
                selectedSpec = spec,
                isEdited = false,
                expandProgressProvider = { place.departure.pageOpenness },
                stageWidthDp = stageWidth.value,
                expandedStageHeightDp = (STRIP_HEIGHT + gridExtra).value,
                expandedPagePos = grid.page,
                stageBoundsHolder = grid.bounds,
                openMotionProvider = { grid.motion },
                lightMixProvider = { atmosphere.lightMix.value },
                dockSurfaceProvider = { atmosphere.dockSurface.value },
                stageGlowProvider = { atmosphere.stageGlow.value },
                onStageProvider = { atmosphere.onStage.value },
                onStageMutedProvider = { atmosphere.onStageMuted.value },
                tiltProvider = tilt,
                haptics = haptics,
                onGestureActiveChange = { grid.isTouched = it },
                onExpandDragDeltaPx = grid::dragBy,
                onExpandDragEndPx = grid::letGo,
                onExpandDragCancel = grid::cancelDrag,
                onCollapseExpand = grid::close,
                onSelectPreset = onLook,
                onRestoreLook = {},
                onResetPreset = {},
              )
            }
          }

          DockPage.DETAILS -> Box(Modifier.standing(isFilling = { place.notesOnly }, onLost = { place.detailsLost = it }) { place.listHeight + place.topPad }) {
            CardDetails(form, isReady = isActive && isFormOpen, atmosphere, haptics, TOP_PAD, notesOnly = { place.notesOnly }, lost = { place.detailsLost }, room = { place.listRoom }, notesRoom = { place.notesRoom }, onHeight = { place.detailsHeight = it }, onNotesHeight = { place.notesHeight = it })
          }
        }
      }
      Spacer(Modifier.height(TABS_GAP))
      // Behind the keyboard while notes are written, but for a sliver of them with very large text.
      Box(Modifier.fillMaxWidth().height(TABS_HEIGHT).graphicsLayer { alpha = ((1f - place.notesOnly) * 6f).coerceIn(0f, 1f) }, Alignment.Center) {
        DockTabs(DockPage.entries, { it.label }, place.page, atmosphere) {
          haptics.segmentTick()
          place.page = it
        }
      }
    }
  }
}

/** Empty, and as high as [height] says. */
@Composable
private fun Air(height: () -> Float) = Spacer(Modifier.layout { measurable, constraints -> measurable.measure(Constraints.fixed(constraints.maxWidth, height().roundToInt())).let { layout(it.width, it.height) {} } })

/**
 * As high as [height] says, with its feet on the ground: while the dock grows or shrinks only its upper edge moves. As [isFilling] goes to 1 it takes the
 * height there is instead, and what is in it moves with the upper edge. [onLost] is told how much of it is above that.
 */
private fun Modifier.standing(isFilling: () -> Float = { 0f }, onLost: (Float) -> Unit = {}, height: () -> Float) = layout { measurable, constraints ->
  val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, lerp(height(), constraints.maxHeight.toFloat(), isFilling()).roundToInt().coerceAtLeast(0)))
  onLost((placeable.height - constraints.maxHeight).toFloat())
  layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, constraints.maxHeight - placeable.height) }
}

/** Shows what it is about: the card's own surface, which changes with every look. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CustomizeButton(spec: CardSurfaceSpec, atmosphere: AnimatedAtmosphere, onClick: () -> Unit) {
  Box(contentAlignment = Alignment.CenterStart) {
    FilledTonalButton(
      onClick = onClick,
      shapes = ButtonDefaults.shapes(CircleShape, RoundedCornerShape(14.dp)),
      modifier = Modifier.height(TITLE_HEIGHT).roomControlColors(atmosphere) { atmosphere.dockSurface.value },
      colors = ButtonDefaults.filledTonalButtonColors(containerColor = ControlInk.TONAL, contentColor = ControlInk.ON_TONAL),
      contentPadding = PaddingValues(start = 52.dp, end = 18.dp),
    ) {
      Text("Customize", style = TextStyle(fontFamily = CardFonts.appUi, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp), maxLines = 1)
    }
    Spacer(Modifier.padding(start = 8.dp).size(36.dp, 30.dp).clip(RoundedCornerShape(15.dp)).staticCardShaderSurface(spec, { Offset.Zero }, cornerRadius = 15.dp, pxScaleProvider = { 0.4f }))
  }
}
