package app.cardnest.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import app.cardnest.data.repository.PreferencesRepository
import app.cardnest.data.repository.VaultRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AppSessionLifecycleCoordinator(private val context: Context, private val sessionManager: SessionManager, private val vaultRepository: VaultRepository, private val preferencesRepository: PreferencesRepository, private val scope: CoroutineScope) : DefaultLifecycleObserver {
  private val receiverLock = Any()
  private val jobLock = Any()
  private var isScreenOffReceiverRegistered = false
  private var backgroundLockJob: Job? = null

  private val _appBackgroundedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val appBackgroundedEvents: SharedFlow<Unit> = _appBackgroundedEvents.asSharedFlow()

  private val screenOffReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
      if (intent.action == Intent.ACTION_SCREEN_OFF) {
        cancelBackgroundLockJob()
        vaultRepository.lockVault()
      }
    }
  }

  init {
    scope.launch {
      sessionManager.isUnlocked.collect { unlocked ->
        if (unlocked) {
          registerScreenOffReceiver()
        } else {
          cancelBackgroundLockJob()
          unregisterScreenOffReceiver()
        }
      }
    }
  }

  fun attach() {
    ProcessLifecycleOwner.get().lifecycle.addObserver(this)
  }

  override fun onStop(owner: LifecycleOwner) {
    _appBackgroundedEvents.tryEmit(Unit)

    val powerManager = context.getSystemService(PowerManager::class.java)
    val isScreenOn = powerManager?.isInteractive != false
    val grace = preferencesRepository.preferences.value.autoLockGrace

    when {
      !isScreenOn -> {
        cancelBackgroundLockJob()
        vaultRepository.lockVault()
      }
      grace == AutoLockGrace.IMMEDIATE -> {
        cancelBackgroundLockJob()
        vaultRepository.lockVault()
      }
      else -> {
        if (sessionManager.isUnlocked.value) {
          sessionManager.onAppBackgrounded()
          scheduleBackgroundLock(grace.durationMs)
        }
      }
    }
  }

  override fun onStart(owner: LifecycleOwner) {
    cancelBackgroundLockJob()

    val grace = preferencesRepository.preferences.value.autoLockGrace
    val didLock = sessionManager.onAppForegrounded(grace)

    if (didLock) {
      vaultRepository.lockVault()
    }
  }

  private fun scheduleBackgroundLock(durationMs: Long) {
    synchronized(jobLock) {
      backgroundLockJob?.cancel()
      backgroundLockJob = scope.launch {
        delay(durationMs)
        vaultRepository.lockVault()
      }
    }
  }

  private fun cancelBackgroundLockJob() {
    synchronized(jobLock) {
      backgroundLockJob?.cancel()
      backgroundLockJob = null
    }
  }

  private fun registerScreenOffReceiver() {
    synchronized(receiverLock) {
      if (isScreenOffReceiverRegistered) {
        return
      }

      context.registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF), Context.RECEIVER_NOT_EXPORTED)
      isScreenOffReceiverRegistered = true
    }
  }

  private fun unregisterScreenOffReceiver() {
    synchronized(receiverLock) {
      if (!isScreenOffReceiverRegistered) {
        return
      }

      runCatching {
        context.unregisterReceiver(screenOffReceiver)
      }

      isScreenOffReceiverRegistered = false
    }
  }
}
