package app.cardnest.domain.card

import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardType

/** A card as far as it has been typed in. [number], [expiry], [cvv] and [pin] are bare digits. */
data class CardDraft(
  val number: String = "",
  val expiry: String = "",
  val cvv: String = "",
  val name: String = "",
  val issuer: String = "",
  val nickname: String = "",
  val type: CardType? = null,
  val pin: String = "",
  val notes: String = "",
) {
  val network: CardNetwork = CardNetworkDetector.detect(number)

  /** Not all of it, or none. */
  val isNumberMissing get() = number.length < network.validLengths.first

  /** No more can follow, but it cannot be right. Cards exist that break the rule, so this is only worth a hint. */
  val isNumberDoubtful get() = number.length == network.maxLength && !CardValidator.isLuhnValid(number)

  /** Nothing more can follow, so typing may go on elsewhere. */
  val isNumberDone get() = number.length == network.maxLength && !isNumberDoubtful

  val isExpiryMissing get() = expiryDate == null
  val isExpired get() = expiryDate?.let { (month, year) -> CardValidator.expiryStatus(month, year) == ExpiryStatus.EXPIRED } == true
  val isCvvWrong get() = !CardValidator.isCvvValid(cvv, network)
  val isCvvDone get() = cvv.length == network.cvvLength.last

  private val expiryDate get() = CardFormatter.parseExpiry(expiry)

  /** The card itself, or null while something it cannot do without is missing or the CVV cannot be one. */
  fun toCard(id: String, appearance: CardAppearance, now: Long): CardRecord? {
    val (month, year) = expiryDate ?: return null
    if (isNumberMissing || isCvvWrong) return null
    return CardRecord(
      id = id,
      number = number,
      expiryMonth = month,
      expiryYear = year,
      cardholderName = name.trim(),
      network = network,
      cvv = cvv.ifEmpty { null },
      pin = pin.ifEmpty { null },
      issuer = issuer.trim().ifEmpty { null },
      nickname = nickname.trim().ifEmpty { null },
      type = type,
      notes = notes.trim().ifEmpty { null },
      appearance = appearance,
      createdAt = now,
      modifiedAt = now,
    )
  }

  companion object {
    /** What is kept of a number as typed or pasted. */
    fun cleanNumber(typed: String): String = CardFormatter.stripDigits(typed).let { it.take(CardNetworkDetector.detect(it).maxLength) }

    /** What is kept of an expiry as typed or pasted: MMYY, also from a year written out. */
    fun cleanExpiry(typed: String): String {
      // A month of one digit, as in 5/2031.
      val digits = CardFormatter.stripDigits(typed).let { if (it.length == 5 && it[0] in '2'..'9' && it.startsWith("20", startIndex = 1)) "0$it" else it }
      val isYearWrittenOut = digits.length == 6 && digits.startsWith("20", startIndex = 2)
      return CardFormatter.stripDigits(CardFormatter.sanitizeExpiryInput(if (isYearWrittenOut) digits.removeRange(2, 4) else digits))
    }
  }
}
