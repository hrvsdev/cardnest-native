package app.cardnest.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle

sealed interface BiometricAuthResult {
  data object Succeeded : BiometricAuthResult
  data object Cancelled : BiometricAuthResult
  data class Error(val errorCode: Int, val message: String) : BiometricAuthResult
}

class BiometricPromptController(private val activity: FragmentActivity, private val onResult: (BiometricAuthResult) -> Unit) {
  companion object {
    private const val ALLOWED_AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
  }

  private val biometricPrompt = BiometricPrompt(
    activity,
    ContextCompat.getMainExecutor(activity),
    object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
        onResult(BiometricAuthResult.Succeeded)
      }

      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
        val outcome = when (errorCode) {
          BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON -> BiometricAuthResult.Cancelled
          else -> BiometricAuthResult.Error(errorCode, errString.toString())
        }

        onResult(outcome)
      }
    },
  )

  fun authenticate(title: String, subtitle: String): Boolean {
    val canShow = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
      !activity.isFinishing &&
      !activity.isDestroyed &&
      !activity.supportFragmentManager.isStateSaved

    if (!canShow) {
      return false
    }

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
      .build()

    biometricPrompt.authenticate(promptInfo)
    return true
  }
}
