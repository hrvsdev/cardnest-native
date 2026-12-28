package app.cardnest.ui.screens.wallet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.cardnest.R
import app.cardnest.domain.card.CardDraft
import app.cardnest.domain.card.CardFormatter
import app.cardnest.domain.model.CardType
import app.cardnest.ui.components.card.CardAtmosphere
import app.cardnest.ui.components.rememberIcon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What can be typed, each in its place on the card. The [isSmall] ones are typed with the card held nearer. */
internal enum class CardField(val isSmall: Boolean) { NUMBER(false), EXPIRY(true), CVV(true), BANK(true) }

/** What is typed into the form. Kept only as long as the form is open and never saved with the screen, as it is a whole card. */
@Stable
internal class CardFormState(private val suggestedName: String) {
  val number = TextFieldState()
  val expiry = TextFieldState()
  val cvv = TextFieldState()
  val name = TextFieldState(suggestedName)
  val issuer = TextFieldState()
  val nickname = TextFieldState()
  val pin = TextFieldState()
  val notes = TextFieldState()
  var type by mutableStateOf<CardType?>(null)

  /** Set once saving was tried with something missing, so the fields say what they need. */
  var isMissingShown by mutableStateOf(false)

  /** Where on the card is typed right now. */
  var active by mutableStateOf<CardField?>(null)
    private set
  val isOnBack get() = active == CardField.CVV
  private var lastOnFront = CardField.NUMBER

  val numberFocus = FocusRequester()
  val expiryFocus = FocusRequester()
  val cvvFocus = FocusRequester()
  val issuerFocus = FocusRequester()

  val draft by derivedStateOf {
    CardDraft(
      number = number.text.toString(),
      expiry = expiry.text.toString(),
      cvv = cvv.text.toString(),
      name = name.text.toString(),
      issuer = issuer.text.toString(),
      nickname = nickname.text.toString(),
      type = type,
      pin = pin.text.toString(),
      notes = notes.text.toString(),
    )
  }

  fun onFocus(field: CardField, isFocused: Boolean) {
    if (isFocused) {
      active = field
      if (field != CardField.CVV) lastOnFront = field
    } else if (active == field) {
      active = null
    }
  }

  /** Begins typing at the part of the card that was tapped, as shares of its width and height. */
  fun focusAt(x: Float, y: Float) = when {
    isOnBack -> cvvFocus
    y < 0.36f -> issuerFocus
    y < 0.7f -> numberFocus
    x < 0.55f -> expiryFocus
    else -> cvvFocus
  }.requestFocus()

  /** Goes on typing on the side the card was turned to by hand. */
  fun focusSide(isBack: Boolean) {
    if (isBack == isOnBack) return
    if (isBack) cvvFocus.requestFocus()
    else when (lastOnFront) {
      CardField.EXPIRY -> expiryFocus
      CardField.BANK -> issuerFocus
      else -> numberFocus
    }.requestFocus()
  }

  val isTouched get() = draft != CardDraft(name = suggestedName)
}

private val NumberInput = InputTransformation { keepOnly(CardDraft.cleanNumber(asCharSequence().toString())) }
private val ExpiryInput = InputTransformation { keepOnly(CardDraft.cleanExpiry(asCharSequence().toString())) }
private fun digitsInput(most: () -> Int) = InputTransformation { keepOnly(CardFormatter.stripDigits(asCharSequence().toString()).take(most())) }

private fun TextFieldBuffer.keepOnly(clean: String) {
  // Another digit typed into a full field is refused, or it would push out the last one unnoticed.
  if (length == originalText.length + 1 && clean.length == originalText.length) revertAllChanges()
  else if (!asCharSequence().contentEquals(clean)) replace(0, length, clean)
}

private val NumberOutput = OutputTransformation {
  val digits = asCharSequence().toString()
  CardFormatter.formatNumber(digits, CardDraft(number = digits).network).forEachIndexed { index, char -> if (char == ' ') insert(index, " ") }
}
private val ExpiryOutput = OutputTransformation { if (length > 2) insert(2, "/") }

