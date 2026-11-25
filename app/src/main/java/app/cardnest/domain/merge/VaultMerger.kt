package app.cardnest.domain.merge

import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardTombstone
import app.cardnest.domain.model.VaultSnapshot

data class VaultMergePreview(
  val addedCount: Int,
  val updatedCount: Int,
  val removedCount: Int,
  val unchangedCount: Int,
)

data class VaultMergeResult(
  val snapshot: VaultSnapshot,
  val preview: VaultMergePreview,
)

object VaultMerger {
  fun merge(local: VaultSnapshot, incoming: VaultSnapshot, mergedAt: Long = System.currentTimeMillis()): VaultMergeResult {
    val localCards = local.cards.associateBy { it.id }
    val incomingCards = incoming.cards.associateBy { it.id }
    val localTombstones = local.tombstones.associateBy { it.cardId }
    val incomingTombstones = incoming.tombstones.associateBy { it.cardId }

    val allIds = (localCards.keys + incomingCards.keys + localTombstones.keys + incomingTombstones.keys).sorted()

    val mergedCards = mutableListOf<CardRecord>()
    val mergedTombstones = mutableListOf<CardTombstone>()

    var addedCount = 0
    var updatedCount = 0
    var removedCount = 0
    var unchangedCount = 0

    for (id in allIds) {
      val localCard = localCards[id]
      val incomingCard = incomingCards[id]
      val localTombstone = localTombstones[id]
      val incomingTombstone = incomingTombstones[id]

      val latestTombstone = newestTombstone(localTombstone, incomingTombstone)
      val winningCard = newestCard(localCard, incomingCard)

      if (winningCard == null) {
        if (latestTombstone != null) {
          mergedTombstones += latestTombstone
        }

        continue
      }

      if (latestTombstone != null && latestTombstone.deletedAt >= winningCard.modifiedAt) {
        mergedTombstones += latestTombstone

        if (localCard != null) {
          removedCount++
        }

        continue
      }

      val resolvedCard = combineUsageTimestamp(winningCard, localCard, incomingCard)
      mergedCards += resolvedCard

      when {
        localCard == null -> addedCount++
        incomingCard != null && incomingCard.modifiedAt > localCard.modifiedAt -> updatedCount++
        else -> unchangedCount++
      }
    }

    val snapshot = VaultSnapshot(
      schemaVersion = VaultSnapshot.CURRENT_SCHEMA_VERSION,
      exportedAt = mergedAt,
      cards = mergedCards,
      tombstones = mergedTombstones,
    )

    val preview = VaultMergePreview(
      addedCount = addedCount,
      updatedCount = updatedCount,
      removedCount = removedCount,
      unchangedCount = unchangedCount,
    )

    return VaultMergeResult(
      snapshot = snapshot,
      preview = preview,
    )
  }

  private fun newestCard(local: CardRecord?, incoming: CardRecord?): CardRecord? = when {
    local == null -> incoming
    incoming == null -> local
    incoming.modifiedAt > local.modifiedAt -> incoming
    else -> local
  }

  private fun newestTombstone(local: CardTombstone?, incoming: CardTombstone?): CardTombstone? = when {
    local == null -> incoming
    incoming == null -> local
    incoming.deletedAt >= local.deletedAt -> incoming
    else -> local
  }

  private fun combineUsageTimestamp(winner: CardRecord, local: CardRecord?, incoming: CardRecord?): CardRecord {
    val maxUsedAt = listOfNotNull(local?.usedAt, incoming?.usedAt).maxOrNull()
    return if (maxUsedAt != winner.usedAt) {
      winner.copy(usedAt = maxUsedAt)
    } else {
      winner
    }
  }
}
