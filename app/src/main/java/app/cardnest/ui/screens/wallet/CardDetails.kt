package app.cardnest.ui.screens.wallet

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.cardnest.domain.model.CardType
import app.cardnest.ui.motion.CardNestHaptics
import app.cardnest.ui.motion.CardNestMotion
import app.cardnest.ui.screens.showcase.AnimatedAtmosphere
import app.cardnest.ui.screens.showcase.fadeAtEdge
import app.cardnest.ui.screens.showcase.roomInk
import app.cardnest.ui.theme.CardFonts
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.takeWhile

// The text lines up with the name of the look on the other page.
private val INSET = 24.dp
private val COLUMN_GAP = 12.dp
private val LINE = 1.dp

private val ROW = 70.dp
private val NOTES_HEIGHT = 65.dp

/** All of it as it lies there, with a note of no more than one line. */
internal val DETAILS_HEIGHT = ROW * 3 + NOTES_HEIGHT

// The same in every row, whether there is something in it or not: as much air above the label as below the value, and enough between them to be two things.
private val LABEL_TOP = 13.dp
private val VALUE_TOP = 36.dp
private val NOTES_BOTTOM = 7.dp

// The room's ink colors the text, so here there is only how strong it is.
private val INK = Color.White
internal const val QUIET = 0.7f
private const val DULL = 0.5f
private const val LINE_STRENGTH = 0.11f

private val LABEL = TextStyle(fontFamily = CardFonts.appUi, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 16.sp)

// What is printed on the card is set in its type, as light as it is there.
private val PRINT = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, fontFeatureSettings = CardFonts.TABULAR_FEATURES)
private val BLANK_PRINT = PRINT.copy(fontWeight = FontWeight.Light)
private val CHOSEN_PRINT = PRINT.copy(fontWeight = FontWeight.SemiBold)
private val DOTS = TextStyle(fontFamily = CardFonts.appUi, fontWeight = FontWeight.Normal, fontSize = 15.5.sp, lineHeight = 22.sp, letterSpacing = 0.08.em)
private const val NOTES_BLANK = "Fees, offers, lounge visits"

private val CARET_ROOM = 4.dp

// Of the notes above the keyboard.
private const val NOTE_LINES = 6
private val SCROLL_FADE = 22.dp
private val ROWS_FADE = 28.dp

// A finger presses the words themselves in. Nothing lights up around them.
private const val PRESSED_SCALE = 0.955f
private const val PRESSED_STRENGTH = 0.6f

// Three columns: the codes begin where the last of the three types does.
private const val WIDE = 2f
private const val NARROW = 1f

/**
 * What else there is to know about a card, printed on the dock itself between thin lines: always the label above and the value below it, all beginning in
 * one of three columns. What is missing is shown quietly in its place. What has a place on the card is written there, after a tap on it here. Nothing is
 * hidden, as it is still being checked.
 *
 * Only the notes are written right here. As [notesOnly] goes to 1 the rest rides up out of the dock, until their label is at its top. It stays there, and
 * the note scrolls below it once it is higher than [room] at rest, or [notesRoom] above the keyboard. The page itself scrolls only if the text is so large
 * that even one line of a note has no room.
 */
