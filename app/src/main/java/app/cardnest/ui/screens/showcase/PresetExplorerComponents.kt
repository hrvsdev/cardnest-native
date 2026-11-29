package app.cardnest.ui.screens.showcase

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cardnest.R
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import app.cardnest.ui.components.card.CardColorRecipe
import app.cardnest.ui.components.card.CardPreset
import app.cardnest.ui.components.card.CardPresets
import app.cardnest.ui.components.card.PresetCollection
import app.cardnest.ui.components.card.QuickPresetTintRibbon
import app.cardnest.ui.components.card.cardShaderSurface
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.motion.tactilePress
import app.cardnest.ui.theme.CardFonts

enum class PresetGroupBy(val label: String) {
  COLOR("Color"),
  FINISH("Finish"),
  SHADER("Shader"),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PresetStudioStage(selectedCollection: PresetCollection?, selectedPresetId: String?, isTintOpen: Boolean, recipe: CardColorRecipe, tonalContainer: Color, onTonalContainer: Color, activeContainer: Color, onActiveContainer: Color, onStage: Color, onStageMuted: Color, onSelectCollection: (PresetCollection?) -> Unit, onSelectPreset: (CardPreset) -> Unit, onToggleTint: () -> Unit, onOpenGallery: () -> Unit, onLiveRecipeChange: (CardColorRecipe) -> Unit, onCommitRecipe: (CardColorRecipe, Boolean) -> Unit, onCancelGesture: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  val filteredPresets = remember(selectedCollection) { CardPresets.byCollection(selectedCollection) }
  val railState = rememberLazyListState()

  LaunchedEffect(selectedCollection, selectedPresetId) {
    val idx = filteredPresets.indexOfFirst { it.id == selectedPresetId }
    if (idx >= 0) {
      railState.animateScrollToItem((idx - 1).coerceAtLeast(0))
    } else if (filteredPresets.isNotEmpty()) {
      railState.animateScrollToItem(0)
    }
  }

  val iconShapes = IconButtonDefaults.shapes()
  val iconColors = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = tonalContainer,
    contentColor = onTonalContainer,
  )

