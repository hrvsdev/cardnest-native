package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork
import java.time.LocalDate
import java.time.YearMonth

enum class ExpiryStatus {
  VALID,
  EXPIRING_SOON,
  EXPIRED,
}

object CardValidator {
  const val EXPIRING_SOON_DAYS = 60L

  fun isLuhnValid(rawNumber: String): Boolean {
    val digits = rawNumber.filter(Char::isDigit)

    if (digits.length < 12) {
      return false
    }

    var sum = 0
    var doubleDigit = false

    for (i in digits.lastIndex downTo 0) {
      var digit = digits[i] - '0'

      if (doubleDigit) {
        digit *= 2
        if (digit > 9) {
          digit -= 9
        }
      }

      sum += digit
      doubleDigit = !doubleDigit
    }

    return sum % 10 == 0
  }

  fun isNumberLengthValid(rawNumber: String, network: CardNetwork): Boolean {
    val digits = rawNumber.filter(Char::isDigit)
    return digits.length in network.validLengths
  }

  fun isCvvValid(cvv: String?, network: CardNetwork): Boolean {
    if (cvv.isNullOrEmpty()) {
      return true
    }

    return cvv.all(Char::isDigit) && cvv.length in network.cvvLength
  }

  fun isPinValid(pin: String?): Boolean {
    if (pin.isNullOrEmpty()) {
      return true
    }

    return pin.all(Char::isDigit) && pin.length in 4..6
  }

  fun isExpiryValid(month: Int, year: Int): Boolean = month in 1..12 && year in 2000..2099

  fun expiryStatus(month: Int, year: Int, today: LocalDate = LocalDate.now()): ExpiryStatus {
    if (!isExpiryValid(month, year)) {
      return ExpiryStatus.EXPIRED
    }

    val expiryDate = YearMonth.of(year, month).atEndOfMonth()

    return when {
      expiryDate.isBefore(today) -> ExpiryStatus.EXPIRED
      !expiryDate.isAfter(today.plusDays(EXPIRING_SOON_DAYS)) -> ExpiryStatus.EXPIRING_SOON
      else -> ExpiryStatus.VALID
    }
  }
}
