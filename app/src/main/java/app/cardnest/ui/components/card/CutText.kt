package app.cardnest.ui.components.card

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.sqrt
import kotlinx.coroutines.delay

/** How strongly what is still to be typed shows. */
internal const val STILL_EMPTY = 0.3f

private const val MEASURED_LARGER = 20f
// How eagerly the caret goes after the end of the text. One key alone is answered quickly. Keys that follow each other are one long pull, or the caret
// would dart and stop with each of them. Less so while typing, where every letter is waited for.
private const val EAGERNESS = 26f
private const val EAGERNESS_TYPING_ON = 20f
private const val EAGERNESS_CLEARING_ON = 13f
private const val PULL_MS = 170f
private const val PULL_ENDS_MS = 200f

// The most dp it passes in a second, so that a long sweep is still seen.
private const val TOP_SPEED = 600f
private val SCROLL_FADE = 22.dp
private const val FRESH_MS = 340f

/**
 * Typing as if the caret cuts it into the card. Nothing that is written ever moves or fades, as an engraving cannot: the caret glides over its place,
 * what is typed lies behind it and what is still empty ahead of it, so the two never meet. A fresh cut is bright for a moment.
 */
@Stable
internal class CutLine(text: String) {
  /** What was typed, and after it what the caret has yet to clear. */
  var shown by mutableStateOf(text)
    private set

  /** Where the caret is, in dp. Followed as a distance and not in characters, or it would jerk from a wide letter to a narrow one. */
  var x by mutableFloatStateOf(0f)
    private set
  var isMoving by mutableStateOf(false)
    private set

  /** Seen even where nothing more is typed, until it is all but there. */
  val isGliding get() = isMoving && abs(x - goal) > 0.5f

  /** How much of a placeholder that is one whole word is there. */
  var wordLeft by mutableFloatStateOf(if (text.isEmpty()) 1f else 0f)
    private set

  private var goal = 0f
  private var now by mutableLongStateOf(0L)
  private var cut = text.length
  private var speed = 0f
  private val cutAt = HashMap<Int, Long>()

  /** [placesOf] gives where each character of a text begins, and last where it ends, in dp. */
  suspend fun moveTo(text: String, placesOf: (String) -> (Int) -> Float) {
    shown = text + shown.drop(text.length)
    val placeOf = placesOf(shown)
    goal = placeOf(text.length)
    val word = if (text.isEmpty()) 1f else 0f
    // Still on its way from the last key, it goes on without losing speed or a frame.
    var isUnderWay = isMoving
    val calm = if (!isMoving) EAGERNESS else if (goal > x) EAGERNESS_TYPING_ON else EAGERNESS_CLEARING_ON
    var sinceKey = 0f
    isMoving = isMoving || x != goal || shown != text
    while (isMoving || cutAt.isNotEmpty() || wordLeft != word) {
      withFrameNanos { time ->
        val passed = if (isUnderWay) ((time - now) / 1_000_000f).coerceIn(0f, 34f) else 0f
        isUnderWay = true
        now = time
        if (isMoving) {
          sinceKey += passed
          glide(passed / 1000f, calm + (EAGERNESS - calm) * ((sinceKey - PULL_MS) / PULL_ENDS_MS).coerceIn(0f, 1f))
          while (cut < shown.length && x >= (placeOf(cut) + placeOf(cut + 1)) / 2f) cutAt[cut++] = time
          while (cut > 0 && x < (placeOf(cut - 1) + placeOf(cut)) / 2f) cutAt.remove(--cut)
          if (abs(x - goal) < 0.05f && abs(speed) < 3f) {
            x = goal
            speed = 0f
            shown = text
            cut = text.length
            isMoving = false
          }
        }
        cutAt.values.removeAll { time - it >= FRESH_MS * 1_000_000f }
        // Comes back only once all is cleared from its place.
        if (word == 0f) wordLeft = (wordLeft - passed / 60f).coerceAtLeast(0f)
        else if (!isMoving) wordLeft = (wordLeft + passed / 120f).coerceAtMost(1f)
      }
    }
  }

  private fun glide(seconds: Float, eagerness: Float) {
    val away = x - goal
    val pull = (speed + eagerness * away) * seconds
    val slowing = exp(-eagerness * seconds)
    // Something very long pasted is not worth waiting for.
    val top = maxOf(TOP_SPEED, abs(away) * 4f)
    speed = ((speed - eagerness * pull) * slowing).coerceIn(-top, top)
    x = (x + ((away + pull) * slowing - away).coerceIn(-top * seconds, top * seconds)).coerceAtLeast(0f)
    // Never past the end and back.
    if (away * (x - goal) < 0f) {
      x = goal
      speed = 0f
    }
  }

