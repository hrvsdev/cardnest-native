package app.cardnest.data.repository

import app.cardnest.data.storage.EncryptedVaultRecord
import app.cardnest.data.storage.VaultStorage
import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.VaultSnapshot
import app.cardnest.security.EncryptedPayload
import app.cardnest.security.KeystoreResult
import app.cardnest.security.SessionManager
import app.cardnest.security.VaultCrypto
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeVaultStorage(private val onWrite: (suspend () -> Unit)? = null) : VaultStorage {
  private val state = MutableStateFlow(EncryptedVaultRecord())
  override val data: Flow<EncryptedVaultRecord> = state

  override suspend fun read(): EncryptedVaultRecord = state.value

  override suspend fun write(record: EncryptedVaultRecord) {
    onWrite?.invoke()
    state.value = record
  }

  override suspend fun clear() {
    state.value = EncryptedVaultRecord()
  }
}

private class FakeDekProtector : DekProtector {
  private var kek: ByteArray? = null
  var invalidated: Boolean = false
  var requireAuth: Boolean = false

  override fun ensureKey(): KeystoreResult<Unit> = when {
    invalidated -> KeystoreResult.KeyInvalidated
    else -> {
      if (kek == null) {
        kek = VaultCrypto.generateDek()
      }

      KeystoreResult.Success(Unit)
    }
  }

  override fun recreateKey(): KeystoreResult<Unit> {
    invalidated = false
    kek = VaultCrypto.generateDek()
    return KeystoreResult.Success(Unit)
  }

  override fun wrapDek(dek: ByteArray): KeystoreResult<EncryptedPayload> = when {
    invalidated -> KeystoreResult.KeyInvalidated
    requireAuth -> KeystoreResult.AuthRequired
    else -> {
      val activeKek = kek ?: return KeystoreResult.KeyMissing
      KeystoreResult.Success(VaultCrypto.encrypt(dek, activeKek))
    }
  }

  override fun unwrapDek(wrapped: EncryptedPayload): KeystoreResult<ByteArray> = when {
    invalidated -> KeystoreResult.KeyInvalidated
    requireAuth -> KeystoreResult.AuthRequired
    else -> {
      val activeKek = kek ?: return KeystoreResult.KeyMissing
      KeystoreResult.Success(VaultCrypto.decrypt(wrapped.iv, wrapped.ciphertext, activeKek))
    }
  }

  override fun deleteKey() {
    VaultCrypto.wipe(kek)
    kek = null
    invalidated = false
  }
}

class VaultRepositoryTest {
  private fun sampleCard(id: String, nickname: String = "Millennia", modifiedAt: Long = 100L): CardRecord = CardRecord(
    id = id,
    number = "4111111111114821",
    expiryMonth = 12,
    expiryYear = 2029,
    cardholderName = "Harsh Vyas",
    network = CardNetwork.VISA,
    nickname = nickname,
    createdAt = 100L,
    modifiedAt = modifiedAt,
  )

  @Test
  fun createsLocksUnlocksAndPersistsEncryptedCards() = runTest {
    val storage = FakeVaultStorage()
    val protector = FakeDekProtector()
    val session = SessionManager(clock = { 1_000L })
    val repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 500L })

    repo.initialize()
    assertEquals(VaultState.Uninitialized, repo.vaultState.value)

    assertEquals(VaultActionResult.Success, repo.createNewVault())
    assertTrue(repo.vaultState.value is VaultState.Unlocked)

    val card = sampleCard(id = "c1")
    assertEquals(VaultActionResult.Success, repo.upsertCard(card))
    assertEquals(listOf(card), repo.cards.value)

    val persisted = storage.read()
    assertTrue(persisted.isInitialized)
    assertFalse(persisted.vaultCiphertext.contains("4111111111114821"))

    repo.lockVault()
    assertEquals(VaultState.Locked, repo.vaultState.value)
    assertTrue(repo.cards.value.isEmpty())
    assertEquals(VaultActionResult.VaultLocked, repo.upsertCard(sampleCard(id = "c2")))

    assertEquals(VaultActionResult.Success, repo.unlockVault())
    assertEquals(listOf(card), repo.cards.value)
  }

  @Test
  fun marksUsedDeletesWithTombstoneAndDeletesAll() = runTest {
    val storage = FakeVaultStorage()
    val protector = FakeDekProtector()
    val session = SessionManager(clock = { 1_000L })
    val repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 900L })

    repo.createNewVault()
    repo.upsertCard(sampleCard(id = "c1"))
    repo.upsertCard(sampleCard(id = "c2"))

    assertEquals(VaultActionResult.Success, repo.markCardUsed("c1", usedAt = 750L))
    assertEquals(750L, repo.cards.value.first { it.id == "c1" }.usedAt)

    assertEquals(VaultActionResult.Success, repo.deleteCard("c1", deletedAt = 800L))
    assertEquals(listOf("c2"), repo.cards.value.map { it.id })

    val exported = repo.currentSnapshotForExport()
    assertNotNull(exported)
    assertEquals(1, exported!!.tombstones.size)
    assertEquals("c1", exported.tombstones.first().cardId)
    assertEquals(800L, exported.tombstones.first().deletedAt)

    assertEquals(VaultActionResult.Success, repo.deleteAllCards())
    val cleared = repo.currentSnapshotForExport()!!
    assertTrue(cleared.cards.isEmpty())
    assertTrue(cleared.tombstones.isEmpty())
  }

  @Test
  fun serializesConcurrentWritesWithoutLosingUpdates() = runTest {
    val storage = FakeVaultStorage()
    val protector = FakeDekProtector()
    val session = SessionManager(clock = { 1_000L })
    val repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 500L })

    repo.createNewVault()

    val jobs = (1..20).map { index ->
      async {
        repo.upsertCard(sampleCard(id = "card-$index", nickname = "Card $index"))
      }
    }

    val results = jobs.awaitAll()
    assertTrue(results.all { it == VaultActionResult.Success })
    assertEquals(20, repo.cards.value.size)
  }

  @Test
  fun handlesKeyInvalidatedAndResetRecovery() = runTest {
    val storage = FakeVaultStorage()
    val protector = FakeDekProtector()
    val session = SessionManager(clock = { 1_000L })
    val repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 500L })

    repo.createNewVault()
    repo.upsertCard(sampleCard(id = "c1"))
    repo.lockVault()

    protector.invalidated = true
    assertEquals(VaultActionResult.KeyInvalidated, repo.unlockVault())
    assertEquals(VaultState.KeyInvalidated, repo.vaultState.value)

    val backupSnapshot = VaultSnapshot(cards = listOf(sampleCard(id = "restored-1")))
    assertEquals(VaultActionResult.Success, repo.resetVault(initialSnapshot = backupSnapshot))
    assertEquals(listOf("restored-1"), repo.cards.value.map { it.id })
  }

  @Test
  fun lockMidWriteNeverResurrectsUnlockedState() = runTest {
    lateinit var repo: VaultRepository
    var shouldLockDuringWrite = false

    val storage = FakeVaultStorage(
      onWrite = {
        if (shouldLockDuringWrite) {
          repo.lockVault()
        }
      },
    )

    val protector = FakeDekProtector()
    val session = SessionManager(clock = { 1_000L })
    repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 500L })

    repo.createNewVault()
    shouldLockDuringWrite = true

    val result = repo.upsertCard(sampleCard(id = "mid-lock"))
    assertEquals(VaultActionResult.VaultLocked, result)
    assertEquals(VaultState.Locked, repo.vaultState.value)
    assertTrue(repo.cards.value.isEmpty())
  }
}
