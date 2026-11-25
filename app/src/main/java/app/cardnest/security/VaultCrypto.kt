package app.cardnest.security

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedPayload(
  val iv: ByteArray,
  val ciphertext: ByteArray,
) {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is EncryptedPayload) return false
    return iv.contentEquals(other.iv) && ciphertext.contentEquals(other.ciphertext)
  }

  override fun hashCode(): Int = 31 * iv.contentHashCode() + ciphertext.contentHashCode()
}

object VaultCrypto {
  const val KEY_SIZE_BYTES = 32
  const val IV_SIZE_BYTES = 12
  const val AUTH_TAG_BITS = 128

  private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
  private const val KEY_ALGORITHM = "AES"

  private val secureRandom = SecureRandom()

  fun generateDek(): ByteArray = generateRandomBytes(KEY_SIZE_BYTES)

  fun generateRandomBytes(size: Int): ByteArray = ByteArray(size).also(secureRandom::nextBytes)

  fun encrypt(plaintext: ByteArray, key: ByteArray, aad: ByteArray? = null): EncryptedPayload {
    require(key.size == KEY_SIZE_BYTES) { "Expected $KEY_SIZE_BYTES-byte AES-256 key" }

    val iv = generateRandomBytes(IV_SIZE_BYTES)
    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
    val keySpec = SecretKeySpec(key, KEY_ALGORITHM)
    val gcmSpec = GCMParameterSpec(AUTH_TAG_BITS, iv)

    cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)

    if (aad != null && aad.isNotEmpty()) {
      cipher.updateAAD(aad)
    }

    val ciphertext = cipher.doFinal(plaintext)

    return EncryptedPayload(
      iv = iv,
      ciphertext = ciphertext,
    )
  }

  fun decrypt(iv: ByteArray, ciphertext: ByteArray, key: ByteArray, aad: ByteArray? = null): ByteArray {
    require(key.size == KEY_SIZE_BYTES) { "Expected $KEY_SIZE_BYTES-byte AES-256 key" }
    require(iv.size == IV_SIZE_BYTES) { "Expected $IV_SIZE_BYTES-byte GCM IV" }

    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
    val keySpec = SecretKeySpec(key, KEY_ALGORITHM)
    val gcmSpec = GCMParameterSpec(AUTH_TAG_BITS, iv)

    cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)

    if (aad != null && aad.isNotEmpty()) {
      cipher.updateAAD(aad)
    }

    return cipher.doFinal(ciphertext)
  }

  fun wipe(bytes: ByteArray?) {
    bytes?.fill(0)
  }

  fun wipe(chars: CharArray?) {
    chars?.fill('\u0000')
  }
}
