package app.cardnest.security

import javax.crypto.AEADBadTagException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultCryptoTest {
  @Test
  fun encryptsAndDecryptsWithUniqueRandomIvs() {
    val key = VaultCrypto.generateDek()
    val plaintext = "sensitive card vault payload".toByteArray()
    val aad = "header-v1".toByteArray()

    val first = VaultCrypto.encrypt(plaintext, key, aad)
    val second = VaultCrypto.encrypt(plaintext, key, aad)

    assertFalse(first.iv.contentEquals(second.iv))
    assertFalse(first.ciphertext.contentEquals(second.ciphertext))

    val decrypted = VaultCrypto.decrypt(first.iv, first.ciphertext, key, aad)
    assertArrayEquals(plaintext, decrypted)
  }

  @Test(expected = AEADBadTagException::class)
  fun failsWhenAadIsTampered() {
    val key = VaultCrypto.generateDek()
    val payload = VaultCrypto.encrypt("secret".toByteArray(), key, "aad-1".toByteArray())

    VaultCrypto.decrypt(payload.iv, payload.ciphertext, key, "aad-2".toByteArray())
  }

  @Test(expected = AEADBadTagException::class)
  fun failsWithWrongKey() {
    val keyA = VaultCrypto.generateDek()
    val keyB = VaultCrypto.generateDek()
    val payload = VaultCrypto.encrypt("secret".toByteArray(), keyA)

    VaultCrypto.decrypt(payload.iv, payload.ciphertext, keyB)
  }

  @Test
  fun wipesSensitiveBuffers() {
    val bytes = byteArrayOf(1, 2, 3, 4)
    val chars = charArrayOf('a', 'b', 'c')

    VaultCrypto.wipe(bytes)
    VaultCrypto.wipe(chars)

    assertTrue(bytes.all { it == 0.toByte() })
    assertTrue(chars.all { it == '\u0000' })
  }
}
