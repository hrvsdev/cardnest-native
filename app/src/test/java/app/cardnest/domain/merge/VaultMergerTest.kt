package app.cardnest.domain.merge

import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardTombstone
import app.cardnest.domain.model.VaultSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class VaultMergerTest {
  private fun card(id: String, nickname: String, modifiedAt: Long, usedAt: Long? = null): CardRecord = CardRecord(
    id = id,
    number = "4111111111111111",
    expiryMonth = 12,
    expiryYear = 2029,
    cardholderName = "Harsh Vyas",
    network = CardNetwork.VISA,
    nickname = nickname,
    createdAt = 10L,
    modifiedAt = modifiedAt,
    usedAt = usedAt,
  )

  @Test
  fun mergesAddsUpdatesUnchangedAndPreservesMaxUsedAt() {
    val local = VaultSnapshot(
      cards = listOf(
        card(id = "1", nickname = "Local Old", modifiedAt = 100L, usedAt = 900L),
        card(id = "2", nickname = "Local New", modifiedAt = 500L, usedAt = 200L),
        card(id = "3", nickname = "Local Only", modifiedAt = 150L),
      ),
    )

    val incoming = VaultSnapshot(
      cards = listOf(
        card(id = "1", nickname = "Incoming Updated", modifiedAt = 250L, usedAt = 300L),
        card(id = "2", nickname = "Incoming Stale", modifiedAt = 400L, usedAt = 800L),
        card(id = "4", nickname = "Incoming Added", modifiedAt = 300L),
      ),
    )

    val result = VaultMerger.merge(local, incoming, mergedAt = 1000L)

    assertEquals(1, result.preview.addedCount)
    assertEquals(1, result.preview.updatedCount)
    assertEquals(0, result.preview.removedCount)
    assertEquals(2, result.preview.unchangedCount)

    val byId = result.snapshot.cards.associateBy { it.id }
    assertEquals("Incoming Updated", byId["1"]?.nickname)
    assertEquals(900L, byId["1"]?.usedAt)
    assertEquals("Local New", byId["2"]?.nickname)
    assertEquals(800L, byId["2"]?.usedAt)
    assertEquals("Local Only", byId["3"]?.nickname)
    assertEquals("Incoming Added", byId["4"]?.nickname)
  }

  @Test
  fun respectsTombstonesAndAllowsReEditAfterDeletion() {
    val local = VaultSnapshot(
      cards = listOf(
        card(id = "deleted-remotely", nickname = "Old", modifiedAt = 100L),
        card(id = "re-edited-locally", nickname = "Reborn", modifiedAt = 500L),
      ),
      tombstones = listOf(
        CardTombstone(cardId = "deleted-locally", deletedAt = 300L),
        CardTombstone(cardId = "deleted-both", deletedAt = 200L),
      ),
    )

    val incoming = VaultSnapshot(
      cards = listOf(
        card(id = "deleted-locally", nickname = "Stale Copy", modifiedAt = 250L),
      ),
      tombstones = listOf(
        CardTombstone(cardId = "deleted-remotely", deletedAt = 400L),
        CardTombstone(cardId = "re-edited-locally", deletedAt = 300L),
        CardTombstone(cardId = "deleted-both", deletedAt = 600L),
      ),
    )

    val result = VaultMerger.merge(local, incoming, mergedAt = 1000L)

    assertEquals(0, result.preview.addedCount)
    assertEquals(0, result.preview.updatedCount)
    assertEquals(1, result.preview.removedCount)
    assertEquals(1, result.preview.unchangedCount)

    assertEquals(listOf("re-edited-locally"), result.snapshot.cards.map { it.id })

    val tombstonesById = result.snapshot.tombstones.associateBy { it.cardId }
    assertEquals(setOf("deleted-both", "deleted-locally", "deleted-remotely"), tombstonesById.keys)
    assertEquals(600L, tombstonesById["deleted-both"]?.deletedAt)
  }
}
