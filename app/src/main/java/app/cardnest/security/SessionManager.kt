package app.cardnest.security

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AutoLockGrace(val durationMs: Long, val displayName: String) {
  IMMEDIATE(0L, "Immediate"),
  THIRTY_SECONDS(30_000L, "30 seconds"),
  ONE_MINUTE(60_000L, "1 minute"),
  FIVE_MINUTES(300_000L, "5 minutes"),
}

class SessionManager(private val clock: () -> Long = SystemClock::elapsedRealtime) {
  private val lock = Any()
  private var dek: ByteArray? = null
  private var backgroundedAtMs: Long? = null

  private val _isUnlocked = MutableStateFlow(false)
  val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

  fun unlock(newDek: ByteArray) {
    require(newDek.size == VaultCrypto.KEY_SIZE_BYTES) { "Expected ${VaultCrypto.KEY_SIZE_BYTES}-byte DEK" }

    synchronized(lock) {
      VaultCrypto.wipe(dek)
      dek = newDek.copyOf()
      backgroundedAtMs = null
      _isUnlocked.value = true
    }
  }

  fun <T> withDekOrNull(block: (ByteArray) -> T): T? = synchronized(lock) {
    val activeDek = dek ?: return null
    block(activeDek)
  }

  fun onAppBackgrounded() {
    synchronized(lock) {
      if (dek != null && backgroundedAtMs == null) {
        backgroundedAtMs = clock()
      }
    }
  }

  fun onAppForegrounded(grace: AutoLockGrace): Boolean {
    val shouldLock = synchronized(lock) {
      val bgTime = backgroundedAtMs
      backgroundedAtMs = null

      if (dek == null || bgTime == null) {
        false
      } else {
        grace == AutoLockGrace.IMMEDIATE || (clock() - bgTime) >= grace.durationMs
      }
    }

    if (shouldLock) {
      lock()
    }

    return shouldLock
  }

  fun onScreenOff() {
    lock()
  }

  fun lock() {
    synchronized(lock) {
      VaultCrypto.wipe(dek)
      dek = null
      backgroundedAtMs = null
      _isUnlocked.value = false
    }
  }
}
