package app.cardnest.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CardTombstone(
  val cardId: String,
  val deletedAt: Long,
)

@Serializable
data class VaultSnapshot(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val exportedAt: Long = 0L,
  val cards: List<CardRecord> = emptyList(),
  val tombstones: List<CardTombstone> = emptyList(),
) {
  companion object {
    const val CURRENT_SCHEMA_VERSION = 1
  }
}
