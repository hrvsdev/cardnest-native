package app.cardnest.ui.screens.wallet

import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.cardnest.R
import app.cardnest.domain.card.CardDraft
import app.cardnest.domain.model.CardNetwork
import app.cardnest.ui.components.card.CardBrandLockup
import app.cardnest.ui.components.card.CutDigits
import app.cardnest.ui.components.card.CutLine
import app.cardnest.ui.components.card.CutName
import app.cardnest.ui.components.card.NetworkMark
import app.cardnest.ui.components.card.widthOf
import app.cardnest.ui.components.rememberIcon
import app.cardnest.ui.theme.CardFonts

internal val FACE_INSET = 24.dp

/** The front of a card while it is typed in, set like [app.cardnest.ui.components.card.CardFrontFace]. What is still missing shows faintly, and a caret stands where the next letter goes. */
@Composable
internal fun CardDraftFace(draft: CardDraft, active: CardField?, bankLine: CutLine) {
  val dot = Color.White.copy(alpha = 0.58f)
  Column(Modifier.fillMaxSize().padding(horizontal = FACE_INSET, vertical = 22.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        val style = TextStyle(fontFamily = CardFonts.cardFace, fontWeight = CardFonts.CARD_ISSUER_WEIGHT, fontSize = 15.sp, letterSpacing = 0.sp)
        CutName(draft.issuer, bankLine, blank = if (draft.nickname.isBlank()) "Bank" else "", style, isActive = active == CardField.BANK, caretHeight = 17.dp, modifier = Modifier.weight(1f, fill = false))
        if (draft.nickname.isNotBlank()) {
          if (draft.issuer.isNotBlank()) Box(Modifier.padding(horizontal = 7.5.dp).size(2.6.dp).drawBehind { drawCircle(dot) })
          CardBrandLockup(null, draft.nickname, Color.White.copy(alpha = if (draft.issuer.isBlank()) 1f else 0.80f), Color.White, dot, Modifier.weight(1f, fill = false))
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
  val style = numeralStyle(if (length > 16) 18.sp else 21.sp)
  val slot = widthOf("8", style) + 0.4.dp
  val ends = draft.network.grouping.runningReduce(Int::plus).dropLast(1)
  CutDigits(draft.number, List(length) { at -> slot * at + 11.dp * ends.count { at >= it } }, slot, style, isActive, caretHeight = 22.dp, dotShare = 0.118f)
}
