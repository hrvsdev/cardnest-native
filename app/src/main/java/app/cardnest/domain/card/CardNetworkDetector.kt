package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork

object CardNetworkDetector {
  fun detect(rawNumber: String): CardNetwork {
    val digits = rawNumber.filter(Char::isDigit)

    return when {
      digits.isEmpty() -> CardNetwork.OTHER
      digits.startsWith("4") -> CardNetwork.VISA
      digits.startsWith("34") || digits.startsWith("37") -> CardNetwork.AMEX
      isJcb(digits) -> CardNetwork.JCB
      isDiners(digits) -> CardNetwork.DINERS
      isMastercard(digits) -> CardNetwork.MASTERCARD
      isSpecificRuPay(digits) -> CardNetwork.RUPAY
      digits.startsWith("62") -> CardNetwork.UNIONPAY
      isDiscover(digits) -> CardNetwork.DISCOVER
      digits.startsWith("60") -> CardNetwork.RUPAY
      else -> CardNetwork.OTHER
    }
  }

  private fun isJcb(digits: String): Boolean {
    val prefix4 = if (digits.length >= 4) digits.take(4).toIntOrNull() else null
    return prefix4 != null && prefix4 in 3528..3589
  }

  private fun isMastercard(digits: String): Boolean {
    val prefix2 = digits.take(2).toIntOrNull()
    val prefix4 = if (digits.length >= 4) digits.take(4).toIntOrNull() else null

    return when {
      prefix2 != null && prefix2 in 51..55 -> true
      prefix4 != null && prefix4 in 2221..2720 -> true
      else -> false
    }
  }

  private fun isDiners(digits: String): Boolean {
    val prefix3 = if (digits.length >= 3) digits.take(3).toIntOrNull() else null

    return when {
      digits.startsWith("36") || digits.startsWith("38") || digits.startsWith("39") -> true
      prefix3 != null && prefix3 in 300..305 -> true
      else -> false
    }
  }

  private fun isSpecificRuPay(digits: String): Boolean {
    val prefix4 = if (digits.length >= 4) digits.take(4).toIntOrNull() else null

    return when {
      digits.startsWith("81") || digits.startsWith("82") || digits.startsWith("508") -> true
      digits.startsWith("6521") || digits.startsWith("6522") -> true
      prefix4 != null && prefix4 in 6528..6530 -> true
      digits.startsWith("607") || digits.startsWith("608") -> true
      prefix4 != null && prefix4 in 6061..6069 -> true
      else -> false
    }
  }

  private fun isDiscover(digits: String): Boolean {
    val prefix3 = if (digits.length >= 3) digits.take(3).toIntOrNull() else null

    return when {
      digits.startsWith("6011") || digits.startsWith("65") -> true
      prefix3 != null && prefix3 in 644..649 -> true
      else -> false
    }
  }
}