  /** How fresh the cut of one character is. Falls to 0. */
  fun freshness(index: Int): Float {
    val since = now - (cutAt[index] ?: return 0f)
    val left = (1f - since / 1_000_000f / FRESH_MS).coerceIn(0f, 1f)
    return left * left
  }
}

// The engraving reads what is missing of green as how fresh the cut is.
private fun inkOf(freshness: Float) = Color(1f, 1f - freshness, 1f)

/** Blinks at rest, and stays while it moves. */
@Composable
private fun rememberBlink(text: String, isActive: Boolean): () -> Boolean {
  var isOn by remember { mutableStateOf(true) }
  LaunchedEffect(text, isActive) {
    isOn = true
    while (isActive) {
      delay(560)
      isOn = false
      delay(440)
      isOn = true
    }
  }
  return { isOn }
}

private fun DrawScope.drawCaret(x: Float, height: Dp) {
  val width = 1.6.dp.toPx()
  drawRoundRect(Color.White, Offset(x - width / 2f, (size.height - height.toPx()) / 2f), Size(width, height.toPx()), CornerRadius(1.dp.toPx()))
}

/** Measured large, or it would come out a little different whenever the card is drawn at another size. */
@Composable
internal fun widthOf(text: String, style: TextStyle): Dp {
  val measurer = rememberTextMeasurer()
  return with(LocalDensity.current) { (measurer.measure(text, style.copy(fontSize = style.fontSize * MEASURED_LARGER)).size.width / MEASURED_LARGER).toDp() }
}

/**
 * Digits typed into places that never move, each [slotWidth] wide and beginning at one of [starts]. An empty place shows its letter of [blanks], or a dot.
 * [slashAt] is where a slash stands between them.
 */
@Composable
internal fun CutDigits(
  text: String,
  starts: List<Dp>,
  slotWidth: Dp,
  style: TextStyle,
  isActive: Boolean,
  caretHeight: Dp,
  modifier: Modifier = Modifier,
  blanks: String? = null,
  blankAlpha: Float = STILL_EMPTY,
  dotShare: Float = 0f,
  slashAt: Dp? = null,
) {
  val line = remember { CutLine(text) }
  LaunchedEffect(line, text) { line.moveTo(text) { { index -> (starts.getOrNull(index) ?: (starts.last() + slotWidth)).value } } }
  val isOn = rememberBlink(text, isActive)
  val measurer = rememberTextMeasurer(cacheSize = 16)
  // An M is wider than a digit. Widening its place would shift everything after it, so all letters are set a little smaller and the M a little narrower.
  val fit = if (blanks == null) 1f else sqrt((slotWidth / blanks.toSet().map { widthOf(it.toString(), style) }.max()).coerceAtMost(1f))
  val blankStyle = if (fit == 1f) style else style.copy(fontSize = style.fontSize * fit)
  val end = starts.last() + slotWidth
  val height = with(LocalDensity.current) { (style.fontSize.toPx() * SECRET_SLOT_HEIGHT).toDp() }

  Spacer(
    modifier.size(end, height).drawBehind {
      val x = line.x.dp.toPx()
      val far = size.width + size.height
      val baseline = (size.height - measurer.measure("8", style).size.height) / 2f + measurer.measure("8", style).firstBaseline

      clipRect(left = if (line.isMoving) x else -far, top = -far, right = far, bottom = far) {
        for (index in (if (line.isMoving) 0 else line.shown.length) until starts.size) {
          val middle = (starts[index] + slotWidth / 2f).toPx()
          if (blanks == null) drawCircle(Color.White.copy(alpha = blankAlpha), style.fontSize.toPx() * dotShare, Offset(middle, size.height / 2f - style.fontSize.toPx() * SECRET_DOT_RISE))
          else drawSet(measurer, blanks[index].toString(), blankStyle, middle, baseline, Color.White.copy(alpha = blankAlpha), most = slotWidth.toPx())
        }
      }
      if (slashAt != null) {
        val slash = measurer.measure("/", style)
        val middle = slashAt.toPx() + slash.size.width / 2f
        clipRect(left = x, top = -far, right = far, bottom = far) { drawSet(measurer, "/", style, middle, baseline, Color.White.copy(alpha = blankAlpha)) }
        clipRect(left = -far, top = -far, right = x, bottom = far) { drawSet(measurer, "/", style, middle, baseline, Color.White) }
      }
      clipRect(left = -far, top = -far, right = if (line.isMoving) x else far, bottom = far) {
        line.shown.take(starts.size).forEachIndexed { index, char -> drawSet(measurer, char.toString(), style, (starts[index] + slotWidth / 2f).toPx(), baseline, inkOf(line.freshness(index))) }
      }
      if (line.isGliding || (isActive && (line.isMoving || isOn()))) drawCaret(x, caretHeight)
    },
  )
}

