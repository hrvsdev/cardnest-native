package app.cardnest.ui.screens.lock

import app.cardnest.data.repository.DekProtector
import app.cardnest.data.repository.VaultRepository
import app.cardnest.data.repository.VaultState
import app.cardnest.data.storage.EncryptedVaultRecord
import app.cardnest.data.storage.VaultStorage
import app.cardnest.security.BiometricAuthResult
import app.cardnest.security.EncryptedPayload
import app.cardnest.security.KeystoreResult
import app.cardnest.security.SessionManager
import app.cardnest.security.VaultCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class InMemoryVaultStorage : VaultStorage {
  private val state = MutableStateFlow(EncryptedVaultRecord())
  override val data: Flow<EncryptedVaultRecord> = state

  override suspend fun read(): EncryptedVaultRecord = state.value

  override suspend fun write(record: EncryptedVaultRecord) {
    state.value = record
  }

  override suspend fun clear() {
    state.value = EncryptedVaultRecord()
  }
}

private class InMemoryDekProtector : DekProtector {
  private var kek: ByteArray? = null
  var invalidated: Boolean = false
  var authRequired: Boolean = false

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
    authRequired -> KeystoreResult.AuthRequired
    else -> {
      val active = kek ?: return KeystoreResult.KeyMissing
      KeystoreResult.Success(VaultCrypto.encrypt(dek, active))
    }
  }

  override fun unwrapDek(wrapped: EncryptedPayload): KeystoreResult<ByteArray> = when {
    invalidated -> KeystoreResult.KeyInvalidated
    authRequired -> KeystoreResult.AuthRequired
    else -> {
      val active = kek ?: return KeystoreResult.KeyMissing
      KeystoreResult.Success(VaultCrypto.decrypt(wrapped.iv, wrapped.ciphertext, active))
    }
  }

  override fun deleteKey() {
    VaultCrypto.wipe(kek)
    kek = null
    invalidated = false
  }
}

@OptIn(ExperimentalCoroutinesApi::class)
class VaultGateViewModelTest {
  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun gatesOnDeviceSecurityAndRePromptsAfterBackgroundingWhileLocked() = runTest(testDispatcher) {
    var deviceSecure = false
    val backgroundEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val storage = InMemoryVaultStorage()
    val protector = InMemoryDekProtector()
    val session = SessionManager(clock = { 1_000L })
    val repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 500L }, ioDispatcher = testDispatcher)
    val viewModel = VaultGateViewModel(
      vaultRepository = repo,
      isDeviceSecureCheck = { deviceSecure },
      ensureKeystoreKey = protector::ensureKey,
      appBackgroundedEvents = backgroundEvents,
      ioDispatcher = testDispatcher,
    )

    repo.initialize()
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.isDeviceSecure)
    assertNull(viewModel.uiState.value.pendingPrompt)

    deviceSecure = true
    viewModel.refreshDeviceSecurity()
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.isDeviceSecure)
    assertEquals(VaultState.Uninitialized, viewModel.uiState.value.vaultState)

    viewModel.requestCreateVault()
    advanceUntilIdle()
    assertEquals(BiometricPromptRequest.CREATE, viewModel.uiState.value.pendingPrompt)

    viewModel.onPromptLaunched(BiometricPromptRequest.CREATE)
    viewModel.onBiometricResult(BiometricAuthResult.Succeeded)
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.vaultState is VaultState.Unlocked)

    viewModel.lockNow()
    advanceUntilIdle()

    assertEquals(VaultState.Locked, viewModel.uiState.value.vaultState)
    assertEquals(BiometricPromptRequest.UNLOCK, viewModel.uiState.value.pendingPrompt)

    viewModel.onPromptLaunched(BiometricPromptRequest.UNLOCK)
    viewModel.onBiometricResult(BiometricAuthResult.Cancelled)
    advanceUntilIdle()

    assertNull(viewModel.uiState.value.pendingPrompt)

    backgroundEvents.tryEmit(Unit)
    advanceUntilIdle()

    assertEquals(BiometricPromptRequest.UNLOCK, viewModel.uiState.value.pendingPrompt)
  }

  @Test
  fun locksImmediatelyWhenDeviceBecomesInsecureAndHandlesAuthErrors() = runTest(testDispatcher) {
    var deviceSecure = true
    val storage = InMemoryVaultStorage()
    val protector = InMemoryDekProtector()
    val session = SessionManager(clock = { 1_000L })
    val repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 500L }, ioDispatcher = testDispatcher)
    val viewModel = VaultGateViewModel(
      vaultRepository = repo,
      isDeviceSecureCheck = { deviceSecure },
      ensureKeystoreKey = protector::ensureKey,
      ioDispatcher = testDispatcher,
    )

    repo.initialize()
    repo.createNewVault()
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.vaultState is VaultState.Unlocked)

    deviceSecure = false
    viewModel.refreshDeviceSecurity()
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.isDeviceSecure)
    assertEquals(VaultState.Locked, viewModel.uiState.value.vaultState)
    assertFalse(session.isUnlocked.value)

    deviceSecure = true
    viewModel.refreshDeviceSecurity()
    advanceUntilIdle()

    viewModel.onPromptLaunched(BiometricPromptRequest.UNLOCK)
    viewModel.onBiometricResult(BiometricAuthResult.Error(7, "Too many attempts"))
    advanceUntilIdle()

    assertEquals("Too many attempts", viewModel.uiState.value.errorMessage)
    assertNull(viewModel.uiState.value.pendingPrompt)

    protector.authRequired = true
    viewModel.requestUnlock()
    viewModel.onPromptLaunched(BiometricPromptRequest.UNLOCK)
    viewModel.onBiometricResult(BiometricAuthResult.Succeeded)
    advanceUntilIdle()

    assertEquals("Authentication expired. Tap Unlock to try again.", viewModel.uiState.value.errorMessage)
  }

  @Test
  fun recoversFromKeyInvalidatedViaStartFresh() = runTest(testDispatcher) {
    val storage = InMemoryVaultStorage()
    val protector = InMemoryDekProtector()
    val session = SessionManager(clock = { 1_000L })
    val repo = VaultRepository(storage, protector, session, backgroundScope, nowMs = { 500L }, ioDispatcher = testDispatcher)
    val viewModel = VaultGateViewModel(
      vaultRepository = repo,
      isDeviceSecureCheck = { true },
      ensureKeystoreKey = protector::ensureKey,
      ioDispatcher = testDispatcher,
    )

    repo.initialize()
    repo.createNewVault()
    repo.lockVault()
    protector.invalidated = true
    repo.unlockVault()
    advanceUntilIdle()

    assertEquals(VaultState.KeyInvalidated, viewModel.uiState.value.vaultState)

    viewModel.requestStartFresh()
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.showResetConfirmDialog)

    viewModel.confirmStartFresh()
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.showResetConfirmDialog)
    assertEquals(BiometricPromptRequest.CREATE, viewModel.uiState.value.pendingPrompt)

    viewModel.onPromptLaunched(BiometricPromptRequest.CREATE)
    viewModel.onBiometricResult(BiometricAuthResult.Succeeded)
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.vaultState is VaultState.Unlocked)
  }
}
