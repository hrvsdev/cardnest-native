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
  fun readsRuPayAndUnionPayRangesToTheSixthDigit() {
    for ((start, network) in listOf(
      "652149" to CardNetwork.DISCOVER, "652150" to CardNetwork.RUPAY, "652700" to CardNetwork.RUPAY, "653149" to CardNetwork.RUPAY, "653150" to CardNetwork.DISCOVER,
      "508500" to CardNetwork.RUPAY, "606985" to CardNetwork.RUPAY, "608500" to CardNetwork.RUPAY,
      "810000" to CardNetwork.UNIONPAY, "817199" to CardNetwork.UNIONPAY, "817200" to CardNetwork.RUPAY, "820199" to CardNetwork.RUPAY,
      "353011" to CardNetwork.JCB, "356600" to CardNetwork.JCB,
    )) assertEquals(start, network, CardNetworkDetector.detect(start + "0000000000"))
  }

  @Test
  fun tellsNoNetworkUntilTheDigitsDo() {
    for ((typed, network) in listOf(
      "4" to CardNetwork.VISA, "5" to CardNetwork.OTHER, "51" to CardNetwork.MASTERCARD, "22" to CardNetwork.OTHER, "2221" to CardNetwork.MASTERCARD, "37" to CardNetwork.AMEX,
      "6" to CardNetwork.OTHER, "60" to CardNetwork.OTHER, "6011" to CardNetwork.DISCOVER, "607" to CardNetwork.RUPAY,
      "65" to CardNetwork.OTHER, "650" to CardNetwork.DISCOVER, "6521" to CardNetwork.OTHER, "65215" to CardNetwork.RUPAY, "6522" to CardNetwork.RUPAY, "6531" to CardNetwork.OTHER,
      "81" to CardNetwork.OTHER, "816" to CardNetwork.UNIONPAY, "8172" to CardNetwork.RUPAY,
    )) assertEquals(typed, network, CardNetworkDetector.detect(typed))
  }

  @Test
  fun fallsBackToOtherForUnknownOrEmpty() {
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect(""))
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect("   "))
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect("9999 0000 0000 0000"))
    assertEquals(CardNetwork.OTHER, CardNetworkDetector.detect("2220 0000 0000 0000"))
  }
}
