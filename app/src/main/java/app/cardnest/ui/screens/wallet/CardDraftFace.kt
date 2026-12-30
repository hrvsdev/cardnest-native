package app.cardnest.ui.screens.wallet

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.cardnest.R
import app.cardnest.domain.card.CardDraft
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardType
import app.cardnest.ui.components.card.CutDigits
import app.cardnest.ui.components.card.CutLine
import app.cardnest.ui.components.card.CutName
import app.cardnest.ui.components.card.NetworkMark
import app.cardnest.ui.components.card.widthOf
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.theme.CardFonts
import kotlinx.coroutines.flow.first

internal val FACE_INSET = 24.dp

/** The lines that names are written along, kept outside the card so that it can move along under the caret. */
@Stable
internal class FaceLines(written: CardDraft = CardDraft()) {
  val bank = CutLine(written.issuer)
  val nickname = CutLine(written.nickname)
  val holder = CutLine(written.name)

  /** Where the card's name begins, in dp from [FACE_INSET]. */
  var nicknameStart by mutableFloatStateOf(0f)

  /** The caret in [field], in dp from [FACE_INSET]. */
  fun caretIn(field: CardField) = when (field) {
    CardField.BANK -> bank.x
    CardField.CARD_NAME -> nicknameStart + nickname.x
    CardField.HOLDER -> holder.x
    else -> 0f
  }
}

/** The front of a card while it is typed in, set like [app.cardnest.ui.components.card.CardFrontFace]. What is still missing shows faintly, and a caret stands where the next letter goes. */
@Composable
internal fun CardDraftFace(draft: CardDraft, active: CardField?, lines: FaceLines) {
  val dot = Color.White.copy(alpha = 0.58f)
  Column(Modifier.fillMaxSize().padding(horizontal = FACE_INSET, vertical = 22.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        val style = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_ISSUER_WEIGHT, fontSize = 15.sp, letterSpacing = 0.sp)
        val isNaming = active == CardField.CARD_NAME
        CutName(draft.issuer, lines.bank, blank = if (draft.nickname.isEmpty() && !isNaming) "Bank" else "", style, isActive = active == CardField.BANK, caretHeight = 17.dp, modifier = Modifier.weight(1f, fill = false))
        val dotIn by animateFloatAsState(if (draft.issuer.isNotBlank() && (draft.nickname.isNotEmpty() || isNaming)) 1f else 0f, tween(180), label = "nameDot")
        // Without one, the bank has all the room.
        if (isNaming || draft.nickname.isNotEmpty() || lines.nickname.shown.isNotEmpty()) {
          if (draft.issuer.isNotBlank()) Box(Modifier.padding(horizontal = 7.5.dp).size(2.6.dp).drawBehind { drawCircle(dot, alpha = dotIn) })
          val density = LocalDensity.current.density
          CutName(
            text = draft.nickname,
            line = lines.nickname,
            blank = if (isNaming) "Card name" else "",
            style = style.copy(fontWeight = FontWeight.Normal, fontSize = 14.sp),
            isActive = isNaming,
            caretHeight = 16.dp,
            modifier = Modifier.weight(1f, fill = false).onPlaced { lines.nicknameStart = it.positionInParent().x / density }.inkStrength { if (draft.issuer.isBlank()) 1f else 0.86f },
          )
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
        DraftExpiry(draft, isActive = active == CardField.EXPIRY)
        DraftType(draft.type, dot)
      }
      Crossfade(draft.network, label = "draftNetwork") { network ->
        if (network != CardNetwork.OTHER) NetworkMark(network, Color.Black, 23.5.dp)
      }
    }
  }
}

/** In a layer of its own a name would be cut off where the shorter one ends, before the caret has cleared the longer one. */
private fun Modifier.inkStrength(strength: () -> Float) = graphicsLayer {
  compositingStrategy = CompositingStrategy.ModulateAlpha
  alpha = strength()
}

/** Not typed but chosen, and still cut by the caret: the old word is cleared first, then the new one written. */
@Composable
private fun DraftType(type: CardType?, dot: Color) {
  val line = remember { CutLine(type?.displayName.orEmpty()) }
  var written by remember { mutableStateOf(type?.displayName.orEmpty()) }
  LaunchedEffect(type) {
    val next = type?.displayName.orEmpty()
    if (next == written) return@LaunchedEffect
    if (written.isNotEmpty()) {
      written = ""
      // The line only learns of it with the next frame.
      snapshotFlow { line.shown.isEmpty() && !line.isMoving }.first { it }
    }
    written = next
  }
  val dotIn by animateFloatAsState(if (type != null) 1f else 0f, tween(180), label = "typeDot")
  Box(Modifier.padding(horizontal = 7.5.dp).size(2.6.dp).drawBehind { drawCircle(dot, alpha = dotIn) })
  val style = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_TYPE_WEIGHT, fontSize = 12.sp, letterSpacing = 0.015.em)
  CutName(written, line, blank = "", style, isActive = false, caretHeight = 14.dp, modifier = Modifier.inkStrength { 0.86f })
}

private fun numeralStyle(size: TextUnit) = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_NUMERAL_WEIGHT, fontSize = size, fontFeatureSettings = CardFonts.TABULAR_FEATURES)

/** One place for every letter, so nothing moves as they are typed. */
@Composable
private fun DraftExpiry(draft: CardDraft, isActive: Boolean) {
  val style = numeralStyle(13.5.sp).copy(letterSpacing = 0.01.em)
  val digit = widthOf("8", style)
  val year = digit * 2 + widthOf("/", style)
  CutDigits(draft.expiry, listOf(0.dp, digit, year, year + digit), digit, style, isActive, caretHeight = 15.dp, blanks = "MMYY", slashAt = digit * 2)
}

/** One place for every digit to come. Each is a faint dot until its digit is there. */
@Composable
private fun DraftNumber(draft: CardDraft, isActive: Boolean) {
  val length = maxOf(draft.number.length, draft.network.validLengths.first.coerceAtLeast(if (draft.network == CardNetwork.OTHER) 16 else 0))
  val style = numeralStyle(21.sp)
  val slot = widthOf("8", style) + 0.4.dp
  val ends = draft.network.grouping.runningReduce(Int::plus).dropLast(1)
  CutDigits(draft.number, List(length) { at -> slot * at + 11.dp * ends.count { at >= it } }, slot, style, isActive, caretHeight = 22.dp, dotShare = 0.118f)
}
