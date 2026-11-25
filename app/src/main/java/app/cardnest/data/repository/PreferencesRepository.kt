package app.cardnest.data.repository

import app.cardnest.data.storage.AppPreferences
import app.cardnest.data.storage.ClipboardClearTimeout
import app.cardnest.data.storage.PreferencesStorage
import app.cardnest.data.storage.ThemeMode
import app.cardnest.security.AutoLockGrace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class PreferencesRepository(private val storage: PreferencesStorage, scope: CoroutineScope) {
  val preferences: StateFlow<AppPreferences> = storage.data.stateIn(
    scope = scope,
    started = SharingStarted.Eagerly,
    initialValue = AppPreferences(),
  )

  suspend fun setThemeMode(themeMode: ThemeMode) {
    storage.update { it.copy(themeMode = themeMode) }
  }

  suspend fun setUseDynamicColor(enabled: Boolean) {
    storage.update { it.copy(useDynamicColor = enabled) }
  }

  suspend fun setMaskCardNumbersOnHome(enabled: Boolean) {
    storage.update { it.copy(maskCardNumbersOnHome = enabled) }
  }

  suspend fun setAutoLockGrace(grace: AutoLockGrace) {
    storage.update { it.copy(autoLockGrace = grace) }
  }

  suspend fun setFlagSecureEnabled(enabled: Boolean) {
    storage.update { it.copy(flagSecureEnabled = enabled) }
  }

  suspend fun setClipboardClearTimeout(timeout: ClipboardClearTimeout) {
    storage.update { it.copy(clipboardClearTimeout = timeout) }
  }

  suspend fun recordBackupTimestamp(timestampMs: Long) {
    storage.update { it.copy(lastBackupAt = timestampMs) }
  }
}
