package app.cardnest.ui.screens.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.cardnest.data.repository.VaultActionResult
import app.cardnest.data.repository.VaultRepository
import app.cardnest.data.repository.VaultState
import app.cardnest.security.BiometricAuthResult
import app.cardnest.security.KeystoreResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BiometricPromptRequest {
  UNLOCK,
  CREATE,
}

data class VaultGateUiState(
  val isDeviceSecure: Boolean = true,
  val vaultState: VaultState = VaultState.Loading,
  val isBusy: Boolean = false,
  val isPromptActive: Boolean = false,
  val pendingPrompt: BiometricPromptRequest? = null,
  val errorMessage: String? = null,
  val showResetConfirmDialog: Boolean = false,
  val infoBannerMessage: String? = null,
)

private data class LocalGateState(
  val isDeviceSecure: Boolean,
  val isBusy: Boolean = false,
  val activePrompt: BiometricPromptRequest? = null,
  val pendingPrompt: BiometricPromptRequest? = null,
  val errorMessage: String? = null,
  val showResetConfirmDialog: Boolean = false,
  val hasAutoPromptedForCurrentLock: Boolean = false,
  val infoBannerMessage: String? = null,
)

class VaultGateViewModel(private val vaultRepository: VaultRepository, private val isDeviceSecureCheck: () -> Boolean, private val ensureKeystoreKey: () -> KeystoreResult<Unit>, appBackgroundedEvents: Flow<Unit> = emptyFlow(), private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) : ViewModel() {
  private val initialDeviceSecure = isDeviceSecureCheck()
  private val localState = MutableStateFlow(LocalGateState(isDeviceSecure = initialDeviceSecure))