@Composable
internal fun CardDetails(
  form: CardFormState,
  isReady: Boolean,
  atmosphere: AnimatedAtmosphere,
  haptics: CardNestHaptics,
  topPad: Dp,
  notesOnly: () -> Float,
  lost: () -> Float,
  room: () -> Float,
  notesRoom: () -> Float,
  onHeight: (Int) -> Unit,
  onNotesHeight: (Int) -> Unit,
) {
  val draft = form.draft
  val density = LocalDensity.current
  val textScale = density.fontScale.coerceAtLeast(1f)
  val isWritable = isReady && form.active == null
  // The first label has air above it already.
  val top = topPad - LABEL_TOP / 2
  val rowsHeight = with(density) { (ROW * textScale).roundToPx() } * 3
  val leastNotes = with(density) { (NOTES_HEIGHT * textScale).roundToPx() }
  val mostWritten = leastNotes + with(density) { (PRINT.lineHeight.toPx() * (NOTE_LINES - 1)).roundToInt() }
  // All of the note with its label, however much of it can be seen.
  var wholeNotes by remember { mutableIntStateOf(leastNotes) }
  LaunchedEffect(wholeNotes, leastNotes, rowsHeight) {
    onHeight(rowsHeight + maxOf(wholeNotes, leastNotes))
    onNotesHeight(wholeNotes.coerceIn(leastNotes, mostWritten))
  }
  // Where the dock is going, not where it is: a new line is there at once and comes up with the dock, so nothing has to scroll for it.
  val seenNotes = {
    val atRest = minOf(wholeNotes.toFloat(), room() - rowsHeight)
    val written = minOf(wholeNotes.toFloat(), mostWritten.toFloat(), notesRoom())
    lerp(atRest, written, notesOnly()).roundToInt().coerceAtLeast(leastNotes)
  }
  val page = rememberScrollState()
  val isCrowded by remember(rowsHeight, leastNotes) { derivedStateOf { rowsHeight + leastNotes > room() + 1f } }
  Layout(
    modifier = (if (isCrowded) Modifier.softEdges(page).verticalScroll(page) else Modifier).padding(top = top, bottom = topPad - top).padding(horizontal = INSET),
    content = {
      Column(Modifier.ridingUp(notesOnly, under = top, lost) { if (isCrowded) page.value else 0 }) {
        Row(Modifier.fillMaxWidth().height(ROW * textScale).lineBelow(atmosphere).roomInk { atmosphere.onStage.value }) {
          Cell("Card name", draft.nickname, "Like Millennia", WIDE, isWritable) { form.begin(CardField.CARD_NAME) }
          Cell(draft.network.cvvLabel, draft.cvv, "•".repeat(draft.network.cvvLength.first), NARROW, isWritable) { form.begin(CardField.CVV) }
        }
        Row(Modifier.fillMaxWidth().height(ROW * textScale).lineBelow(atmosphere).roomInk { atmosphere.onStage.value }) {
          Cell("Name on card", draft.name, "As printed", WIDE, isWritable) { form.begin(CardField.HOLDER) }
          Cell("PIN", draft.pin, "••••", NARROW, isWritable) { form.begin(CardField.PIN) }
        }
        TypeRow(form, textScale, isWritable, atmosphere, haptics)
      }
      Notes(form, isReady, textScale, atmosphere, notesOnly, isCut = { wholeNotes > seenNotes() + 1 }) { wholeNotes = it }
    },
  ) { (rows, notes), constraints ->
    val seen = seenNotes()
    val above = (rowsHeight * (1f - notesOnly())).roundToInt()
    val rowsPlaced = rows.measure(Constraints.fixed(constraints.maxWidth, rowsHeight))
    val notesPlaced = notes.measure(Constraints.fixed(constraints.maxWidth, seen))
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else above + seen
    layout(constraints.maxWidth, height) {
      // Between pixels as well, or they would jerk against the edge of the dock as both come to rest.
      rowsPlaced.placeWithLayer(0, 0) { translationY = -rowsHeight * notesOnly() }
      notesPlaced.placeWithLayer(0, 0) { translationY = rowsHeight * (1f - notesOnly()) }
    }
  }
}

/** The rows go out under the top of the dock as a page does at the side of the screen: all of it is gone before it gets there. That edge is [under] above their place, and
 * [lost] is what the page has gone under it by itself. */
private fun Modifier.ridingUp(share: () -> Float, under: Dp, lost: () -> Float, scrolled: () -> Int) = graphicsLayer {
  compositingStrategy = if (share() > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
  // The last divider comes to rest a little below the edge, and is gone before it stops.
  alpha = 1f - ((share() - 0.75f) / 0.2f).coerceIn(0f, 1f)
}.drawWithContent {
  if (share() >= 1f) return@drawWithContent
  drawContent()
  if (share() <= 0f) return@drawWithContent
  val travelled = share() * size.height + lost()
  if (travelled > 0f) fadeAtEdge(Orientation.Vertical, edge = travelled - under.toPx() + scrolled(), travelled, reach = ROWS_FADE)
}

/** What there is no room for goes out softly under both edges. With [isCut] false the lower one is left alone, as what is there only waits for the dock. */
private fun Modifier.softEdges(scroll: ScrollState, isCut: () -> Boolean = { true }) = graphicsLayer { compositingStrategy = if (scroll.maxValue > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto }.drawWithContent {
  drawContent()
  val reach = SCROLL_FADE.toPx()
  val above = (scroll.value / reach).coerceIn(0f, 1f)
  val below = if (isCut()) ((scroll.maxValue - scroll.value) / reach).coerceIn(0f, 1f) else 0f
  if (above > 0f) drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 1f - above), Color.Black), endY = reach), blendMode = BlendMode.DstIn)
  if (below > 0f) drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Black.copy(alpha = 1f - below)), startY = size.height - reach, endY = size.height), blendMode = BlendMode.DstIn)
}

