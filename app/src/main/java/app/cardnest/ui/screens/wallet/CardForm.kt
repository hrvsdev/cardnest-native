package app.cardnest.ui.screens.wallet

import android.os.SystemClock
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.cardnest.ui.components.ControlInk
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.SwapText
import app.cardnest.ui.screens.showcase.heroBackdrop
import app.cardnest.ui.screens.showcase.roomControlColors
import app.cardnest.ui.screens.showcase.roomInk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What can be typed, each in its place on the card, but for the notes. The [isSmall] ones are typed with the card held nearer. */
internal enum class CardField(val isSmall: Boolean, val isOnBack: Boolean = false, val isText: Boolean = false) {
  NUMBER(false),
  EXPIRY(true),
  CVV(true, isOnBack = true),
  BANK(true, isText = true),
  CARD_NAME(true, isText = true),
  PIN(true, isOnBack = true),
  HOLDER(true, isOnBack = true, isText = true),
  NOTES(false, isText = true),
}

private const val MAX_PIN = 6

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
    private set

  /** None is a choice as well, and not the same as not having chosen yet. */
  var isTypeChosen by mutableStateOf(false)
    private set

  fun choose(type: CardType?) {
    this.type = type
    isTypeChosen = true
  }

  /** Set once saving was tried with something missing, so the fields say what they need. */
  var isMissingShown by mutableStateOf(false)

  /** Where on the card is typed right now. */
  var active by mutableStateOf<CardField?>(null)
    private set
  val isOnBack get() = active?.isOnBack == true
  private var lastOnFront = CardField.NUMBER

  /** Where was typed last, also once nothing is anymore. */
  var last by mutableStateOf(CardField.NUMBER)
    private set

  val numberFocus = FocusRequester()
  val expiryFocus = FocusRequester()
  val cvvFocus = FocusRequester()
  val issuerFocus = FocusRequester()
  val nicknameFocus = FocusRequester()
  val pinFocus = FocusRequester()
  val nameFocus = FocusRequester()
  val notesFocus = FocusRequester()

  /** The field that has the caret of the system. It keeps it until the keyboard is out of sight, which would otherwise turn into another one on its way. */
  private var held: CardField? = null
  var showKeyboard: () -> Unit = {}

  /** Nothing was typed yet, not even begun. */
  var isFresh by mutableStateOf(true)
    private set

  private var begunAt = 0L

  /** So lately that a keyboard leaving now was not put away: the system can take it back when it is asked for just as it has left. */
  val hasJustBegun get() = SystemClock.uptimeMillis() - begunAt < 350L

  fun begin(field: CardField) {
    begunAt = SystemClock.uptimeMillis()
    if (held != field) {
      focusOf(field).requestFocus()
      return
    }
    onFocus(field, true)
    showKeyboard()
  }

  /** Nothing is typed anymore, though the keyboard may still be leaving. */
  fun rest() {
    active = null
  }

  private fun focusOf(field: CardField) = when (field) {
    CardField.NUMBER -> numberFocus
    CardField.EXPIRY -> expiryFocus
    CardField.CVV -> cvvFocus
    CardField.BANK -> issuerFocus
    CardField.CARD_NAME -> nicknameFocus
    CardField.PIN -> pinFocus
    CardField.HOLDER -> nameFocus
    CardField.NOTES -> notesFocus
  }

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
      isFresh = false
      held = field
      active = field
      last = field
      if (!field.isOnBack && field != CardField.NOTES) lastOnFront = field
    } else {
      if (held == field) held = null
      if (active == field) active = null
    }
  }

  /** Begins typing at the part of the side in sight that was tapped, as shares of its width and height. [isPastBank] is where the card's own name is. */
  fun focusAt(x: Float, y: Float, isBack: Boolean, isPastBank: Boolean) = begin(
    when {
      isBack && y > 0.76f -> CardField.HOLDER
      isBack && x > 0.42f && (pin.text.isNotEmpty() || active == CardField.PIN) -> CardField.PIN
      isBack -> CardField.CVV
      y < 0.36f -> if (isPastBank && nickname.text.isNotEmpty()) CardField.CARD_NAME else CardField.BANK
      y < 0.7f -> CardField.NUMBER
      x < 0.55f -> CardField.EXPIRY
      else -> CardField.CVV
    },
  )

  /** Goes on typing on the side the card was turned to by hand. */
  fun focusSide(isBack: Boolean) {
    // With nothing being typed the card is only looked at.
    if (active == null || active == CardField.NOTES || isBack == isOnBack) return
    begin(if (isBack) CardField.CVV else lastOnFront)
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
internal fun CardEntry(form: CardFormState, onDone: () -> Unit, modifier: Modifier = Modifier) {
  LaunchedEffect(form) {
    launchHandOver({ form.draft.number.length }, { form.draft.isNumberDone }) { form.begin(CardField.EXPIRY) }
    launchHandOver({ form.draft.expiry.length }, { !form.draft.isExpiryMissing && !form.draft.isExpired }) { form.begin(CardField.CVV) }
    launchHandOver({ form.draft.cvv.length }, { form.draft.isCvvDone }) { form.begin(CardField.BANK) }
  }

  // Kept, as a field starts anew with another one, and loses what is typed just then.
  val cvvInput = remember(form) { digitsInput { form.draft.network.cvvLength.last } }
  val pinInput = remember { digitsInput { MAX_PIN } }
  PrivateTyping {
    // Side by side, as a screen reader leaves out what is covered. None of them takes a touch: the card does.
    Box(modifier) {
      Row(Modifier.fillMaxSize()) {
        HiddenField(form, CardField.NUMBER, form.number, "Card number", form.numberFocus, NumberInput, NumberOutput) { form.begin(CardField.EXPIRY) }
        HiddenField(form, CardField.EXPIRY, form.expiry, "Expiry", form.expiryFocus, ExpiryInput, ExpiryOutput) { form.begin(CardField.CVV) }
        HiddenField(form, CardField.CVV, form.cvv, form.draft.network.cvvLabel, form.cvvFocus, cvvInput) { form.begin(CardField.BANK) }
        HiddenField(form, CardField.BANK, form.issuer, "Bank", form.issuerFocus) { onDone() }
        HiddenField(form, CardField.CARD_NAME, form.nickname, "Card name", form.nicknameFocus) { onDone() }
        HiddenField(form, CardField.PIN, form.pin, "PIN", form.pinFocus, pinInput) { onDone() }
        HiddenField(form, CardField.HOLDER, form.name, "Name on card", form.nameFocus) { onDone() }
      }
      Spacer(Modifier.fillMaxSize().pointerInput(Unit) {})
    }
  }
}

@Composable
private fun RowScope.HiddenField(form: CardFormState, field: CardField, state: TextFieldState, label: String, focus: FocusRequester, input: InputTransformation? = null, output: OutputTransformation? = null, onEnter: () -> Unit) {
  val isText = field.isText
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
        if (field == CardField.CVV || field == CardField.PIN) password()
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
      imeAction = if (isText || field == CardField.PIN) ImeAction.Done else ImeAction.Next,
    ),
    onKeyboardAction = { onEnter() },
    lineLimits = TextFieldLineLimits.SingleLine,
  )
}