  val uiState: StateFlow<VaultGateUiState> = combine(vaultRepository.vaultState, localState, ::buildUiState).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = VaultGateUiState(
      isDeviceSecure = initialDeviceSecure,
      vaultState = vaultRepository.vaultState.value,
    ),
  )

  init {
    viewModelScope.launch {
      vaultRepository.vaultState.collect { state ->
        if (state !is VaultState.Locked) {
          localState.update {
            it.copy(
              hasAutoPromptedForCurrentLock = false,
              errorMessage = if (state is VaultState.Unlocked) null else it.errorMessage,
              infoBannerMessage = if (state is VaultState.Unlocked) null else it.infoBannerMessage,
            )
          }
        }
      }
    }

    viewModelScope.launch {
      appBackgroundedEvents.collect {
        localState.update { current ->
          if (current.activePrompt == null) {
            current.copy(hasAutoPromptedForCurrentLock = false)
          } else {
            current
          }
        }
      }
    }
  }

  fun refreshDeviceSecurity() {
    val secure = isDeviceSecureCheck()

    if (!secure) {
      vaultRepository.lockVault()
    }

    localState.update { it.copy(isDeviceSecure = secure) }
  }

  fun requestUnlock() {
    val current = localState.value

    if (current.isBusy || current.activePrompt != null || current.pendingPrompt != null) {
      return
    }

    localState.update {
      it.copy(
        pendingPrompt = BiometricPromptRequest.UNLOCK,
        errorMessage = null,
      )
    }
  }

  fun requestCreateVault() {
    val current = localState.value

    if (current.isBusy || current.activePrompt != null || current.pendingPrompt != null) {
      return
    }

    viewModelScope.launch {
      localState.update {
        it.copy(
          isBusy = true,
          errorMessage = null,
          infoBannerMessage = null,
        )
      }

      val keyResult = withContext(ioDispatcher) { ensureKeystoreKey() }

      when (keyResult) {
        is KeystoreResult.Success, is KeystoreResult.AuthRequired -> localState.update {
          it.copy(
            isBusy = false,
            pendingPrompt = BiometricPromptRequest.CREATE,
          )
        }
        is KeystoreResult.KeyInvalidated -> localState.update {
          it.copy(
            isBusy = false,
            errorMessage = "Device security key was invalidated. Reset to try again.",
          )
        }
        is KeystoreResult.KeyMissing -> localState.update {
          it.copy(
            isBusy = false,
            errorMessage = "Unable to initialize device security key.",
          )
        }
        is KeystoreResult.Error -> localState.update {
          it.copy(
            isBusy = false,
            errorMessage = "Could not prepare device encryption key.",
          )
        }
      }
    }
  }

  fun onPromptLaunched(request: BiometricPromptRequest) {
    localState.update {
      it.copy(
        pendingPrompt = null,
        activePrompt = request,
        hasAutoPromptedForCurrentLock = if (request == BiometricPromptRequest.UNLOCK) true else it.hasAutoPromptedForCurrentLock,
        errorMessage = null,
      )
    }
  }

  fun onBiometricResult(result: BiometricAuthResult) {
    val active = localState.value.activePrompt
    localState.update { it.copy(activePrompt = null) }

    when (result) {
      is BiometricAuthResult.Succeeded -> when (active) {
        BiometricPromptRequest.CREATE -> completeCreateVault()
        BiometricPromptRequest.UNLOCK -> completeUnlockVault()
        null -> Unit
      }
      is BiometricAuthResult.Cancelled -> localState.update {
        it.copy(
          isBusy = false,
          hasAutoPromptedForCurrentLock = true,
        )
      }
      is BiometricAuthResult.Error -> localState.update {
        it.copy(
          isBusy = false,
          hasAutoPromptedForCurrentLock = true,
          errorMessage = result.message.ifBlank { "Authentication failed. Please try again." },
        )
      }
    }
  }

  fun requestStartFresh() {
    localState.update { it.copy(showResetConfirmDialog = true) }
  }

  fun dismissStartFreshDialog() {
    localState.update { it.copy(showResetConfirmDialog = false) }
  }

  fun confirmStartFresh() {
    viewModelScope.launch {
      localState.update {
        it.copy(
          showResetConfirmDialog = false,
          isBusy = true,
          errorMessage = null,
          infoBannerMessage = null,
        )
      }

      when (vaultRepository.resetVault()) {
        is VaultActionResult.Success -> {
          val keyResult = withContext(ioDispatcher) { ensureKeystoreKey() }

          when (keyResult) {
            is KeystoreResult.Success, is KeystoreResult.AuthRequired -> localState.update {
              it.copy(
                isBusy = false,
                pendingPrompt = BiometricPromptRequest.CREATE,
              )
            }
            else -> localState.update {
              it.copy(
                isBusy = false,
                errorMessage = "Could not prepare a fresh device encryption key.",
              )
            }
          }
        }
        else -> localState.update {
          it.copy(
            isBusy = false,
            errorMessage = "Unable to reset local vault.",
          )
        }
      }
    }
  }

  fun onImportBackupRequested() {
    localState.update { it.copy(infoBannerMessage = "Backup import will be enabled in Feature 5.") }
  }

  fun lockNow() {
    vaultRepository.lockVault()
  }

  private fun buildUiState(vaultState: VaultState, local: LocalGateState): VaultGateUiState {
    val autoUnlockRequest = if (local.isDeviceSecure && vaultState is VaultState.Locked && !local.hasAutoPromptedForCurrentLock && !local.isBusy && local.activePrompt == null && local.pendingPrompt == null) {
      BiometricPromptRequest.UNLOCK
    } else {
      null
    }

    return VaultGateUiState(
      isDeviceSecure = local.isDeviceSecure,
      vaultState = vaultState,
      isBusy = local.isBusy,
      isPromptActive = local.activePrompt != null,
      pendingPrompt = local.pendingPrompt ?: autoUnlockRequest,
      errorMessage = local.errorMessage,
      showResetConfirmDialog = local.showResetConfirmDialog,
      infoBannerMessage = local.infoBannerMessage,
    )
  }

  private fun completeCreateVault() {
    viewModelScope.launch {
      localState.update { it.copy(isBusy = true, errorMessage = null) }

      when (vaultRepository.createNewVault()) {
        is VaultActionResult.Success -> localState.update { it.copy(isBusy = false, errorMessage = null) }
        is VaultActionResult.AuthRequired -> localState.update { it.copy(isBusy = false, errorMessage = "Authentication expired. Please try again.") }
        is VaultActionResult.KeyInvalidated -> localState.update { it.copy(isBusy = false, errorMessage = null) }
        is VaultActionResult.VaultLocked -> localState.update { it.copy(isBusy = false, errorMessage = "Vault locked. Please try again.") }
        is VaultActionResult.Error -> localState.update { it.copy(isBusy = false, errorMessage = "Unable to create encrypted vault. Please try again.") }
      }
    }
  }

  private fun completeUnlockVault() {
    viewModelScope.launch {
      localState.update { it.copy(isBusy = true, errorMessage = null) }

      when (vaultRepository.unlockVault()) {
        is VaultActionResult.Success -> localState.update { it.copy(isBusy = false, errorMessage = null) }
        is VaultActionResult.AuthRequired -> localState.update { it.copy(isBusy = false, errorMessage = "Authentication expired. Tap Unlock to try again.") }
        is VaultActionResult.KeyInvalidated -> localState.update { it.copy(isBusy = false, errorMessage = null) }
        is VaultActionResult.VaultLocked -> localState.update { it.copy(isBusy = false, errorMessage = "Vault locked. Tap Unlock to try again.") }
        is VaultActionResult.Error -> localState.update { it.copy(isBusy = false, errorMessage = "Unable to decrypt local vault.") }
      }
    }
  }

  companion object {
    fun factory(vaultRepository: VaultRepository, isDeviceSecureCheck: () -> Boolean, ensureKeystoreKey: () -> KeystoreResult<Unit>, appBackgroundedEvents: Flow<Unit>): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T = VaultGateViewModel(
        vaultRepository = vaultRepository,
        isDeviceSecureCheck = isDeviceSecureCheck,
        ensureKeystoreKey = ensureKeystoreKey,
        appBackgroundedEvents = appBackgroundedEvents,
      ) as T
    }
  }
}
