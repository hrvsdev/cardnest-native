package app.cardnest.data.repository

import app.cardnest.data.storage.AppPreferences
import app.cardnest.data.storage.AppPreferencesSerializer
import app.cardnest.data.storage.ClipboardClearTimeout
import app.cardnest.data.storage.PreferencesStorage
import app.cardnest.data.storage.ThemeMode
import app.cardnest.security.AutoLockGrace
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakePreferencesStorage : PreferencesStorage {
  private val state = MutableStateFlow(AppPreferences())
  override val data: Flow<AppPreferences> = state

  override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
    state.value = transform(state.value)
  }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesRepositoryTest {
  @Test
  fun exposesSafeDefaultsAndUpdatesReactively() = runTest {
    val storage = FakePreferencesStorage()
    val repo = PreferencesRepository(storage, backgroundScope)
    runCurrent()

    val defaults = repo.preferences.value
    assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
    assertTrue(defaults.useDynamicColor)
    assertTrue(defaults.maskCardNumbersOnHome)
    assertEquals(AutoLockGrace.ONE_MINUTE, defaults.autoLockGrace)
    assertTrue(defaults.flagSecureEnabled)
    assertEquals(ClipboardClearTimeout.ONE_MINUTE, defaults.clipboardClearTimeout)
    assertNull(defaults.lastBackupAt)

    repo.setThemeMode(ThemeMode.DARK)
    repo.setUseDynamicColor(false)
    repo.setMaskCardNumbersOnHome(false)
    repo.setAutoLockGrace(AutoLockGrace.THIRTY_SECONDS)
    repo.setFlagSecureEnabled(false)
    repo.setClipboardClearTimeout(ClipboardClearTimeout.TWO_MINUTES)
    repo.recordBackupTimestamp(1_760_000_000_000L)
    runCurrent()

    val updated = repo.preferences.value
    assertEquals(ThemeMode.DARK, updated.themeMode)
    assertFalse(updated.useDynamicColor)
    assertFalse(updated.maskCardNumbersOnHome)
    assertEquals(AutoLockGrace.THIRTY_SECONDS, updated.autoLockGrace)
    assertFalse(updated.flagSecureEnabled)
    assertEquals(ClipboardClearTimeout.TWO_MINUTES, updated.clipboardClearTimeout)
    assertEquals(1_760_000_000_000L, updated.lastBackupAt)
  }

  @Test
  fun serializerRoundTripsAndRecoversFromCorruptedInput() = runTest {
    val original = AppPreferences(
      themeMode = ThemeMode.LIGHT,
      useDynamicColor = false,
      maskCardNumbersOnHome = false,
      autoLockGrace = AutoLockGrace.FIVE_MINUTES,
      flagSecureEnabled = true,
      clipboardClearTimeout = ClipboardClearTimeout.OFF,
      lastBackupAt = 123_456L,
    )

    val output = ByteArrayOutputStream()
    AppPreferencesSerializer.writeTo(original, output)

    val decoded = AppPreferencesSerializer.readFrom(ByteArrayInputStream(output.toByteArray()))
    assertEquals(original, decoded)

    val fallback = AppPreferencesSerializer.readFrom(ByteArrayInputStream("{broken json".toByteArray()))
    assertEquals(AppPreferences(), fallback)
  }
}
