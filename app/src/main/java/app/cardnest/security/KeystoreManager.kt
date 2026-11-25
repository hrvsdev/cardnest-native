package app.cardnest.security

import android.app.KeyguardManager
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.UserNotAuthenticatedException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

sealed interface KeystoreResult<out T> {
  data class Success<T>(val value: T) : KeystoreResult<T>
  data object AuthRequired : KeystoreResult<Nothing>
  data object KeyInvalidated : KeystoreResult<Nothing>
  data object KeyMissing : KeystoreResult<Nothing>
  data class Error(val cause: Throwable) : KeystoreResult<Nothing>
}

class KeystoreManager(private val context: Context) {
  companion object {
    const val KEY_ALIAS = "cardnest_vault_kek_v2"
    const val LEGACY_V1_KEY_ALIAS = "CardNestKey"

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val AUTH_VALIDITY_SECONDS = 10
  }

  fun isDeviceSecure(): Boolean {
    val keyguard = context.getSystemService(KeyguardManager::class.java)
    return keyguard?.isDeviceSecure == true
  }

  fun hasKey(): Boolean = loadKeyStore().containsAlias(KEY_ALIAS)

  fun ensureKey(): KeystoreResult<Unit> = runKeystoreOp {
    if (!hasKey()) {
      generateKey()
    }
  }

  fun recreateKey(): KeystoreResult<Unit> = runKeystoreOp {
    deleteKey()
    generateKey()
  }

  fun wrapDek(dek: ByteArray): KeystoreResult<EncryptedPayload> = runKeystoreOp {
    val key = getSecretKey() ?: return KeystoreResult.KeyMissing
    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key)

    val ciphertext = cipher.doFinal(dek)

    EncryptedPayload(
      iv = cipher.iv,
      ciphertext = ciphertext,
    )
  }

  fun unwrapDek(wrapped: EncryptedPayload): KeystoreResult<ByteArray> = runKeystoreOp {
    val key = getSecretKey() ?: return KeystoreResult.KeyMissing
    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
    val spec = GCMParameterSpec(VaultCrypto.AUTH_TAG_BITS, wrapped.iv)
    cipher.init(Cipher.DECRYPT_MODE, key, spec)

    cipher.doFinal(wrapped.ciphertext)
  }

  fun deleteKey() {
    val keyStore = loadKeyStore()

    if (keyStore.containsAlias(KEY_ALIAS)) {
      keyStore.deleteEntry(KEY_ALIAS)
    }
  }

  fun deleteLegacyV1Key() {
    val keyStore = loadKeyStore()

    if (keyStore.containsAlias(LEGACY_V1_KEY_ALIAS)) {
      keyStore.deleteEntry(LEGACY_V1_KEY_ALIAS)
    }
  }

  private fun generateKey() {
    val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .setUserAuthenticationRequired(true)
      .setUserAuthenticationParameters(AUTH_VALIDITY_SECONDS, KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL)
      .setInvalidatedByBiometricEnrollment(false)
      .build()

    keyGenerator.init(spec)
    keyGenerator.generateKey()
  }

  private fun getSecretKey(): SecretKey? {
    val keyStore = loadKeyStore()
    return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
  }

  private fun loadKeyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
    load(null)
  }

  private inline fun <T> runKeystoreOp(block: () -> T): KeystoreResult<T> = try {
    KeystoreResult.Success(block())
  } catch (_: KeyPermanentlyInvalidatedException) {
    KeystoreResult.KeyInvalidated
  } catch (_: UserNotAuthenticatedException) {
    KeystoreResult.AuthRequired
  } catch (e: Throwable) {
    KeystoreResult.Error(e)
  }
}
