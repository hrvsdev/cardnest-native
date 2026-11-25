package app.cardnest.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {
  @Test
  fun unlocksExposesDekAndClearsOnLock() {
    val session = SessionManager(clock = { 1_000L })
    val dek = VaultCrypto.generateDek()

    assertFalse(session.isUnlocked.value)
    assertNull(session.withDekOrNull { it.copyOf() })

    session.unlock(dek)

    assertTrue(session.isUnlocked.value)
    assertArrayEquals(dek, session.withDekOrNull { it.copyOf() })

    session.lock()

    assertFalse(session.isUnlocked.value)
    assertNull(session.withDekOrNull { it.copyOf() })
  }

  @Test
  fun enforcesAutoLockGracePeriodAndScreenOff() {
    var now = 1_000L
    val session = SessionManager(clock = { now })
    val dek = VaultCrypto.generateDek()

    session.unlock(dek)
    session.onAppBackgrounded()
    now += 30_000L
    session.onAppForegrounded(AutoLockGrace.ONE_MINUTE)

    assertTrue(session.isUnlocked.value)

    session.onAppBackgrounded()
    now += 60_000L
    session.onAppForegrounded(AutoLockGrace.ONE_MINUTE)

    assertFalse(session.isUnlocked.value)

    session.unlock(dek)
    session.onScreenOff()

    assertFalse(session.isUnlocked.value)
  }

  @Test
  fun locksImmediatelyWhenGraceIsImmediate() {
    var now = 1_000L
    val session = SessionManager(clock = { now })
    session.unlock(VaultCrypto.generateDek())

    session.onAppBackgrounded()
    now += 100L
    session.onAppForegrounded(AutoLockGrace.IMMEDIATE)

    assertFalse(session.isUnlocked.value)
  }
}
