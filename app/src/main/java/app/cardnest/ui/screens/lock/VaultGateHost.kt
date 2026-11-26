package app.cardnest.ui.screens.lock

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import app.cardnest.R
import app.cardnest.data.repository.VaultState
import app.cardnest.security.BiometricPromptController

private enum class GateDestination {
  LOADING,
  DEVICE_SECURITY,
  WELCOME,
  LOCKED,
  KEY_INVALIDATED,
  UNLOCKED,
}

@Composable
fun VaultGateHost(activity: FragmentActivity, viewModel: VaultGateViewModel, unlockedContent: @Composable (cardCount: Int, onLockNow: () -> Unit) -> Unit) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  val biometricController = remember(activity, viewModel) {
    BiometricPromptController(activity, viewModel::onBiometricResult)
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshDeviceSecurity()
      }
    }

    lifecycleOwner.lifecycle.addObserver(observer)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val unlockTitle = stringResource(R.string.biometric_unlock_title)
  val unlockSubtitle = stringResource(R.string.biometric_unlock_subtitle)
  val setupTitle = stringResource(R.string.biometric_setup_title)
  val setupSubtitle = stringResource(R.string.biometric_setup_subtitle)

  val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
  val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

  LaunchedEffect(uiState.pendingPrompt, isResumed) {
    val request = uiState.pendingPrompt ?: return@LaunchedEffect

    if (!isResumed) {
      return@LaunchedEffect
    }

    val (title, subtitle) = when (request) {
      BiometricPromptRequest.UNLOCK -> unlockTitle to unlockSubtitle
      BiometricPromptRequest.CREATE -> setupTitle to setupSubtitle
    }

    if (biometricController.authenticate(title, subtitle)) {
      viewModel.onPromptLaunched(request)
    }
  }

  val destination = when {
    uiState.vaultState is VaultState.Loading -> GateDestination.LOADING
    !uiState.isDeviceSecure -> GateDestination.DEVICE_SECURITY
    uiState.vaultState is VaultState.Uninitialized -> GateDestination.WELCOME
    uiState.vaultState is VaultState.Locked -> GateDestination.LOCKED
    uiState.vaultState is VaultState.KeyInvalidated -> GateDestination.KEY_INVALIDATED
    else -> GateDestination.UNLOCKED
  }

  val isInteracting = uiState.isBusy || uiState.isPromptActive

  val transitionSpec: AnimatedContentTransitionScope<GateDestination>.() -> ContentTransform = {
    if (targetState == GateDestination.LOCKED || targetState == GateDestination.DEVICE_SECURITY) {
      EnterTransition.None togetherWith ExitTransition.None
    } else {
      fadeIn() togetherWith fadeOut()
    }
  }

  AnimatedContent(destination, transitionSpec = transitionSpec, label = "vaultGateTransition") { current ->
    when (current) {
      GateDestination.LOADING -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
      GateDestination.DEVICE_SECURITY -> DeviceSecurityGateScreen(
        onOpenSecuritySettings = { openSecuritySettings(activity) },
      )
      GateDestination.WELCOME -> WelcomeScreen(
        isBusy = isInteracting,
        errorMessage = uiState.errorMessage,
        infoBannerMessage = uiState.infoBannerMessage,
        onCreateVault = viewModel::requestCreateVault,
        onImportBackup = viewModel::onImportBackupRequested,
      )
      GateDestination.LOCKED -> LockScreen(
        isBusy = isInteracting,
        errorMessage = uiState.errorMessage,
        onUnlock = viewModel::requestUnlock,
      )
      GateDestination.KEY_INVALIDATED -> KeyInvalidatedScreen(
        isBusy = isInteracting,
        errorMessage = uiState.errorMessage,
        infoBannerMessage = uiState.infoBannerMessage,
        onImportBackup = viewModel::onImportBackupRequested,
        onStartFresh = viewModel::requestStartFresh,
      )
      GateDestination.UNLOCKED -> {
        val cardCount = (uiState.vaultState as? VaultState.Unlocked)?.cards?.size ?: 0
        unlockedContent(cardCount, viewModel::lockNow)
      }
    }
  }

  if (uiState.showResetConfirmDialog) {
    ResetVaultConfirmDialog(
      onConfirm = viewModel::confirmStartFresh,
      onDismiss = viewModel::dismissStartFreshDialog,
    )
  }
}

private fun openSecuritySettings(activity: FragmentActivity) {
  val opened = runCatching {
    activity.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
  }.isSuccess

  if (!opened) {
    runCatching {
      activity.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
  }
}

@Composable
private fun ResetVaultConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(text = stringResource(R.string.reset_vault_dialog_title))
    },
    text = {
      Text(text = stringResource(R.string.reset_vault_dialog_body))
    },
    confirmButton = {
      TextButton(onConfirm) {
        Text(
          text = stringResource(R.string.reset_vault_confirm),
          color = MaterialTheme.colorScheme.error,
        )
      }
    },
    dismissButton = {
      TextButton(onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}
