package app.cardnest.ui.screens.wallet

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import app.cardnest.R
import app.cardnest.ui.components.ControlInk
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.PresetCardShadow
import app.cardnest.ui.screens.showcase.roomControlColors
import app.cardnest.ui.screens.showcase.roomInk

internal val PILL_HEIGHT = 60.dp
private val PILL_WIDTH = 256.dp
private val PILL_INSET = 6.dp
private val PILL_PRESSED_CORNER = 22.dp
private val ICON_SIZE = 22.dp
private val ICON_GAP = 12.dp

// Lighter than a light room and lifted off it by its shadow. Any tone in between is too close to the background to be seen.
internal fun pillColor(atmosphere: AnimatedAtmosphere, isLight: Boolean): Color =
  if (isLight) lerp(atmosphere.dockSurface.value, Color.White, 0.7f) else atmosphere.tonalContainer.value

/**
 * One floating search pill with Add set into its end. While searching it widens to [openWidth], its label gives way to [query], and
 * Add turns into Close. Add does nothing yet.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WalletSearchPill(isSearching: Boolean, query: TextFieldState, openWidth: Dp, atmosphere: AnimatedAtmosphere, isLight: Boolean, haptics: CardNestHaptics, onSearch: () -> Unit, onClose: () -> Unit, onEnter: () -> Unit, modifier: Modifier = Modifier) {
  val searchTouch = remember { MutableInteractionSource() }
  val addTouch = remember { MutableInteractionSource() }
  val isSearchPressed by searchTouch.collectIsPressedAsState()
  val isAddPressed by addTouch.collectIsPressedAsState()
  val keyboard = LocalSoftwareKeyboardController.current

  // Whichever is pressed, both change shape. The inner corner is always the outer one less the space between, so they stay parallel.
  val corner by animateDpAsState(if (isSearchPressed || isAddPressed) PILL_PRESSED_CORNER else PILL_HEIGHT / 2, CardNestMotion.fastSpatial(), label = "pillCorner")
  // Only read while laying out and drawing, so widening does not compose the pill again on every frame.
  val opened = animateFloatAsState(if (isSearching) 1f else 0f, CardNestMotion.layoutSpring(0.001f), label = "pillOpened")
  val turned = animateFloatAsState(if (isSearching) 1f else 0f, CardNestMotion.defaultSpatial(), label = "pillTurned")

  // The buttons only shape their ripple. What is seen is drawn below, as a press on one also changes the other.
  val pillShapes = ButtonDefaults.shapes(CircleShape, RoundedCornerShape(PILL_PRESSED_CORNER))
  val addShapes = IconButtonDefaults.shapes(CircleShape, RoundedCornerShape(PILL_PRESSED_CORNER - PILL_INSET))

  val pillColor = { pillColor(atmosphere, isLight) }

  // Its own layer, so a press does not draw the whole Wallet again.
  Box(modifier.graphicsLayer {}.height(PILL_HEIGHT).layout { measurable, constraints ->
    val width = lerp(PILL_WIDTH, openWidth, opened.value).roundToPx()
    val pill = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(width, pill.height) { pill.place(0, 0) }
  }) {
    PresetCardShadow(CircleShape, { atmosphere.lightMix.value }, sizeFactor = 2f)

    Button(
      onClick = {
        if (isSearching) {
          keyboard?.show()
        } else {
          haptics.segmentTick()
          onSearch()
        }
      },
      shapes = pillShapes,
      // While searching the field speaks for itself.
      modifier = Modifier.matchParentSize().then(if (isSearching) Modifier.clearAndSetSemantics {} else Modifier).drawBehind { drawRoundRect(pillColor(), cornerRadius = CornerRadius(corner.toPx())) },
      colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface),
      contentPadding = PaddingValues(start = ICON_SIZE, end = PILL_HEIGHT),
      interactionSource = searchTouch,
    ) {
      Icon(rememberIcon(R.drawable.ic_search), null, Modifier.size(ICON_SIZE).roomInk { atmosphere.onTonalContainer.value })
      Spacer(Modifier.width(ICON_GAP))
      Text(
        text = "Search cards",
        modifier = Modifier.weight(1f).graphicsLayer { alpha = if (isSearching && query.text.isNotEmpty()) 0f else 1f - 0.3f * opened.value }.roomInk { atmosphere.onTonalContainer.value },
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (isSearching) {
      SearchField(
        query = query,
        onEnter = onEnter,
        modifier = Modifier
          .align(Alignment.CenterStart)
          .padding(start = ICON_SIZE * 2 + ICON_GAP, end = PILL_HEIGHT + 4.dp)
          .fillMaxWidth()
          .roomInk { atmosphere.onTonalContainer.value },
      )
    }

    FilledIconButton(
      onClick = {
        haptics.segmentTick()
        if (isSearching) onClose()
      },
      shapes = addShapes,
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = PILL_INSET)
        .size(PILL_HEIGHT - PILL_INSET * 2)
        .roomControlColors(atmosphere, backdropProvider = pillColor)
        // Close has no fill of its own, only the ripple when pressed. Its icon goes from the stand-in ON_ACTIVE to ON_TONAL.
        .drawBehind { drawRoundRect(ControlInk.ACTIVE, alpha = 1f - opened.value.coerceIn(0f, 1f), cornerRadius = CornerRadius((corner - PILL_INSET).toPx().coerceAtLeast(0f))) },
      colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.Transparent, contentColor = if (isSearching) ControlInk.ON_TONAL else ControlInk.ON_ACTIVE),
      interactionSource = addTouch,
    ) {
      Icon(rememberIcon(R.drawable.ic_add), if (isSearching) "Close search" else "Add card", Modifier.size(24.dp).graphicsLayer {
        rotationZ = 135f * turned.value
        colorFilter = ColorFilter.tint(Color(opened.value, 0f, 1f - opened.value))
      })
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SearchField(query: TextFieldState, onEnter: () -> Unit, modifier: Modifier) {
  val focus = remember { FocusRequester() }
  LaunchedEffect(focus) { focus.requestFocus() }

  // What is typed here can be part of a card number, so the keyboard is asked not to learn from it.
  InterceptPlatformTextInput({ request, next ->
    next.startInputMethod(object : PlatformTextInputMethodRequest {
      override fun createInputConnection(outAttributes: EditorInfo): InputConnection {
        val connection = request.createInputConnection(outAttributes)
        outAttributes.imeOptions = outAttributes.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        return connection
      }
    })
  }) {
    BasicTextField(
      state = query,
      modifier = modifier.height(PILL_HEIGHT).focusRequester(focus).semantics {
        if (query.text.isEmpty()) contentDescription = "Search cards"
        // Kept from autofill services, which would be sent what is typed.
        contentDataType = ContentDataType.None
      },
      textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
      cursorBrush = SolidColor(Color.White),
      keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
      onKeyboardAction = { onEnter() },
      lineLimits = TextFieldLineLimits.SingleLine,
      decorator = { field -> Box(contentAlignment = Alignment.CenterStart) { field() } },
    )
  }
}

