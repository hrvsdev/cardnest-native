package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork
import org.junit.Assert.assertEquals
import org.junit.Test

class CardNetworkDetectorTest {
  @Test
  fun detectsVisaMastercardAmexDiners() {
    assertEquals(CardNetwork.VISA, CardNetworkDetector.detect("4111 1111 1111 1111"))
    assertEquals(CardNetwork.MASTERCARD, CardNetworkDetector.detect("5412 3456 7890 1234"))
    assertEquals(CardNetwork.MASTERCARD, CardNetworkDetector.detect("2221 0000 0000 0000"))
    assertEquals(CardNetwork.MASTERCARD, CardNetworkDetector.detect("2720 9999 9999 9999"))
    assertEquals(CardNetwork.AMEX, CardNetworkDetector.detect("3400 000000 00009"))
    assertEquals(CardNetwork.AMEX, CardNetworkDetector.detect("3782 822463 10005"))
    assertEquals(CardNetwork.DINERS, CardNetworkDetector.detect("3005 000000 0000"))
    assertEquals(CardNetwork.DINERS, CardNetworkDetector.detect("3600 000000 0000"))
    assertEquals(CardNetwork.DINERS, CardNetworkDetector.detect("3852 000000 0000"))
    assertEquals(CardNetwork.JCB, CardNetworkDetector.detect("3528 0000 0000 0007"))
    assertEquals(CardNetwork.JCB, CardNetworkDetector.detect("3589 1234 5678 9012"))
    assertEquals(CardNetwork.UNIONPAY, CardNetworkDetector.detect("6221 2600 0000 0000"))
  }

  @Test
  fun disambiguatesRuPayAndDiscover() {
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("6521 5000 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("6522 1000 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("6528 0000 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("6074 8400 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("6080 0100 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("8172 0000 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("8201 0000 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("5085 0000 0000 0000"))
    assertEquals(CardNetwork.RUPAY, CardNetworkDetector.detect("6012 0000 0000 0000"))

    assertEquals(CardNetwork.DISCOVER, CardNetworkDetector.detect("6011 1111 1111 1117"))
    assertEquals(CardNetwork.DISCOVER, CardNetworkDetector.detect("6440 0000 0000 0000"))
    assertEquals(CardNetwork.DISCOVER, CardNetworkDetector.detect("6500 0000 0000 0000"))
  }

  @Test
  fun fallsBackToOtherForUnknownOrEmpty() {
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect(""))
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect("   "))
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect("9999 0000 0000 0000"))
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect("2220 0000 0000 0000"))
  }
}
