package app.cardnest.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CardType(val displayName: String) {
  CREDIT("Credit"),
  DEBIT("Debit"),
  PREPAID("Prepaid"),
}
