package app.cardnest.ui.screens.wallet

import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardType
import app.cardnest.ui.components.card.CardPresets

// Made-up cards and numbers, newest first.
private val WALLET_SAMPLE_CARDS: List<CardRecord> = listOf(
  sample("HDFC", "Millennia", CardNetwork.MASTERCARD, "5555555555554444", CardType.CREDIT, "carbon_noir"),
  sample("ICICI", "Amazon Pay", CardNetwork.VISA, "4111111111111111", CardType.CREDIT, "ember_mesh"),
  sample("SBI", "Cashback", CardNetwork.VISA, "4012888888881881", CardType.CREDIT, "glacier_frost"),
  sample("Axis", "Ace", CardNetwork.VISA, "4222222222222220", CardType.CREDIT, "mulberry_sunburst"),
  sample("Amex", "Platinum", CardNetwork.AMEX, "378282246310005", CardType.CREDIT, "silver_slate"),
  sample("Kotak", "Salary", CardNetwork.RUPAY, "6521111111111117", CardType.DEBIT, "scarlet_satin"),
  sample("IDFC First", "Wealth", CardNetwork.VISA, "4000056655665556", CardType.CREDIT, "champagne"),
  sample("Federal", "Travel", CardNetwork.MASTERCARD, "5105105105105100", CardType.PREPAID, "sapphire_wave"),
  sample("Canara", null, CardNetwork.RUPAY, "6521111111111125", CardType.DEBIT, "jade_sunburst"),
  sample("HSBC", "Live+", CardNetwork.VISA, "4000000000000077", CardType.CREDIT, "sakura_frost"),
)

// Enough to see how a long list ends. The extra cards repeat the names in other looks.
internal fun walletSampleCards(count: Int, firstLook: String): List<CardRecord> {
  // The one just added still has the look of the blank card it was.
  if (count == 1) return listOf(WALLET_SAMPLE_CARDS.first().copy(appearance = CardAppearance.Preset(firstLook)))
  val others = CardPresets.deckOrder.map { it.id } - WALLET_SAMPLE_CARDS.map { it.id }.toSet()
  return List(count) { index ->
    val card = WALLET_SAMPLE_CARDS[index % WALLET_SAMPLE_CARDS.size]
    if (index < WALLET_SAMPLE_CARDS.size) card else others[index * 17 % others.size].let { card.copy(id = "$index-$it", appearance = CardAppearance.Preset(it)) }
  }
}

private fun sample(issuer: String, nickname: String?, network: CardNetwork, number: String, type: CardType, presetId: String) = CardRecord(
  id = presetId,
  number = number,
  expiryMonth = 9,
  expiryYear = 2029,
  cardholderName = "Sample Name",
  network = network,
  issuer = issuer,
  nickname = nickname,
  type = type,
  appearance = CardAppearance.Preset(presetId),
  createdAt = 0L,
  modifiedAt = 0L,
)
