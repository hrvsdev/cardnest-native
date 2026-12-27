package app.cardnest.ui.screens.wallet

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.cardnest.R
import app.cardnest.domain.card.CardDraft
import app.cardnest.domain.model.CardNetwork
import app.cardnest.ui.components.card.CardBrandLockup
import app.cardnest.ui.components.card.NetworkMark
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.theme.CardFonts
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.delay

private const val EMPTY = 0.3f
private const val MEASURED_LARGER = 20f

/** The front of a card while it is typed in, set like [app.cardnest.ui.components.card.CardFrontFace]. What is still missing shows faintly, and a caret stands where the next letter goes. */
@Composable
internal fun CardDraftFace(draft: CardDraft, active: CardField?) {
  val dot = Color.White.copy(alpha = 0.58f)
  Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        val isEmpty = draft.issuer.isBlank() && draft.nickname.isBlank()
        if (isEmpty && active == CardField.BANK) Caret(draft, 17.dp)
        if (isEmpty) {
          Text("Bank", style = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_ISSUER_WEIGHT, fontSize = 15.sp, letterSpacing = 0.sp), color = Color.White.copy(alpha = EMPTY))
        } else {
          CardBrandLockup(draft.issuer, draft.nickname, Color.White, Color.White.copy(alpha = 0.80f), dot, Modifier.weight(1f, fill = false))
        }
        if (!isEmpty && active == CardField.BANK) {
          // Not part of the name yet, but the caret has to follow.
          if (draft.issuer.endsWith(' ')) Spacer(Modifier.width(4.dp))
          Caret(draft, 17.dp)
        }
      }
      Spacer(Modifier.width(12.dp))
      Icon(rememberIcon(R.drawable.ic_contactless), null, Modifier.size(19.dp), tint = Color.White.copy(alpha = 0.86f))
    }
    Spacer(Modifier.weight(1.42f))
    DraftNumber(draft, isActive = active == CardField.NUMBER)
    Spacer(Modifier.weight(0.78f))
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
      Row(Modifier.height(23.5.dp), verticalAlignment = Alignment.CenterVertically) {
        val style = numeralStyle(13.5.sp).copy(letterSpacing = 0.01.em)
        val month = draft.expiry.take(2)
        val year = draft.expiry.drop(2)
        val caretAfter = if (active != CardField.EXPIRY) -1 else if (month.length < 2) 0 else if (year.isEmpty()) 1 else 2
        for ((index, part) in listOf(month to "MM", "/" to "", year to "YY").withIndex()) {
          val (typed, blank) = part
          if (caretAfter == index && typed.isEmpty()) Caret(draft, 15.dp)
          Text(typed.ifEmpty { blank }, style = style, color = Color.White.copy(alpha = if (typed.isEmpty() || (blank.isEmpty() && month.length < 2)) EMPTY else 1f))
          if (caretAfter == index && typed.isNotEmpty()) Caret(draft, 15.dp)
        }
        draft.type?.let { type ->
          Box(Modifier.padding(horizontal = 7.5.dp).size(2.6.dp).drawBehind { drawCircle(dot) })
          Text(type.displayName, style = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_TYPE_WEIGHT, fontSize = 12.sp, letterSpacing = 0.015.em), color = Color.White.copy(alpha = 0.80f))
        }
      }
      Crossfade(draft.network, label = "draftNetwork") { network ->
        if (network != CardNetwork.OTHER) NetworkMark(network, Color.Black, 23.5.dp)
      }
    }
  }
}

private fun numeralStyle(size: TextUnit) = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_NUMERAL_WEIGHT, fontSize = size, fontFeatureSettings = CardFonts.TABULAR_FEATURES)

/** One place for every digit to come. Each is a faint dot until its digit is there. */
@Composable
private fun DraftNumber(draft: CardDraft, isActive: Boolean) {
  val length = maxOf(draft.number.length, draft.network.validLengths.first.coerceAtLeast(if (draft.network == CardNetwork.OTHER) 16 else 0))
  val style = numeralStyle(if (length > 16) 18.sp else 21.sp)
  val measurer = rememberTextMeasurer()
  // Measured large and placed between pixels, or the digits would move a little whenever the card is drawn at another size.
  val slot = with(LocalDensity.current) { (measurer.measure("8", style.copy(fontSize = style.fontSize * MEASURED_LARGER)).size.width / MEASURED_LARGER).toDp() } + 0.4.dp
  val end = draft.number.length
  val grouping = draft.network.grouping
  Layout(
    content = {
      repeat(length) { at ->
        Box {
          DraftDigit(draft.number.getOrNull(at), style, Modifier.width(slot))
          if (isActive && (at == end || (at == length - 1 && end == length))) Caret(draft, 22.dp, Modifier.align(if (at == end) Alignment.CenterStart else Alignment.CenterEnd))
        }
      }
    },
  ) { measurables, _ ->
    val digits = measurables.map { it.measure(Constraints()) }
    val step = slot.toPx()
    val gap = 11.dp.toPx()
    val ends = grouping.runningReduce(Int::plus).dropLast(1)
    val middleOf = { at: Int -> (at + 0.5f) * step + ends.count { at >= it } * gap }
    layout(ceil(middleOf(digits.lastIndex) + step / 2f).toInt(), digits.maxOf { it.height }) {
      digits.forEachIndexed { at, digit ->
        val left = middleOf(at) - digit.width / 2f
        digit.placeWithLayer(floor(left).toInt(), 0) { translationX = left - floor(left) }
      }
    }
  }
}

@Composable
private fun DraftDigit(digit: Char?, style: TextStyle, modifier: Modifier) {
  // Kept while it fades after being deleted.
  var last by remember { mutableStateOf(digit) }
  if (digit != null) last = digit
  val shown = animateFloatAsState(if (digit != null) 1f else 0f, spring(stiffness = 900f), label = "draftDigit")
  Box(modifier.drawBehind { drawCircle(Color.White.copy(alpha = EMPTY * (1f - shown.value)), radius = style.fontSize.toPx() * 0.118f) }, Alignment.Center) {
    Text(
      text = (last ?: '8').toString(),
      modifier = Modifier.graphicsLayer {
        alpha = if (last == null) 0f else shown.value
        scaleX = 0.7f + 0.3f * shown.value
        scaleY = scaleX
      },
      style = style,
      color = Color.White,
      maxLines = 1,
      softWrap = false,
    )
  }
}

/** Blinks where the next letter goes. Takes no room, so nothing moves as it comes and goes. */
@Composable
internal fun Caret(draft: CardDraft, height: Dp, modifier: Modifier = Modifier) {
  var isOn by remember { mutableStateOf(true) }
  LaunchedEffect(draft) {
    while (true) {
      isOn = true
      delay(560)
      isOn = false
      delay(440)
    }
  }
  Box(modifier.size(0.dp, height).drawBehind { if (isOn) drawRoundRect(Color.White, Offset(-0.8.dp.toPx(), 0f), Size(1.6.dp.toPx(), size.height), CornerRadius(1.dp.toPx())) })
}
