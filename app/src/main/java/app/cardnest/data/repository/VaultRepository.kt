package app.cardnest.data.repository

import app.cardnest.data.storage.EncryptedVaultRecord
import app.cardnest.data.storage.VaultStorage
import app.cardnest.domain.merge.VaultMergeResult
import app.cardnest.domain.merge.VaultMerger
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardTombstone
import app.cardnest.domain.model.VaultSnapshot
import app.cardnest.security.EncryptedPayload
import app.cardnest.security.KeystoreManager
import app.cardnest.security.KeystoreResult
import app.cardnest.security.SessionManager
import app.cardnest.security.VaultCrypto
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface DekProtector {
  fun ensureKey(): KeystoreResult<Unit>
  fun recreateKey(): KeystoreResult<Unit>
  fun wrapDek(dek: ByteArray): KeystoreResult<EncryptedPayload>
  fun unwrapDek(wrapped: EncryptedPayload): KeystoreResult<ByteArray>
  fun deleteKey()
}

class KeystoreDekProtector(private val keystoreManager: KeystoreManager) : DekProtector {
  override fun ensureKey(): KeystoreResult<Unit> = keystoreManager.ensureKey()
  override fun recreateKey(): KeystoreResult<Unit> = keystoreManager.recreateKey()
  override fun wrapDek(dek: ByteArray): KeystoreResult<EncryptedPayload> = keystoreManager.wrapDek(dek)
  override fun unwrapDek(wrapped: EncryptedPayload): KeystoreResult<ByteArray> = keystoreManager.unwrapDek(wrapped)
  override fun deleteKey() = keystoreManager.deleteKey()
}

sealed interface VaultState {
  data object Loading : VaultState
  data object Uninitialized : VaultState
  data object Locked : VaultState
  data class Unlocked(val cards: List<CardRecord>) : VaultState
  data object KeyInvalidated : VaultState
}

sealed interface VaultActionResult {
  data object Success : VaultActionResult
  data object AuthRequired : VaultActionResult
  data object KeyInvalidated : VaultActionResult
  data object VaultLocked : VaultActionResult
  data class Error(val cause: Throwable) : VaultActionResult
}