private fun Modifier.lineBelow(atmosphere: AnimatedAtmosphere) = drawBehind {
  val y = size.height - LINE.toPx() / 2f
  drawLine(atmosphere.onStage.value.copy(alpha = LINE_STRENGTH), Offset(0f, y), Offset(size.width, y), LINE.toPx())
}

/** Gives way under a finger, from where the text begins, so it stays in its column. */
@Composable
private fun Modifier.pressedIn(source: MutableInteractionSource): Modifier {
  val isPressed by source.collectIsPressedAsState()
  val pressed = animateFloatAsState(if (isPressed) 1f else 0f, CardNestMotion.fastSpatial(), label = "pressedIn")
  return graphicsLayer {
    transformOrigin = TransformOrigin(0f, 0.5f)
    scaleX = lerp(1f, PRESSED_SCALE, pressed.value)
    scaleY = scaleX
    alpha = lerp(1f, PRESSED_STRENGTH, pressed.value.coerceIn(0f, 1f))
  }
}

/**
 * Moves [text] left by the air its first letter has beside it, which is not the same in two fonts, sizes or letters. So what is seen of a label and of its
 * value begins at the same line.
 */
@Composable
private fun Modifier.flushLeft(text: String, style: TextStyle): Modifier {
  val typeface by LocalFontFamilyResolver.current.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal)
  val first = if (text.isEmpty()) "" else text.take(Character.charCount(text.codePointAt(0)))
  val air = remember(first, typeface, style.fontFeatureSettings) {
    // Bounds are whole pixels, so it is measured large.
    val paint = Paint().apply {
      this.typeface = typeface as? Typeface
      textSize = 1000f
      fontFeatureSettings = style.fontFeatureSettings
    }
    Rect().also { paint.getTextBounds(first, 0, first.length, it) }.left / 1000f
  }
  return offset { IntOffset(-(air * style.fontSize.toPx()).roundToInt(), 0) }
}

@Composable
private fun Label(text: String, textScale: Float) = Text(text, Modifier.offset(y = LABEL_TOP * textScale).flushLeft(text, LABEL), style = LABEL, color = INK.copy(alpha = QUIET), maxLines = 1)

@Composable
private fun RowScope.Cell(label: String, value: String, blank: String, share: Float, isReady: Boolean, onClick: () -> Unit) {
  val textScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
  val isBlank = value.isBlank()
  val source = remember { MutableInteractionSource() }
  Box(Modifier.weight(share).fillMaxHeight().clickable(source, indication = null, enabled = isReady, role = Role.Button, onClick = onClick).pressedIn(source).padding(end = if (share == WIDE) COLUMN_GAP else 0.dp)) {
    Label(label, textScale)
    val shown = if (isBlank) blank else value
    val style = if (!isBlank) PRINT else if (blank[0] == '•') DOTS else BLANK_PRINT
    BasicText(
      text = shown,
      modifier = Modifier.padding(top = VALUE_TOP * textScale).flushLeft(shown, style),
      style = style.copy(color = if (isBlank) INK.copy(alpha = QUIET) else INK),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = if (isBlank && blank[0] == '•') DOTS.fontSize else PRINT.fontSize, stepSize = 0.5.sp),
    )
  }
}

/** Its three words begin in thirds, so the last of them lines up with the codes above it. It can be tapped again to have none. */
@Composable
private fun TypeRow(form: CardFormState, textScale: Float, isReady: Boolean, atmosphere: AnimatedAtmosphere, haptics: CardNestHaptics) {
  Box(Modifier.fillMaxWidth().height(ROW * textScale).lineBelow(atmosphere).roomInk { atmosphere.onStage.value }) {
    Label("Type", textScale)
    Row(Modifier.fillMaxSize().selectableGroup()) {
      for (each in CardType.entries) {
        Choice(each.displayName, isChosen = each == form.type, isOtherChosen = form.type != null && each != form.type, isReady, textScale, Modifier.weight(1f)) {
          haptics.segmentTick()
          form.type = if (form.type == each) null else each
        }
      }
    }
  }
}

