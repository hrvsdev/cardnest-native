package app.cardnest

import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import android.view.animation.PathInterpolator
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.cardnest.data.repository.VaultState
import app.cardnest.data.storage.ThemeMode
import app.cardnest.ui.motion.LocalLaunchReveal
import app.cardnest.ui.motion.TouchBoost
import app.cardnest.ui.screens.lock.VaultGateHost
import app.cardnest.ui.screens.lock.VaultGateViewModel
import app.cardnest.ui.screens.showcase.CardShowcaseScreen
import app.cardnest.ui.screens.wallet.WalletLab
import app.cardnest.ui.theme.CardNestTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LAUNCH_REVEAL_EASING = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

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

    val startHiddenForSplash = savedInstanceState == null
    val splashExitTriggered = mutableStateOf(!startHiddenForSplash)

    splashScreen.setKeepOnScreenCondition {
      container.vaultRepository.vaultState.value is VaultState.Loading
    }
    // Take over the splash exit so ColorOS does not hold its ~540ms reveal/fade over the already-ready first frame,
    // and trigger the foreground content arrival at the exact moment the splash begins dissolving.
    splashScreen.setOnExitAnimationListener { splashView ->
      splashExitTriggered.value = true
      val view = splashView.view
      if (!view.isAttachedToWindow) {
        splashView.remove()
        return@setOnExitAnimationListener
      }
      val standardEase = PathInterpolator(0.4f, 0f, 0.2f, 1f)
      runCatching { splashView.iconView }.getOrNull()?.let { icon ->
        icon.animate()
          .scaleX(0.90f)
          .scaleY(0.90f)
          .alpha(0f)
          .setDuration(170L)
          .setInterpolator(standardEase)
          .start()
      }
      view.animate()
        .alpha(0f)
        .setDuration(220L)
        .setInterpolator(standardEase)
        .withEndAction { splashView.remove() }
        .start()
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

      // Runs before any screen's own effect, so a screen that colors its bars differently has the last word.
      DisposableEffect(darkTheme) {
        val style = if (darkTheme) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }

        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
      }

      val launchReveal = remember { Animatable(if (startHiddenForSplash) 0f else 1f) }
      val exitStarted by splashExitTriggered
      LaunchedEffect(exitStarted) {
        if (!exitStarted) {
          // Safety fallback if an OEM or warm launch skips onExitAnimationListener.
          delay(450L)
        }
        if (launchReveal.value < 1f) {
          launchReveal.animateTo(1f, tween(durationMillis = 340, easing = LAUNCH_REVEAL_EASING))
        }
      }

      CompositionLocalProvider(LocalLaunchReveal provides { launchReveal.value }) {
        CardNestTheme(darkTheme = darkTheme, dynamicColor = preferences.useDynamicColor) {
          if (BuildConfig.STUDIO_ONLY) {
            // Temporary design-lab bypass for visual ADB iteration on Increment 6
            WalletLab(studio = { CardShowcaseScreen(onLockNow = {}) })
          } else {
            VaultGateHost(activity = this, viewModel = vaultGateViewModel) { _, onLockNow ->
              CardShowcaseScreen(onLockNow = onLockNow)
            }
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