/** Takes what is typed, without being seen: it shows on the card itself. A field that is full hands over to the next. */
@Composable
internal fun CardEntry(form: CardFormState, modifier: Modifier = Modifier) {
  val focus = LocalFocusManager.current
  LaunchedEffect(form) {
    launchHandOver({ form.draft.number.length }, { form.draft.isNumberDone }) { form.expiryFocus.requestFocus() }
    launchHandOver({ form.draft.expiry.length }, { !form.draft.isExpiryMissing && !form.draft.isExpired }) { form.cvvFocus.requestFocus() }
    launchHandOver({ form.draft.cvv.length }, { form.draft.isCvvDone }) { form.issuerFocus.requestFocus() }
  }

  PrivateTyping {
    // Side by side, as a screen reader leaves out what is covered. None of them takes a touch: the card does.
    Box(modifier) {
      Row(Modifier.fillMaxSize()) {
        HiddenField(form, CardField.NUMBER, form.number, "Card number", form.numberFocus, NumberInput, NumberOutput) { form.expiryFocus.requestFocus() }
        HiddenField(form, CardField.EXPIRY, form.expiry, "Expiry", form.expiryFocus, ExpiryInput, ExpiryOutput) { form.cvvFocus.requestFocus() }
        HiddenField(form, CardField.CVV, form.cvv, form.draft.network.cvvLabel, form.cvvFocus, digitsInput { form.draft.network.cvvLength.last }) { form.issuerFocus.requestFocus() }
        HiddenField(form, CardField.BANK, form.issuer, "Bank", form.issuerFocus) { focus.clearFocus() }
      }
      Spacer(Modifier.fillMaxSize().pointerInput(Unit) {})
    }
  }
}

@Composable
private fun RowScope.HiddenField(form: CardFormState, field: CardField, state: TextFieldState, label: String, focus: FocusRequester, input: InputTransformation? = null, output: OutputTransformation? = null, onEnter: () -> Unit) {
  val isText = field == CardField.BANK
  // The caret on the card is always at the end, so the one in here has to be. With nothing selected, nothing can be copied either.
  LaunchedEffect(state) { snapshotFlow { state.selection != TextRange(state.text.length) }.collect { if (it) state.edit { placeCursorAtEnd() } } }
  BasicTextField(
    state = state,
    modifier = Modifier
      .weight(1f)
      .fillMaxHeight()
      .focusRequester(focus)
      .onFocusChanged { form.onFocus(field, it.isFocused) }
      .semantics {
        contentDescription = label
        if (field == CardField.CVV) password()
        // Kept from autofill services, which would be sent what is typed.
        contentDataType = ContentDataType.None
      },
    inputTransformation = input,
    outputTransformation = output,
    textStyle = TextStyle(color = Color.Transparent),
    cursorBrush = SolidColor(Color.Transparent),
    keyboardOptions = KeyboardOptions(
      capitalization = if (isText) KeyboardCapitalization.Words else KeyboardCapitalization.None,
      autoCorrectEnabled = false,
      keyboardType = if (isText) KeyboardType.Text else KeyboardType.NumberPassword,
      imeAction = if (isText) ImeAction.Done else ImeAction.Next,
    ),
    onKeyboardAction = { onEnter() },
    lineLimits = TextFieldLineLimits.SingleLine,
  )
}

/** One line under the card, there only when something is wrong with what is typed right now. */
@Composable
internal fun CardEntryProblem(form: CardFormState, modifier: Modifier = Modifier) {
  val draft = form.draft
  val problem = when (form.active) {
    CardField.NUMBER -> if (draft.isNumberDoubtful) "Check this number" else if (form.isMissingShown && draft.isNumberMissing) (if (draft.number.isEmpty()) "Card number needed" else "Some digits are missing") else null
    CardField.EXPIRY -> if (draft.isExpired) "This card has expired" else if (form.isMissingShown && draft.isExpiryMissing) "Expiry needed" else null
    CardField.CVV -> if (form.isMissingShown && draft.isCvvWrong) "${draft.network.cvvLabel} needs ${draft.network.cvvLength.first} digits" else null
    else -> null
  }
  AnimatedContent(problem, modifier.fillMaxWidth(), transitionSpec = { fadeIn(tween(160, delayMillis = 90)) togetherWith fadeOut(tween(90)) }, contentAlignment = Alignment.TopCenter, label = "entryProblem") {
    if (it != null) Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
  }
}

// Only typing hands over. Going back into a full field to correct it does not.
private fun CoroutineScope.launchHandOver(length: () -> Int, isDone: () -> Boolean, next: () -> Unit) {
  launch {
    var before = length()
    snapshotFlow { length() to isDone() }.collect { (now, done) ->
      if (now > before && done) next()
      before = now
    }
  }
}

/** In place of the Wallet's own header while the form is open. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CardFormHeader(room: CardAtmosphere, onClose: () -> Unit, onSave: () -> Unit, modifier: Modifier = Modifier) {
  Row(modifier.fillMaxWidth().height(HEADER_HEIGHT), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    IconButton(onClose, IconButtonDefaults.shapes(), colors = IconButtonDefaults.iconButtonColors(contentColor = room.onStage)) {
      Icon(rememberIcon(R.drawable.ic_add), "Close", Modifier.size(24.dp).graphicsLayer { rotationZ = 45f })
    }
    Button(onSave, ButtonDefaults.shapes(), colors = ButtonDefaults.buttonColors(containerColor = room.activeContainer, contentColor = room.onActiveContainer)) { Text("Save") }
  }
}