/** One word to choose. The chosen one is bold, and the others go dull. */
@Composable
private fun Choice(name: String, isChosen: Boolean, isOtherChosen: Boolean, isReady: Boolean, textScale: Float, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val chosen = animateFloatAsState(if (isChosen) 1f else 0f, tween(220), label = "choiceChosen")
  val strength = animateFloatAsState(if (isOtherChosen) DULL else 1f, tween(220), label = "choiceStrength")
  val source = remember { MutableInteractionSource() }
  // Both weights lie over each other, so nothing moves.
  Box(modifier.fillMaxHeight().selectable(isChosen, source, indication = null, enabled = isReady, role = Role.RadioButton, onClick = onClick).pressedIn(source).padding(top = VALUE_TOP * textScale)) {
    Text(name, Modifier.flushLeft(name, PRINT).graphicsLayer { alpha = strength.value * (1f - chosen.value) }, style = PRINT, color = INK, maxLines = 1, softWrap = false)
    Text(name, Modifier.flushLeft(name, CHOSEN_PRINT).graphicsLayer { alpha = chosen.value }.clearAndSetSemantics {}, style = CHOSEN_PRINT, color = INK, maxLines = 1, softWrap = false)
  }
}

/** All of a note, as it was written, below its label, which stays where it is while the note scrolls. */
@Composable
private fun Notes(form: CardFormState, isReady: Boolean, textScale: Float, atmosphere: AnimatedAtmosphere, notesOnly: () -> Float, isCut: () -> Boolean, onHeight: (Int) -> Unit) {
  val isActive = form.active == CardField.NOTES
  val source = remember { MutableInteractionSource() }
  val scroll = rememberScrollState()
  val around = with(LocalDensity.current) { (VALUE_TOP * textScale).roundToPx() + NOTES_BOTTOM.roundToPx() }
  val textLayout = remember { arrayOfNulls<TextLayoutResult>(1) }
  LaunchedEffect(isActive) {
    if (isActive) {
      // The caret stays in sight while the keyboard takes the room away. From then on the field sees to it.
      snapshotFlow { notesOnly() to scroll.viewportSize }.takeWhile { (share, seen) ->
        val caret = textLayout[0]?.let { it.getCursorRect(form.notes.selection.end.coerceAtMost(it.layoutInput.text.length)) }
        if (caret != null) scroll.scrollTo(scroll.value.coerceIn((caret.bottom - seen).roundToInt().coerceAtLeast(0), maxOf(caret.top, caret.bottom - seen).roundToInt().coerceAtLeast(0)))
        share < 1f
      }.collect {}
    } else {
      // Empty lines at the end were only the way to the next one.
      val written = form.notes.text.trimEnd()
      if (written.length < form.notes.text.length) form.notes.edit { replace(written.length, length, "") }
      scroll.animateScrollTo(0, tween(420))
    }
  }
  Box(
    Modifier
      .fillMaxSize()
      // The caret stands a little left of the text, and the ink's layer would cut it off there.
      .layout { measurable, constraints ->
        val aside = CARET_ROOM.roundToPx()
        val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + aside, maxWidth = constraints.maxWidth + aside))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-aside, 0) }
      }
      .roomInk { atmosphere.onStage.value }
      .clickable(source, indication = null, enabled = isReady, role = Role.Button) { form.begin(CardField.NOTES) }
      .pressedIn(source)
      .padding(start = CARET_ROOM),
  ) {
    Label("Notes", textScale)
    if (form.notes.text.isEmpty() && !isActive) Text(NOTES_BLANK, Modifier.offset(y = VALUE_TOP * textScale).flushLeft(NOTES_BLANK, BLANK_PRINT), style = BLANK_PRINT, color = INK.copy(alpha = QUIET), maxLines = 1)
    PrivateTyping {
      BasicTextField(
        state = form.notes,
        enabled = isReady,
        modifier = Modifier
          .padding(top = VALUE_TOP * textScale, bottom = NOTES_BOTTOM)
          // Its lines begin with any letter, so they go by an upright one.
          .flushLeft("N", PRINT)
          .fillMaxWidth()
          .softEdges(scroll) {
            // A line that is just being started at the end is scrolled to at once.
            isCut() && !(isActive && form.notes.selection.end == form.notes.text.length)
          }
          .verticalScroll(scroll)
          .onSizeChanged { onHeight(it.height + around) }
          .focusRequester(form.notesFocus)
          .onFocusChanged { form.onFocus(CardField.NOTES, it.isFocused) }
          .semantics {
            contentDescription = "Notes"
            contentDataType = ContentDataType.None
          },
        textStyle = PRINT.copy(color = INK),
        // It still has the focus while the keyboard leaves.
        cursorBrush = SolidColor(if (isActive) INK else Color.Transparent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = false),
        lineLimits = TextFieldLineLimits.MultiLine(),
        onTextLayout = { textLayout[0] = it() },
      )
    }
  }
}
