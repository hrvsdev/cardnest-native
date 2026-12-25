package app.cardnest

import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.cardnest.data.repository.VaultState
import app.cardnest.data.storage.ThemeMode
import app.cardnest.ui.motion.TouchBoost
import app.cardnest.ui.screens.lock.VaultGateHost
import app.cardnest.ui.screens.lock.VaultGateViewModel
import app.cardnest.ui.screens.showcase.CardShowcaseScreen
import app.cardnest.ui.theme.CardNestTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
  private val container by lazy { (application as CardNestApp).container }

  private val touchBoost by lazy { TouchBoost(this) }

  private val vaultGateViewModel: VaultGateViewModel by viewModels {
    VaultGateViewModel.factory(
      vaultRepository = container.vaultRepository,
      isDeviceSecureCheck = container.keystoreManager::isDeviceSecure,
      ensureKeystoreKey = container.keystoreManager::ensureKey,
      appBackgroundedEvents = container.sessionLifecycleCoordinator.appBackgroundedEvents,
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = installSplashScreen()
    super.onCreate(savedInstanceState)

    splashScreen.setKeepOnScreenCondition {
      container.vaultRepository.vaultState.value is VaultState.Loading
    }

    applyFlagSecure(container.preferencesRepository.preferences.value.flagSecureEnabled)
    enableEdgeToEdge()
    requestFastestRefreshRate()
    lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { touchBoost.keepReady() } }

    setContent {
      val preferences by container.preferencesRepository.preferences.collectAsStateWithLifecycle()
      val isSystemDark = isSystemInDarkTheme()

      val darkTheme = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
      }

      LaunchedEffect(preferences.flagSecureEnabled) {
        applyFlagSecure(preferences.flagSecureEnabled)
      }

      LaunchedEffect(darkTheme) {
        val style = if (darkTheme) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }

        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
      }

      CardNestTheme(darkTheme = darkTheme, dynamicColor = preferences.useDynamicColor) {
        if (BuildConfig.STUDIO_ONLY) {
          // Temporary design-lab bypass for visual ADB iteration on Increment 6
          CardShowcaseScreen(onLockNow = {})
        } else {
          VaultGateHost(activity = this, viewModel = vaultGateViewModel) { _, onLockNow ->
            CardShowcaseScreen(onLockNow = onLockNow)
          }
        }
      }
    }
  }

  override fun dispatchTouchEvent(event: MotionEvent): Boolean {
    touchBoost.onTouch(event)
    return super.dispatchTouchEvent(event)
  }

  // Left alone, the system runs the app at 90 Hz even on a 120 Hz screen.
  private fun requestFastestRefreshRate() {
    val screen = display ?: return
    val current = screen.mode
    val fastest = screen.supportedModes
      .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
      .maxByOrNull { it.refreshRate }
      ?: return
    window.attributes = window.attributes.apply { preferredDisplayModeId = fastest.modeId }
  }

  private fun applyFlagSecure(enabled: Boolean) {
    if (enabled && !BuildConfig.STUDIO_ONLY) {
      window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
      window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
  }
}
