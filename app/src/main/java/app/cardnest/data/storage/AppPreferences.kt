package app.cardnest.data.storage

import app.cardnest.security.AutoLockGrace
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val displayName: String) {
  SYSTEM("System"),
  DARK("Dark"),
  LIGHT("Light"),
}

@Serializable
enum class ClipboardClearTimeout(val durationMs: Long, val displayName: String) {
  OFF(0L, "Off"),
  THIRTY_SECONDS(30_000L, "30 seconds"),
  ONE_MINUTE(60_000L, "1 minute"),
  TWO_MINUTES(120_000L, "2 minutes"),
}

@Serializable
data class AppPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val useDynamicColor: Boolean = true,
  val maskCardNumbersOnHome: Boolean = true,
  val autoLockGrace: AutoLockGrace = AutoLockGrace.ONE_MINUTE,
  val flagSecureEnabled: Boolean = true,
  val clipboardClearTimeout: ClipboardClearTimeout = ClipboardClearTimeout.ONE_MINUTE,
  val lastBackupAt: Long? = null,
)
