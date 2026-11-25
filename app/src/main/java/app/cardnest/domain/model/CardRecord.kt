package app.cardnest.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CardRecord(
  val id: String,
  val number: String,
  val expiryMonth: Int,
  val expiryYear: Int,
  val cardholderName: String,
  val network: CardNetwork,
  val cvv: String? = null,
  val pin: String? = null,
  val issuer: String? = null,
  val nickname: String? = null,
  val type: CardType? = null,
  val notes: String? = null,
  val appearance: CardAppearance = CardAppearance.Preset("obsidian"),
  val createdAt: Long,
  val modifiedAt: Long,
  val usedAt: Long? = null,
) {
  val lastActivityAt: Long
    get() = maxOf(usedAt ?: 0L, modifiedAt)
}