private fun DrawScope.drawSet(measurer: TextMeasurer, char: String, style: TextStyle, middle: Float, baseline: Float, color: Color, most: Float = Float.MAX_VALUE) {
  val laid = measurer.measure(char, style)
  val at = Offset(middle - laid.size.width / 2f, baseline - laid.firstBaseline)
  val narrower = (most / laid.size.width).coerceAtMost(1f)
  if (narrower < 1f) scale(narrower, 1f, Offset(middle, baseline)) { drawText(laid, color, at) } else drawText(laid, color, at)
}

/**
 * A name typed in place of the word [blank], with the spacing of plain text. As wide as [text] alone. One too long for its room moves along under the
 * caret, and is cut short once it is not typed in anymore.
 */
@Composable
internal fun CutName(text: String, line: CutLine, blank: String, style: TextStyle, isActive: Boolean, caretHeight: Dp, modifier: Modifier = Modifier) {
  val measurer = rememberTextMeasurer()
  val density = LocalDensity.current
  fun layOut(what: String) = measurer.measure(what, style, softWrap = false, maxLines = 1)
  LaunchedEffect(line, text) {
    line.moveTo(text) { shown ->
      val laid = layOut(shown);
      { index -> laid.startOf(index) / density.density }
    }
  }
  val isOn = rememberBlink(text, isActive)
  // Not its own width, which is already that of a shorter name while the caret still clears the end of a longer one.
  var room by remember { mutableIntStateOf(Int.MAX_VALUE) }
  val held = animateFloatAsState(if (isActive) 1f else 0f, tween(260), label = "nameHeld")

  Spacer(
    modifier
      .layout { measurable, constraints ->
        room = constraints.maxWidth
        val laid = layOut(text)
        val placeable = measurable.measure(Constraints.fixed(ceil(laid.startOf(text.length)).toInt().coerceIn(constraints.minWidth, constraints.maxWidth), laid.size.height))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
      }
      .drawBehind {
        val x = line.x.dp.toPx()
        val name = layOut(line.shown)
        val word = layOut(blank)
        val isLong = name.size.width > room
        val scroll = (x - room).coerceAtLeast(0f) * held.value
        val far = word.size.width + name.size.width + size.height
        if (line.wordLeft > 0f) clipRect(left = if (line.isMoving) x else -far, top = -far, right = far, bottom = far) { drawText(word, Color.White.copy(alpha = STILL_EMPTY * line.wordLeft)) }

        if (isLong && held.value == 0f && !line.isMoving) {
          drawText(measurer.measure(text, style, TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = room)), Color.White)
          return@drawBehind
        }

        clipRect(left = if (scroll > 0f) 0f else -far, top = -far, right = if (isLong) room + 1.dp.toPx() else far, bottom = far) {
          translate(left = -scroll) {
            val behind = if (line.isMoving) x else far
            val fresh = line.shown.indices.firstOrNull { line.freshness(it) > 0f } ?: line.shown.length
            clipRect(left = -far, top = -far, right = if (fresh < line.shown.length) minOf(behind, name.startOf(fresh)) else behind, bottom = far) {
              if (scroll > 0f) {
                // Fades in with the first letters that leave, not all at once.
                val gone = 1f - (scroll / SCROLL_FADE.toPx()).coerceAtMost(1f)
                drawText(name, Brush.horizontalGradient(listOf(Color.White.copy(alpha = gone), Color.White), startX = scroll, endX = scroll + SCROLL_FADE.toPx()))
              } else {
                drawText(name, Color.White)
              }
            }
            for (index in fresh until line.shown.length) {
              val left = name.startOf(index)
              val right = minOf(behind, name.startOf(index + 1))
              if (right > left && right > scroll) clipRect(left, -far, right, far) { drawText(name, inkOf(line.freshness(index))) }
            }
          }
        }
        if (line.isGliding || (isActive && (line.isMoving || isOn()))) drawCaret(x - scroll, caretHeight)
      },
  )
}

private fun TextLayoutResult.startOf(index: Int) = getHorizontalPosition(index.coerceAtMost(layoutInput.text.length), usePrimaryDirection = true)
