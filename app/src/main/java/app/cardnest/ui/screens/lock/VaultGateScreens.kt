package app.cardnest.ui.screens.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.cardnest.R

@Composable
internal fun DeviceSecurityGateScreen(onOpenSecuritySettings: () -> Unit) {
  GateScreenScaffold(R.drawable.ic_shield_alert, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, stringResource(R.string.device_security_title), stringResource(R.string.device_security_subtitle), null, null) {
    Button(onOpenSecuritySettings, Modifier.fillMaxWidth().height(56.dp), shape = CircleShape) {
      Text(
        text = stringResource(R.string.device_security_cta),
        style = MaterialTheme.typography.titleMedium,
      )
    }
  }
}

@Composable
internal fun WelcomeScreen(isBusy: Boolean, errorMessage: String?, infoBannerMessage: String?, onCreateVault: () -> Unit, onImportBackup: () -> Unit) {
  GateScreenScaffold(R.drawable.ic_vault_card, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, stringResource(R.string.app_name), stringResource(R.string.welcome_subtitle), errorMessage, infoBannerMessage) {
    Button(onCreateVault, Modifier.fillMaxWidth().height(56.dp), enabled = !isBusy, shape = CircleShape) {
      if (isBusy) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Text(
          text = stringResource(R.string.welcome_create_vault),
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }

    Spacer(Modifier.height(12.dp))

    FilledTonalButton(onImportBackup, Modifier.fillMaxWidth().height(56.dp), enabled = !isBusy, shape = CircleShape) {
      Text(
        text = stringResource(R.string.welcome_import_backup),
        style = MaterialTheme.typography.titleMedium,
      )
    }
  }
}

@Composable
internal fun LockScreen(isBusy: Boolean, errorMessage: String?, onUnlock: () -> Unit) {
  GateScreenScaffold(R.drawable.ic_lock, MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface, stringResource(R.string.lock_title), stringResource(R.string.lock_subtitle), errorMessage, null) {
    Button(onUnlock, Modifier.fillMaxWidth().height(56.dp), enabled = !isBusy, shape = CircleShape) {
      if (isBusy) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            painter = painterResource(R.drawable.ic_fingerprint),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )

          Spacer(Modifier.width(10.dp))

          Text(
            text = stringResource(R.string.lock_unlock_cta),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}

@Composable
internal fun KeyInvalidatedScreen(isBusy: Boolean, errorMessage: String?, infoBannerMessage: String?, onImportBackup: () -> Unit, onStartFresh: () -> Unit) {
  GateScreenScaffold(R.drawable.ic_shield_alert, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, stringResource(R.string.key_invalidated_title), stringResource(R.string.key_invalidated_subtitle), errorMessage, infoBannerMessage) {
    Button(onImportBackup, Modifier.fillMaxWidth().height(56.dp), enabled = !isBusy, shape = CircleShape) {
      Text(
        text = stringResource(R.string.welcome_import_backup),
        style = MaterialTheme.typography.titleMedium,
      )
    }

    Spacer(Modifier.height(12.dp))

    OutlinedButton(onStartFresh, Modifier.fillMaxWidth().height(56.dp), enabled = !isBusy, shape = CircleShape, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
      Text(
        text = stringResource(R.string.key_invalidated_start_fresh),
        style = MaterialTheme.typography.titleMedium,
      )
    }
  }
}

@Composable
private fun GateScreenScaffold(iconRes: Int, iconContainerColor: Color, iconTint: Color, title: String, subtitle: String, errorMessage: String?, infoBannerMessage: String?, actions: @Composable () -> Unit) {
  Scaffold(Modifier.fillMaxSize()) { innerPadding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(innerPadding)) {
      Column(Modifier.fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 32.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))

        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
          Box(Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(iconContainerColor), Alignment.Center) {
            Icon(
              painter = painterResource(iconRes),
              contentDescription = null,
              tint = iconTint,
              modifier = Modifier.size(32.dp),
            )
          }

          Spacer(Modifier.height(28.dp))

          Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(12.dp))

          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(20.dp))

            Text(
              text = errorMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
            )
          }

          if (!infoBannerMessage.isNullOrBlank()) {
            Spacer(Modifier.height(16.dp))

            Text(
              text = infoBannerMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
            )
          }
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
          actions()
        }
      }
    }
  }
}

@Composable
fun UnlockedWalletPlaceholder(cardCount: Int, onLockNow: () -> Unit) {
  Scaffold(Modifier.fillMaxSize()) { innerPadding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(innerPadding)) {
      Column(Modifier.fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 32.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))

        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
          Box(Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.primaryContainer), Alignment.Center) {
            Icon(
              painter = painterResource(R.drawable.ic_vault_card),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(32.dp),
            )
          }

          Spacer(Modifier.height(24.dp))

          Text(
            text = stringResource(R.string.wallet_unlocked_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Spacer(Modifier.height(8.dp))

          Text(
            text = pluralStringResource(R.plurals.wallet_unlocked_subtitle, cardCount, cardCount),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        FilledTonalButton(onLockNow, Modifier.fillMaxWidth().height(56.dp), shape = CircleShape) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              painter = painterResource(R.drawable.ic_lock),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )

            Spacer(Modifier.width(8.dp))

            Text(
              text = stringResource(R.string.lock_now_cta),
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }
    }
  }
}
