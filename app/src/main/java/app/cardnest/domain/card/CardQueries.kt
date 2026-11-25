package app.cardnest.domain.card

import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardType

object CardQueries {
  private const val MIN_CARDS_FOR_FILTER_CHIPS = 4

  fun sortByRecency(cards: List<CardRecord>): List<CardRecord> = cards.sortedWith(
    compareByDescending<CardRecord> { it.lastActivityAt }
      .thenByDescending { it.createdAt }
      .thenBy { it.id },
  )

  fun shouldShowTypeFilterChips(cards: List<CardRecord>): Boolean {
    if (cards.size < MIN_CARDS_FOR_FILTER_CHIPS) {
      return false
    }

    val distinctTypes = cards.mapNotNull { it.type }.toSet()
    return distinctTypes.size >= 2
  }

  fun availableTypes(cards: List<CardRecord>): List<CardType> {
    val present = cards.mapNotNull { it.type }.toSet()
    return CardType.entries.filter { it in present }
  }

  fun filterAndSearch(cards: List<CardRecord>, selectedType: CardType? = null, query: String = ""): List<CardRecord> {
    val trimmedQuery = query.trim()
    val digitQuery = trimmedQuery.filter(Char::isDigit)

    return cards.filter { card ->
      val typeMatches = selectedType == null || card.type == selectedType

      if (!typeMatches) {
        return@filter false
      }

      if (trimmedQuery.isEmpty()) {
        return@filter true
      }

      matchesQuery(card, trimmedQuery, digitQuery)
    }
  }

  fun mostCommonCardholderName(cards: List<CardRecord>): String? {
    val nonBlank = cards.filter { it.cardholderName.isNotBlank() }

    if (nonBlank.isEmpty()) {
      return null
    }

    val grouped = nonBlank.groupBy { it.cardholderName.trim().lowercase() }
    val bestGroup = grouped.values.maxWith(
      compareBy<List<CardRecord>> { it.size }
        .thenBy { group -> group.maxOf { it.lastActivityAt } },
    )

    return bestGroup.maxBy { it.lastActivityAt }.cardholderName.trim()
  }

  private fun matchesQuery(card: CardRecord, query: String, digitQuery: String): Boolean = when {
    card.issuer?.contains(query, ignoreCase = true) == true -> true
    card.nickname?.contains(query, ignoreCase = true) == true -> true
    card.cardholderName.contains(query, ignoreCase = true) -> true
    card.network.displayName.contains(query, ignoreCase = true) -> true
    card.type?.displayName?.contains(query, ignoreCase = true) == true -> true
    card.notes?.contains(query, ignoreCase = true) == true -> true
    digitQuery.isNotEmpty() && card.number.contains(digitQuery) -> true
    else -> false
  }
}
