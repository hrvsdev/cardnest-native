package app.cardnest.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.cardnest.R

@OptIn(ExperimentalTextApi::class)
object CardFonts {
  val UI_ACTIVE_WEIGHT = FontWeight(550)
  val CARD_NUMERAL_WEIGHT = FontWeight(420)
  val CARD_ISSUER_WEIGHT = FontWeight(550)
  val CARD_TYPE_WEIGHT = FontWeight.Normal
  val CARD_LABEL_WEIGHT = FontWeight.Medium

  val appUi: FontFamily = FontFamily(
    Font(
      resId = R.font.host_grotesk,
      weight = FontWeight.Normal,
      variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
      resId = R.font.host_grotesk,
      weight = FontWeight.Medium,
      variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
      resId = R.font.host_grotesk,
      weight = UI_ACTIVE_WEIGHT,
      variationSettings = FontVariation.Settings(FontVariation.weight(550)),
    ),
    Font(
      resId = R.font.host_grotesk,
      weight = FontWeight.SemiBold,
      variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
      resId = R.font.host_grotesk,
      weight = FontWeight.Bold,
      variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
  )

  val cardFace: FontFamily = FontFamily(
    Font(
      resId = R.font.sora,
      weight = FontWeight.Normal,
      variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
      resId = R.font.sora,
      weight = CARD_NUMERAL_WEIGHT,
      variationSettings = FontVariation.Settings(FontVariation.weight(420)),
    ),
    Font(
      resId = R.font.sora,
      weight = FontWeight.Medium,
      variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
      resId = R.font.sora,
      weight = CARD_ISSUER_WEIGHT,
      variationSettings = FontVariation.Settings(FontVariation.weight(550)),
    ),
    Font(
      resId = R.font.sora,
      weight = FontWeight.SemiBold,
      variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
      resId = R.font.sora,
      weight = FontWeight.Bold,
      variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
  )

  const val TABULAR_FEATURES = "tnum"
}
