package app.cardnest.domain.card

import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardDraftTest {
  private val look = CardAppearance.Preset("obsidian")

  @Test
  fun `a number and an expiry are enough for a card`() {
    val card = CardDraft(number = "4111111111111111", expiry = "0531", name = "  ", issuer = " HDFC ").toCard("id", look, now = 7L)!!
    assertEquals(CardNetwork.VISA, card.network)
    assertEquals(5 to 2031, card.expiryMonth to card.expiryYear)
    assertEquals("HDFC", card.issuer)
    assertEquals("", card.cardholderName)
    assertNull(card.cvv)
    assertNull(card.nickname)
    assertEquals(7L, card.createdAt)
  }

  @Test
  fun `without either there is no card`() {
    assertNull(CardDraft(number = "4111111111111111", expiry = "05").toCard("id", look, 0L))
    assertNull(CardDraft(number = "41111", expiry = "0531").toCard("id", look, 0L))
    assertNull(CardDraft(number = "411111111111111", expiry = "0531").toCard("id", look, 0L))
  }

  @Test
  fun `a mistyped number is doubted but still makes a card`() {
    val draft = CardDraft(number = "4111111111111112", expiry = "0531")
    assertTrue(draft.isNumberDoubtful)
    assertFalse(draft.isNumberDone)
    assertTrue(draft.toCard("id", look, 0L) != null)
  }

  @Test
  fun `a number is not doubted before all of it is there`() {
    assertFalse(CardDraft(number = "41111111").isNumberDoubtful)
  }

  @Test
  fun `a number that may still go on is not doubted`() {
    assertFalse(CardDraft(number = "6200000000000001").isNumberDoubtful)
    assertTrue(CardDraft(number = "6200000000000000001").isNumberDoubtful)
  }

  @Test
  fun `a CVV has to fit the network, or be left out`() {
    val visa = CardDraft(number = "4111111111111111", expiry = "0531")
    assertFalse(visa.isCvvWrong)
    for (cvv in listOf("12", "1234")) assertNull(visa.copy(cvv = cvv).toCard("id", look, 0L))
    assertEquals("123", visa.copy(cvv = "123").toCard("id", look, 0L)!!.cvv)
  }

  @Test
  fun `a number is done at the length of its network`() {
    assertTrue(CardDraft(number = "378282246310005").isNumberDone)
    assertFalse(CardDraft(number = "411111111111111").isNumberDone)
    assertTrue(CardDraft(number = "378282246310005", cvv = "1234").isCvvDone)
    assertFalse(CardDraft(number = "378282246310005", cvv = "123").isCvvDone)
  }

  @Test
  fun `a pasted number keeps only its digits`() {
    assertEquals("4111111111111111", CardDraft.cleanNumber("4111 1111-1111 1111 99"))
  }

  @Test
  fun `an expiry is understood however it is written`() {
    assertEquals("0531", CardDraft.cleanExpiry("05/31"))
    assertEquals("0531", CardDraft.cleanExpiry("05/2031"))
    assertEquals("0531", CardDraft.cleanExpiry("5/2031"))
    assertEquals("05", CardDraft.cleanExpiry("5"))
    assertEquals("1", CardDraft.cleanExpiry("1"))
  }

  @Test
  fun `a past expiry is noticed`() {
    assertTrue(CardDraft(expiry = "0120").isExpired)
    assertFalse(CardDraft(expiry = "1299").isExpired)
    assertFalse(CardDraft(expiry = "05").isExpired)
  }
}
