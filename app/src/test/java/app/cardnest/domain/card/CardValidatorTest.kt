package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardValidatorTest {
  @Test
  fun validatesLuhnChecksum() {
    assertTrue(CardValidator.isLuhnValid("4111 1111 1111 1111"))
    assertTrue(CardValidator.isLuhnValid("3782 822463 10005"))
    assertFalse(CardValidator.isLuhnValid("4111 1111 1111 1112"))
    assertFalse(CardValidator.isLuhnValid("1234"))
  }

  @Test
  fun validatesNetworkLengthsCvvAndPin() {
    assertTrue(CardValidator.isNumberLengthValid("4111111111111111", CardNetwork.VISA))
    assertFalse(CardValidator.isNumberLengthValid("411111111111111", CardNetwork.VISA))
    assertTrue(CardValidator.isNumberLengthValid("378282246310005", CardNetwork.AMEX))
    assertTrue(CardValidator.isNumberLengthValid("36000000000000", CardNetwork.DINERS))

    assertTrue(CardValidator.isCvvValid(null, CardNetwork.VISA))
    assertTrue(CardValidator.isCvvValid("123", CardNetwork.VISA))
    assertFalse(CardValidator.isCvvValid("1234", CardNetwork.VISA))
    assertTrue(CardValidator.isCvvValid("1234", CardNetwork.AMEX))
    assertFalse(CardValidator.isCvvValid("123", CardNetwork.AMEX))
    assertTrue(CardValidator.isCvvValid("1234", CardNetwork.OTHER))

    assertTrue(CardValidator.isPinValid(null))
    assertTrue(CardValidator.isPinValid("1234"))
    assertTrue(CardValidator.isPinValid("123456"))
    assertFalse(CardValidator.isPinValid("123"))
    assertFalse(CardValidator.isPinValid("1234567"))
  }

  @Test
  fun computesExpiryStatusWithSixtyDayWindow() {
    val today = LocalDate.of(2026, 11, 25)

    assertEquals(ExpiryStatus.EXPIRED, CardValidator.expiryStatus(10, 2026, today))
    assertEquals(ExpiryStatus.EXPIRING_SOON, CardValidator.expiryStatus(11, 2026, today))
    assertEquals(ExpiryStatus.EXPIRING_SOON, CardValidator.expiryStatus(12, 2026, today))
    assertEquals(ExpiryStatus.VALID, CardValidator.expiryStatus(1, 2027, today))
    assertEquals(ExpiryStatus.VALID, CardValidator.expiryStatus(12, 2029, today))
  }
}