/** One line under the card, there only when something is wrong with what is typed right now. */
@Composable
internal fun CardEntryProblem(form: CardFormState, isRoomLight: Boolean, modifier: Modifier = Modifier) {
  val draft = form.draft
  val problem = when (form.active) {
    CardField.NUMBER -> if (draft.isNumberDoubtful) "Check this number" else if (form.isMissingShown && draft.isNumberMissing) (if (draft.number.isEmpty()) "Card number needed" else "Some digits are missing") else null
    CardField.EXPIRY -> if (draft.isExpired) "This card has expired" else if (form.isMissingShown && draft.isExpiryMissing) "Expiry needed" else null
    CardField.CVV -> if (form.isMissingShown && draft.isCvvWrong) "${draft.network.cvvLabel} needs ${draft.network.cvvLength.first} digits" else null
    else -> null
  }
  AnimatedContent(problem, modifier.fillMaxWidth(), transitionSpec = { fadeIn(tween(160, delayMillis = 90)) togetherWith fadeOut(tween(90)) }, contentAlignment = Alignment.TopCenter, label = "entryProblem") {
    if (it != null) Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium, color = if (isRoomLight) Color(0xFFA52A20) else Color(0xFFFFB4AB), textAlign = TextAlign.Center)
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

/** In place of the Wallet's own header while the form is open. While something is typed the button only ends that, as there is more to see before saving. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CardFormHeader(atmosphere: AnimatedAtmosphere, isTyping: Boolean, onClose: () -> Unit, onDone: () -> Unit, onSave: () -> Unit, modifier: Modifier = Modifier) {
  Row(modifier.fillMaxWidth().height(HEADER_HEIGHT), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    IconButton(onClose, IconButtonDefaults.shapes(), Modifier.roomInk { atmosphere.onStage.value }) {
      Icon(rememberIcon(R.drawable.ic_add), "Close", Modifier.size(24.dp).graphicsLayer { rotationZ = 45f })
    }
    Button(if (isTyping) onDone else onSave, ButtonDefaults.shapes(), Modifier.roomControlColors(atmosphere) { heroBackdrop(atmosphere) }, colors = ButtonDefaults.buttonColors(containerColor = ControlInk.ACTIVE, contentColor = ControlInk.ON_ACTIVE)) { SwapText(if (isTyping) "Done" else "Save", LocalTextStyle.current, color = LocalContentColor.current) }
  }
}
