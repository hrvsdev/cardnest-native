package app.cardnest.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CardNetwork(val displayName: String, val validLengths: IntRange, val maxLength: Int, val grouping: List<Int>, val cvvLength: IntRange, val cvvLabel: String) {
  VISA(
    displayName = "Visa",
    validLengths = 16..16,
    maxLength = 16,
    grouping = listOf(4, 4, 4, 4),
    cvvLength = 3..3,
    cvvLabel = "CVV",
  ),
  MASTERCARD(
    displayName = "Mastercard",
    validLengths = 16..16,
    maxLength = 16,
    grouping = listOf(4, 4, 4, 4),
    cvvLength = 3..3,
    cvvLabel = "CVV",
  ),
  RUPAY(
    displayName = "RuPay",
    validLengths = 16..16,
    maxLength = 16,
    grouping = listOf(4, 4, 4, 4),
    cvvLength = 3..3,
    cvvLabel = "CVV",
  ),
  AMEX(
    displayName = "Amex",
    validLengths = 15..15,
    maxLength = 15,
    grouping = listOf(4, 6, 5),
    cvvLength = 4..4,
    cvvLabel = "CID",
  ),
  DINERS(
    displayName = "Diners Club",
    validLengths = 14..14,
    maxLength = 14,
    grouping = listOf(4, 6, 4),
    cvvLength = 3..3,
    cvvLabel = "CVV",
  ),
  DISCOVER(
    displayName = "Discover",
    validLengths = 16..16,
    maxLength = 16,
    grouping = listOf(4, 4, 4, 4),
    cvvLength = 3..3,
    cvvLabel = "CVV",
  ),
  JCB(
    displayName = "JCB",
    validLengths = 16..19,
    maxLength = 19,
    grouping = listOf(4, 4, 4, 4, 3),
    cvvLength = 3..3,
    cvvLabel = "CVV",
  ),
  UNIONPAY(
    displayName = "UnionPay",
    validLengths = 16..19,
    maxLength = 19,
    grouping = listOf(4, 4, 4, 4, 3),
    cvvLength = 3..3,
    cvvLabel = "CVV",
  ),
  OTHER(
    displayName = "Other",
    validLengths = 12..19,
    maxLength = 19,
    grouping = listOf(4, 4, 4, 4, 3),
    cvvLength = 3..4,
    cvvLabel = "CVV",
  ),
}