class VaultRepository(private val storage: VaultStorage, private val dekProtector: DekProtector, private val sessionManager: SessionManager, scope: CoroutineScope, private val nowMs: () -> Long = System::currentTimeMillis, private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val vaultMutex = Mutex()
  private val stateLock = Any()
  private var activeSnapshot: VaultSnapshot? = null
  private var activeWrappedDek: EncryptedPayload? = null

  private val _vaultState = MutableStateFlow<VaultState>(VaultState.Loading)
  val vaultState: StateFlow<VaultState> = _vaultState.asStateFlow()

  private val _cards = MutableStateFlow<List<CardRecord>>(emptyList())
  val cards: StateFlow<List<CardRecord>> = _cards.asStateFlow()

  init {
    scope.launch {
      sessionManager.isUnlocked.collect { unlocked ->
        if (!unlocked) {
          clearInMemoryStateIfLocked()
        }
      }
    }
  }

  suspend fun initialize() = withContext(ioDispatcher) {
    vaultMutex.withLock {
      if (_vaultState.value != VaultState.Loading) {
        return@withLock
      }

      _vaultState.value = try {
        val record = storage.read()
        if (record.isInitialized) VaultState.Locked else VaultState.Uninitialized
      } catch (_: Throwable) {
        VaultState.KeyInvalidated
      }
    }
  }

  suspend fun createNewVault(initialSnapshot: VaultSnapshot = VaultSnapshot()): VaultActionResult = withContext(ioDispatcher) {
    vaultMutex.withLock {
      when (val keyResult = dekProtector.ensureKey()) {
        is KeystoreResult.Success -> Unit
        is KeystoreResult.AuthRequired -> return@withLock VaultActionResult.AuthRequired
        is KeystoreResult.KeyInvalidated -> {
          _vaultState.value = VaultState.KeyInvalidated
          return@withLock VaultActionResult.KeyInvalidated
        }
        is KeystoreResult.KeyMissing -> return@withLock VaultActionResult.Error(IllegalStateException("Keystore key missing"))
        is KeystoreResult.Error -> return@withLock VaultActionResult.Error(keyResult.cause)
      }

      val dek = VaultCrypto.generateDek()

      try {
        val wrappedDek = when (val wrapResult = dekProtector.wrapDek(dek)) {
          is KeystoreResult.Success -> wrapResult.value
          is KeystoreResult.AuthRequired -> return@withLock VaultActionResult.AuthRequired
          is KeystoreResult.KeyInvalidated -> {
            _vaultState.value = VaultState.KeyInvalidated
            return@withLock VaultActionResult.KeyInvalidated
          }
          is KeystoreResult.KeyMissing -> return@withLock VaultActionResult.Error(IllegalStateException("Keystore key missing"))
          is KeystoreResult.Error -> return@withLock VaultActionResult.Error(wrapResult.cause)
        }

        val normalizedSnapshot = initialSnapshot.copy(
          schemaVersion = VaultSnapshot.CURRENT_SCHEMA_VERSION,
          exportedAt = nowMs(),
        )

        val encryptedRecord = encryptRecord(normalizedSnapshot, dek, wrappedDek)
        storage.write(encryptedRecord)

        sessionManager.unlock(dek)
        publishUnlockedState(normalizedSnapshot, wrappedDek)

        VaultActionResult.Success
      } catch (e: Throwable) {
        VaultActionResult.Error(e)
      } finally {
        VaultCrypto.wipe(dek)
      }
    }
  }

  suspend fun unlockVault(): VaultActionResult = withContext(ioDispatcher) {
    vaultMutex.withLock {
      val record = try {
        storage.read()
      } catch (e: Throwable) {
        _vaultState.value = VaultState.KeyInvalidated
        return@withLock VaultActionResult.Error(e)
      }

      if (!record.isInitialized) {
        _vaultState.value = VaultState.Uninitialized
        return@withLock VaultActionResult.Error(IllegalStateException("Vault is not initialized"))
      }

      val wrappedDek = decodeWrappedDek(record) ?: return@withLock VaultActionResult.Error(IllegalStateException("Corrupted wrapped DEK"))
      val vaultIv = decodeBase64OrNull(record.vaultIv) ?: return@withLock VaultActionResult.Error(IllegalStateException("Corrupted vault IV"))
      val vaultCiphertext = decodeBase64OrNull(record.vaultCiphertext) ?: return@withLock VaultActionResult.Error(IllegalStateException("Corrupted vault payload"))

      val dek = when (val unwrapResult = dekProtector.unwrapDek(wrappedDek)) {
        is KeystoreResult.Success -> unwrapResult.value
        is KeystoreResult.AuthRequired -> return@withLock VaultActionResult.AuthRequired
        is KeystoreResult.KeyInvalidated -> {
          _vaultState.value = VaultState.KeyInvalidated
          return@withLock VaultActionResult.KeyInvalidated
        }
        is KeystoreResult.KeyMissing -> {
          _vaultState.value = VaultState.KeyInvalidated
          return@withLock VaultActionResult.KeyInvalidated
        }
        is KeystoreResult.Error -> return@withLock VaultActionResult.Error(unwrapResult.cause)
      }

      var plaintext: ByteArray? = null

      try {
        plaintext = VaultCrypto.decrypt(
          iv = vaultIv,
          ciphertext = vaultCiphertext,
          key = dek,
        )

        val snapshot = json.decodeFromString<VaultSnapshot>(plaintext.toString(StandardCharsets.UTF_8))

        sessionManager.unlock(dek)
        publishUnlockedState(snapshot, wrappedDek)

        VaultActionResult.Success
      } catch (e: Throwable) {
        VaultActionResult.Error(e)
      } finally {
        VaultCrypto.wipe(dek)
        VaultCrypto.wipe(plaintext)
      }
    }
  }

  fun lockVault() {
    sessionManager.lock()
    clearInMemoryStateIfLocked()
  }

  suspend fun upsertCard(card: CardRecord): VaultActionResult = mutateSnapshot { current ->
    val updatedCards = current.cards.filterNot { it.id == card.id } + card
    val updatedTombstones = current.tombstones.filterNot { it.cardId == card.id }

    current.copy(
      exportedAt = nowMs(),
      cards = updatedCards,
      tombstones = updatedTombstones,
    )
  }

  suspend fun markCardUsed(cardId: String, usedAt: Long = nowMs()): VaultActionResult = mutateSnapshot { current ->
    val updatedCards = current.cards.map { card ->
      if (card.id == cardId) {
        card.copy(usedAt = maxOf(card.usedAt ?: 0L, usedAt))
      } else {
        card
      }
    }

    current.copy(
      exportedAt = nowMs(),
      cards = updatedCards,
    )
  }

  suspend fun deleteCard(cardId: String, deletedAt: Long = nowMs()): VaultActionResult = mutateSnapshot { current ->
    val remainingCards = current.cards.filterNot { it.id == cardId }
    val updatedTombstones = current.tombstones.filterNot { it.cardId == cardId } + CardTombstone(
      cardId = cardId,
      deletedAt = deletedAt,
    )

    current.copy(
      exportedAt = nowMs(),
      cards = remainingCards,
      tombstones = updatedTombstones,
    )
  }

  suspend fun deleteAllCards(): VaultActionResult = mutateSnapshot { current ->
    current.copy(
      exportedAt = nowMs(),
      cards = emptyList(),
      tombstones = emptyList(),
    )
  }

  suspend fun previewMerge(incoming: VaultSnapshot): VaultMergeResult? = vaultMutex.withLock {
    val current = activeSnapshot ?: return null
    VaultMerger.merge(current, incoming, mergedAt = nowMs())
  }

  suspend fun mergeSnapshot(incoming: VaultSnapshot): VaultActionResult = mutateSnapshot { current ->
    VaultMerger.merge(current, incoming, mergedAt = nowMs()).snapshot
  }

  suspend fun replaceWithSnapshot(incoming: VaultSnapshot): VaultActionResult = mutateSnapshot {
    incoming.copy(
      schemaVersion = VaultSnapshot.CURRENT_SCHEMA_VERSION,
      exportedAt = nowMs(),
    )
  }

  suspend fun currentSnapshotForExport(): VaultSnapshot? = vaultMutex.withLock {
    val current = activeSnapshot ?: return null

    if (!sessionManager.isUnlocked.value) {
      return null
    }

    current.copy(
      schemaVersion = VaultSnapshot.CURRENT_SCHEMA_VERSION,
      exportedAt = nowMs(),
    )
  }

  suspend fun resetVault(initialSnapshot: VaultSnapshot? = null): VaultActionResult {
    sessionManager.lock()

    val resetResult = withContext(ioDispatcher) {
      vaultMutex.withLock {
        synchronized(stateLock) {
          activeSnapshot = null
          activeWrappedDek = null
          _cards.value = emptyList()
        }

        try {
          storage.clear()
          dekProtector.deleteKey()
          _vaultState.value = VaultState.Uninitialized
          VaultActionResult.Success
        } catch (e: Throwable) {
          VaultActionResult.Error(e)
        }
      }
    }

    if (resetResult !is VaultActionResult.Success) {
      return resetResult
    }

    return if (initialSnapshot != null) {
      createNewVault(initialSnapshot)
    } else {
      VaultActionResult.Success
    }
  }

  private suspend fun mutateSnapshot(transform: (VaultSnapshot) -> VaultSnapshot): VaultActionResult = withContext(ioDispatcher) {
    vaultMutex.withLock {
      val (current, wrappedDek) = synchronized(stateLock) {
        activeSnapshot to activeWrappedDek
      }

      if (current == null || wrappedDek == null) {
        return@withLock VaultActionResult.VaultLocked
      }

      val dekCopy = sessionManager.withDekOrNull { it.copyOf() } ?: return@withLock VaultActionResult.VaultLocked

      try {
        val updated = transform(current)
        val encryptedRecord = encryptRecord(updated, dekCopy, wrappedDek)
        storage.write(encryptedRecord)

        val published = publishUnlockedStateIfStillUnlocked(updated, wrappedDek)

        if (!published) {
          return@withLock VaultActionResult.VaultLocked
        }

        VaultActionResult.Success
      } catch (e: Throwable) {
        VaultActionResult.Error(e)
      } finally {
        VaultCrypto.wipe(dekCopy)
      }
    }
  }

  private fun publishUnlockedState(snapshot: VaultSnapshot, wrappedDek: EncryptedPayload) {
    synchronized(stateLock) {
      activeWrappedDek = wrappedDek
      activeSnapshot = snapshot
      _cards.value = snapshot.cards
      _vaultState.value = VaultState.Unlocked(snapshot.cards)
    }
  }

  private fun publishUnlockedStateIfStillUnlocked(snapshot: VaultSnapshot, wrappedDek: EncryptedPayload): Boolean = synchronized(stateLock) {
    if (!sessionManager.isUnlocked.value) {
      return false
    }

    activeWrappedDek = wrappedDek
    activeSnapshot = snapshot
    _cards.value = snapshot.cards
    _vaultState.value = VaultState.Unlocked(snapshot.cards)
    true
  }

  private fun clearInMemoryStateIfLocked() {
    synchronized(stateLock) {
      if (sessionManager.isUnlocked.value) {
        return
      }

      activeSnapshot = null
      activeWrappedDek = null
      _cards.value = emptyList()

      if (_vaultState.value is VaultState.Unlocked) {
        _vaultState.value = VaultState.Locked
      }
    }
  }

  private fun encryptRecord(snapshot: VaultSnapshot, dek: ByteArray, wrappedDek: EncryptedPayload): EncryptedVaultRecord {
    val plaintext = json.encodeToString(snapshot).toByteArray(StandardCharsets.UTF_8)

    return try {
      val encryptedVault = VaultCrypto.encrypt(plaintext, dek)

      EncryptedVaultRecord(
        formatVersion = EncryptedVaultRecord.CURRENT_FORMAT_VERSION,
        wrappedDekIv = Base64.getEncoder().encodeToString(wrappedDek.iv),
        wrappedDekCiphertext = Base64.getEncoder().encodeToString(wrappedDek.ciphertext),
        vaultIv = Base64.getEncoder().encodeToString(encryptedVault.iv),
        vaultCiphertext = Base64.getEncoder().encodeToString(encryptedVault.ciphertext),
      )
    } finally {
      VaultCrypto.wipe(plaintext)
    }
  }

  private fun decodeWrappedDek(record: EncryptedVaultRecord): EncryptedPayload? {
    val iv = decodeBase64OrNull(record.wrappedDekIv) ?: return null
    val ciphertext = decodeBase64OrNull(record.wrappedDekCiphertext) ?: return null

    return EncryptedPayload(
      iv = iv,
      ciphertext = ciphertext,
    )
  }

  private fun decodeBase64OrNull(value: String): ByteArray? = try {
    Base64.getDecoder().decode(value)
  } catch (_: IllegalArgumentException) {
    null
  }
}
