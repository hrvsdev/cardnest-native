package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardQueriesTest {
  private fun sampleCard(id: String, number: String = "4111111111114821", cardholderName: String = "Harsh Vyas", network: CardNetwork = CardNetwork.VISA, issuer: String? = "HDFC", nickname: String? = "Millennia", type: CardType? = CardType.CREDIT, notes: String? = null, createdAt: Long = 100L, modifiedAt: Long = 100L, usedAt: Long? = null): CardRecord = CardRecord(
    id = id,
    number = number,
    expiryMonth = 12,
    expiryYear = 2029,
    cardholderName = cardholderName,
    network = network,
    issuer = issuer,
    nickname = nickname,
    type = type,
    notes = notes,
    createdAt = createdAt,
    modifiedAt = modifiedAt,
    usedAt = usedAt,
  )

  @Test
  fun sortsByMaxOfUsedAtAndModifiedAtDescending() {
    val modifiedNewest = sampleCard(id = "a", modifiedAt = 300L, usedAt = null)
    val usedNewest = sampleCard(id = "b", modifiedAt = 100L, usedAt = 500L)
    val oldest = sampleCard(id = "c", modifiedAt = 200L, usedAt = 150L)

    val sorted = CardQueries.sortByRecency(listOf(oldest, modifiedNewest, usedNewest))
    assertEquals(listOf("b", "a", "c"), sorted.map { it.id })
  }

  @Test
  fun searchesAcrossAllCardFields() {
    val hdfc = sampleCard(id = "1", number = "4111111111114821", issuer = "HDFC", nickname = "Millennia", type = CardType.CREDIT, notes = "5% Amazon cashback")
    val icici = sampleCard(id = "2", number = "6521500000009912", network = CardNetwork.RUPAY, issuer = "ICICI", nickname = "Coral", type = CardType.DEBIT, cardholderName = "Riya Vyas")

    val cards = listOf(hdfc, icici)

    assertEquals(listOf("1"), CardQueries.search(cards, query = "millennia").map { it.id })
    assertEquals(listOf("1"), CardQueries.search(cards, query = "amazon").map { it.id })
    assertEquals(listOf("1"), CardQueries.search(cards, query = "4821").map { it.id })
    assertEquals(listOf("2"), CardQueries.search(cards, query = "rupay").map { it.id })
    assertEquals(listOf("2"), CardQueries.search(cards, query = "riya").map { it.id })
    assertEquals(listOf("2"), CardQueries.search(cards, query = "deb").map { it.id })
  }

  @Test
  fun everyTypedWordMustMatchButInAnyField() {
    val hdfc = sampleCard(id = "1", number = "4111111111114821", issuer = "HDFC", nickname = "Millennia")
    val other = sampleCard(id = "2", number = "4111222233339912", issuer = "HDFC", nickname = "Regalia")
    val cards = listOf(hdfc, other)

    assertEquals(listOf("1"), CardQueries.search(cards, query = "millennia hdfc").map { it.id })
    assertEquals(listOf("1"), CardQueries.search(cards, query = " hdfc  4821 ").map { it.id })
    assertEquals(listOf("2"), CardQueries.search(cards, query = "4111 2222").map { it.id })
    assertEquals(listOf("2"), CardQueries.search(cards, query = "4111-2222").map { it.id })
    assertEquals(listOf("2"), CardQueries.search(cards, query = "hdfc 4111-2222").map { it.id })
    assertTrue(CardQueries.search(cards, query = "platinum 4821").isEmpty())
  }

  @Test
  fun picksMostCommonCardholderNameWithRecencyTieBreak() {
    assertNull(CardQueries.mostCommonCardholderName(emptyList()))

    val cards = listOf(
      sampleCard(id = "1", cardholderName = "Harsh Vyas", modifiedAt = 100L),
      sampleCard(id = "2", cardholderName = "harsh vyas", modifiedAt = 300L),
      sampleCard(id = "3", cardholderName = "Family Member", modifiedAt = 400L),
    )
    assertEquals("harsh vyas", CardQueries.mostCommonCardholderName(cards))

    val tied = listOf(
      sampleCard(id = "1", cardholderName = "Older Name", modifiedAt = 100L),
      sampleCard(id = "2", cardholderName = "Recent Name", modifiedAt = 500L),
    )
    assertEquals("Recent Name", CardQueries.mostCommonCardholderName(tied))
  }
}