  val activeIconColors = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = activeContainer,
    contentColor = onActiveContainer,
  )

  val handleResetTint = {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    onCommitRecipe(recipe.resetToOrigin(), false)
  }

  val handleToggleTint = {
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    onToggleTint()
  }

  val handleOpenGallery = {
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    onOpenGallery()
  }

  Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
    AnimatedContent(isTintOpen, Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(42.dp), { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) }, label = "presetHeaderMode") { tintActive ->
      if (tintActive) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
          QuickPresetTintRibbon(
            recipe = recipe,
            borderColor = onStage.copy(alpha = 0.22f),
            onLiveRecipeChange = onLiveRecipeChange,
            onCommitRecipe = onCommitRecipe,
            onCancelGesture = onCancelGesture,
            modifier = Modifier.weight(1f),
          )

          if (!recipe.isAtOrigin) {
            FilledTonalIconButton(handleResetTint, iconShapes, Modifier.size(38.dp), colors = iconColors) {
              Icon(
                painter = painterResource(R.drawable.ic_reset),
                contentDescription = "Reset preset tint",
                modifier = Modifier.size(16.dp),
              )
            }
          }

          FilledTonalIconButton(onToggleTint, iconShapes, Modifier.size(38.dp), colors = activeIconColors) {
            Icon(
              painter = painterResource(R.drawable.ic_check),
              contentDescription = "Done recoloring",
              modifier = Modifier.size(16.dp),
            )
          }
        }
      } else {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
          ChromaticCollectionStrip(
            selected = selectedCollection,
            tonalContainer = tonalContainer,
            activeContainer = activeContainer,
            onActiveContainer = onActiveContainer,
            onStage = onStage,
            modifier = Modifier.weight(1f),
            onSelect = { collection ->
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectCollection(collection)
            },
          )

          FilledTonalIconButton(handleToggleTint, iconShapes, Modifier.size(36.dp), colors = if (!recipe.isAtOrigin) activeIconColors else iconColors) {
            Icon(
              painter = painterResource(R.drawable.ic_tune),
              contentDescription = "Recolor preset",
              modifier = Modifier.size(16.dp),
            )
          }

          FilledTonalIconButton(handleOpenGallery, iconShapes, Modifier.size(36.dp), colors = iconColors) {
            Icon(
              painter = painterResource(R.drawable.ic_grid),
              contentDescription = "Browse all presets",
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    LazyRow(Modifier.fillMaxWidth().weight(1f), railState, PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
      items(filteredPresets, key = { it.id }) { preset ->
        val selected = preset.id == selectedPresetId
        val spec = remember(preset) { CardPresets.fromPreset(preset) }

        val scaleState = animateFloatAsState(
          targetValue = if (selected) 1.03f else 0.96f,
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
          .tactilePress(pressedScale = 0.93f, onClick = { onSelectPreset(preset) })

        Column(itemModifier, Arrangement.Center, Alignment.CenterHorizontally) {
          Box(Modifier.border(2.dp, activeContainer.copy(alpha = ringAlpha), outerShape).padding(4.dp).size(width = 136.dp, height = 86.dp).clip(innerShape).cardShaderSurface(spec, { Offset.Zero }, cornerRadius = 14.dp, animateTime = false, morphTransitions = false))

          Spacer(Modifier.height(6.dp))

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
}

@Composable
private fun ChromaticCollectionStrip(selected: PresetCollection?, tonalContainer: Color, activeContainer: Color, onActiveContainer: Color, onStage: Color, modifier: Modifier = Modifier, onSelect: (PresetCollection?) -> Unit) {
  val expandEnter = remember { expandHorizontally(CardNestMotion.spatialBouncySpring()) + fadeIn(tween(150)) }
  val shrinkExit = remember { shrinkHorizontally(CardNestMotion.visualEffectSpring()) + fadeOut(tween(100)) }

  Row(modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    val allSelected = selected == null
    val allBg = if (allSelected) activeContainer else tonalContainer

    Row(Modifier.height(34.dp).clip(CircleShape).background(allBg).tactilePress(pressedScale = 0.93f, onClick = { onSelect(null) }).padding(horizontal = if (allSelected) 11.dp else 7.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
      Canvas(Modifier.size(18.dp)) {
        val r = size.minDimension * 0.25f
        val d = size.minDimension * 0.26f
        drawCircle(Color(0xFF4CA4DE), r, Offset(center.x - d, center.y - d))
        drawCircle(Color(0xFF68D9AF), r, Offset(center.x + d, center.y - d))
        drawCircle(Color(0xFFF26E84), r, Offset(center.x - d, center.y + d))
        drawCircle(Color(0xFFF5B26E), r, Offset(center.x + d, center.y + d))
      }

      AnimatedVisibility(allSelected, enter = expandEnter, exit = shrinkExit) {
        Text(
          text = "All",
          fontFamily = CardFonts.brandDisplay,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          color = onActiveContainer,
          maxLines = 1,
        )
      }
    }

    PresetCollection.entries.forEach { collection ->
      val isSelected = selected == collection
      val pillBg = if (isSelected) activeContainer else tonalContainer

      Row(Modifier.height(34.dp).clip(CircleShape).background(pillBg).tactilePress(pressedScale = 0.92f, onClick = { onSelect(collection) }).padding(horizontal = if (isSelected) 10.dp else 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Brush.linearGradient(listOf(collection.orbPrimary, collection.orbSecondary))).border(1.dp, onStage.copy(alpha = 0.26f), CircleShape))

        AnimatedVisibility(isSelected, enter = expandEnter, exit = shrinkExit) {
          Text(
            text = collection.label,
            fontFamily = CardFonts.brandDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = onActiveContainer,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PresetGallerySheet(selectedPresetId: String?, dockSurface: Color, tonalContainer: Color, onTonalContainer: Color, activeContainer: Color, onActiveContainer: Color, onStage: Color, onStageMuted: Color, finishLabel: (CardFinish) -> String, shaderLabel: (CardShader) -> String, onSelectPreset: (CardPreset) -> Unit, onDismiss: () -> Unit) {
  val sheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  val haptics = LocalHapticFeedback.current
  var groupBy by remember { mutableStateOf(PresetGroupBy.COLOR) }

  val groups: List<Pair<String, List<CardPreset>>> = remember(groupBy) {
    when (groupBy) {
      PresetGroupBy.COLOR -> PresetCollection.entries.map { col ->
        col.label to CardPresets.all.filter { it.collection == col }
      }.filter { it.second.isNotEmpty() }

      PresetGroupBy.FINISH -> CardFinish.entries.map { fin ->
        finishLabel(fin) to CardPresets.all.filter { it.finish == fin }
      }.filter { it.second.isNotEmpty() }

      PresetGroupBy.SHADER -> CardShader.entries.map { sh ->
        shaderLabel(sh) to CardPresets.all.filter { it.shader == sh }
      }.filter { it.second.isNotEmpty() }
    }
  }

  val groupOptions = PresetGroupBy.entries
  val interactions = remember { List(groupOptions.size) { MutableInteractionSource() } }
  val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
  val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
  val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
  val toggleColors = ToggleButtonDefaults.colors(
    containerColor = tonalContainer,
    contentColor = onTonalContainer,
    checkedContainerColor = activeContainer,
    checkedContentColor = onActiveContainer,
  )

  val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

  ModalBottomSheet(onDismiss, sheetState = sheetState, shape = sheetShape, containerColor = dockSurface, contentColor = onStage) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp)) {
      Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column {
          Text(
            text = "Preset Library",
            fontFamily = CardFonts.brandDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = onStage,
          )

          Text(
            text = "${CardPresets.all.size} curated card surfaces",
            fontFamily = CardFonts.brandDisplay,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = onStageMuted,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) }, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        groupOptions.forEachIndexed { index, option ->
          val shapes = when (index) {
            0 -> leadingShapes
            groupOptions.lastIndex -> trailingShapes
            else -> middleShapes
          }

          val checked = groupBy == option
          val onSelectGroup: (Boolean) -> Unit = { isChecked ->
            if (isChecked) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              groupBy = option
            }
          }

          customItem(
            buttonGroupContent = {
              ToggleButton(checked, onSelectGroup, Modifier.weight(1f).height(40.dp).animateWidth(interactions[index]), shapes = shapes, colors = toggleColors, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), interactionSource = interactions[index]) {
                Text(
                  text = option.label,
                  fontFamily = CardFonts.brandDisplay,
                  fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 12.5.sp,
                  maxLines = 1,
                )
              }
            },
            menuContent = { state ->
              DropdownMenuItem(
                text = { Text(option.label) },
                onClick = {
                  groupBy = option
                  state.dismiss()
                },
              )
            },
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      LazyColumn(Modifier.fillMaxWidth().height(460.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        groups.forEach { (sectionTitle, presets) ->
          item(key = "header_$sectionTitle") {
            Text(
              text = "${sectionTitle.uppercase()}  ·  ${presets.size}",
              fontFamily = CardFonts.brandDisplay,
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.5.sp,
              letterSpacing = 1.4.sp,
              color = onStageMuted,
            )
          }

          val rows = presets.chunked(2)
          items(rows, key = { row -> "row_${sectionTitle}_${row.first().id}" }) { rowPresets ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
              rowPresets.forEach { preset ->
                val selected = preset.id == selectedPresetId
                val spec = remember(preset) { CardPresets.fromPreset(preset) }
                val outerShape = RoundedCornerShape(18.dp)
                val innerShape = RoundedCornerShape(14.dp)
                val onPickPreset = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectPreset(preset)
                  onDismiss()
                }

                Column(Modifier.weight(1f).tactilePress(pressedScale = 0.95f, onClick = onPickPreset)) {
                  Box(Modifier.fillMaxWidth().aspectRatio(1.586f).border(if (selected) 2.5.dp else 1.dp, if (selected) activeContainer else onStage.copy(alpha = 0.14f), outerShape).padding(4.dp).clip(innerShape).cardShaderSurface(spec, { Offset.Zero }, cornerRadius = 14.dp, animateTime = false, morphTransitions = false))

                  Spacer(Modifier.height(6.dp))

                  Text(
                    text = preset.name,
                    fontFamily = CardFonts.brandDisplay,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = onStage,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )

                  Text(
                    text = "${shaderLabel(preset.shader)}  ·  ${finishLabel(preset.finish)}",
                    fontFamily = CardFonts.brandDisplay,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    color = onStageMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              if (rowPresets.size == 1) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}
