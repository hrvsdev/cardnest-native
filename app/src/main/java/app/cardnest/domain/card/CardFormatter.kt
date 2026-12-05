package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork

object CardFormatter {
  private const val MASK_CHAR = '•'

  fun stripDigits(input: String): String = input.filter(Char::isDigit)

  fun formatNumber(rawNumber: String, network: CardNetwork): String {
    val digits = stripDigits(rawNumber).take(network.maxLength)

    if (digits.isEmpty()) {
      return ""
    }

    return groupChars(digits, resolveGrouping(digits.length, network))
  }

  fun formatMaskedNumber(rawNumber: String, network: CardNetwork): String {
    val digits = stripDigits(rawNumber).take(network.maxLength)

    if (digits.isEmpty()) {
      return ""
    }

    val visibleCount = visibleTailCount(digits.length, network)
    val maskedCount = (digits.length - visibleCount).coerceAtLeast(0)
    val maskedString = buildString(digits.length) {
      repeat(maskedCount) { append(MASK_CHAR) }
      append(digits.takeLast(visibleCount))
    }

    return groupChars(maskedString, resolveGrouping(digits.length, network))
  }

  private fun visibleTailCount(length: Int, network: CardNetwork): Int = when {
    network == CardNetwork.AMEX && length >= 5 -> 5
    length >= 4 -> 4
    else -> length
  }

  private fun resolveGrouping(length: Int, network: CardNetwork): List<Int> {
    val isVariableLength = network.validLengths.first != network.validLengths.last
    return if (isVariableLength && length >= network.validLengths.first) {
      dynamicOtherGrouping(length, visibleTailCount(length, network))
    } else {
      network.grouping
    }
  }

  fun formatExpiry(month: Int, year: Int): String {
    val twoDigitYear = year % 100
    return "%02d/%02d".format(month, twoDigitYear)
  }

  fun sanitizeExpiryInput(rawInput: String): String {
    val digits = stripDigits(rawInput)

    if (digits.isEmpty()) {
      return ""
    }

    val normalized = if (digits.first() in '2'..'9') {
      "0$digits"
    } else {
      digits
    }

    val validDigits = buildString {
      for (ch in normalized) {
        if (length >= 4) break

        when (length) {
          0 -> if (ch == '0' || ch == '1') append(ch)
          1 -> {
            val first = this[0]
            val validSecond = if (first == '0') ch in '1'..'9' else ch in '0'..'2'
            if (validSecond) append(ch)
          }
          else -> append(ch)
        }
      }
    }

    return when {
      validDigits.length <= 2 -> validDigits
      else -> "${validDigits.substring(0, 2)}/${validDigits.substring(2)}"
    }
  }

  fun parseExpiry(input: String): Pair<Int, Int>? {
    val digits = stripDigits(input)

    if (digits.length != 4) {
      return null
    }

    val month = digits.substring(0, 2).toIntOrNull() ?: return null
    val twoDigitYear = digits.substring(2, 4).toIntOrNull() ?: return null

    if (month !in 1..12) {
      return null
    }

    return month to (2000 + twoDigitYear)
  }

  private fun groupChars(value: String, grouping: List<Int>): String {
    val parts = mutableListOf<String>()
    var cursor = 0

    for (size in grouping) {
      if (cursor >= value.length) break
      val end = (cursor + size).coerceAtMost(value.length)
      parts += value.substring(cursor, end)
      cursor = end
    }

    while (cursor < value.length) {
      val end = (cursor + 4).coerceAtMost(value.length)
      parts += value.substring(cursor, end)
      cursor = end
    }

    return parts.joinToString(" ")
  }

  private fun dynamicOtherGrouping(totalLength: Int, visibleCount: Int): List<Int> {
    if (totalLength <= visibleCount) {
      return listOf(totalLength)
    }

    val maskedLength = totalLength - visibleCount
    val groups = mutableListOf<Int>()
    var remaining = maskedLength

    while (remaining > 0) {
      val chunk = minOf(4, remaining)
      groups += chunk
      remaining -= chunk
    }

    groups += visibleCount
    return groups
  }
}
