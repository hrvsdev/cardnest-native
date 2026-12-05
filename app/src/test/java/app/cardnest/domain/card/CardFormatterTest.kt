package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardFormatterTest {
  @Test
  fun formatsNumbersByNetworkGrouping() {
    assertEquals("4111 1111 1111 4821", CardFormatter.formatNumber("4111111111114821", CardNetwork.VISA))
    assertEquals("3782 822463 18431", CardFormatter.formatNumber("378282246318431", CardNetwork.AMEX))
    assertEquals("3600 000000 4821", CardFormatter.formatNumber("36000000004821", CardNetwork.DINERS))
    assertEquals("6221 2600 1234 567 4821", CardFormatter.formatNumber("6221260012345674821", CardNetwork.UNIONPAY))
    assertEquals("3528 0000 1234 567 4821", CardFormatter.formatNumber("3528000012345674821", CardNetwork.JCB))
    assertEquals("4111 11", CardFormatter.formatNumber("4111-11", CardNetwork.VISA))
  }

  @Test
  fun masksNumbersWithoutLoneDotsGluedToDigits() {
    assertEquals("•••• •••• •••• 4821", CardFormatter.formatMaskedNumber("4111111111114821", CardNetwork.VISA))
    assertEquals("•••• •••••• 18431", CardFormatter.formatMaskedNumber("378282246318431", CardNetwork.AMEX))
    assertEquals("•••• •••••• 4821", CardFormatter.formatMaskedNumber("36000000004821", CardNetwork.DINERS))
    assertEquals("•••• •••• •••• ••• 4821", CardFormatter.formatMaskedNumber("6221260012345674821", CardNetwork.UNIONPAY))
    assertEquals("•••• •••• •••• ••• 4821", CardFormatter.formatMaskedNumber("3528000012345674821", CardNetwork.JCB))
    assertEquals("•••• •••• ••• 9876", CardFormatter.formatMaskedNumber("912345678909876", CardNetwork.OTHER))
  }

  @Test
  fun sanitizesAndParsesExpiryInput() {
    assertEquals("05", CardFormatter.sanitizeExpiryInput("5"))
    assertEquals("05/29", CardFormatter.sanitizeExpiryInput("529"))
    assertEquals("12/28", CardFormatter.sanitizeExpiryInput("1228"))
    assertEquals("0", CardFormatter.sanitizeExpiryInput("00"))
    assertEquals("1", CardFormatter.sanitizeExpiryInput("19"))
    assertEquals("09/30", CardFormatter.formatExpiry(9, 2030))

    assertEquals(5 to 2029, CardFormatter.parseExpiry("05/29"))
    assertEquals(12 to 2031, CardFormatter.parseExpiry("1231"))
    assertNull(CardFormatter.parseExpiry("00/29"))
    assertNull(CardFormatter.parseExpiry("13/29"))
    assertNull(CardFormatter.parseExpiry("05/2"))
  }
}
