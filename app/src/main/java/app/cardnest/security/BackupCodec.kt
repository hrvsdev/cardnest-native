package app.cardnest.security

import app.cardnest.domain.model.VaultSnapshot
import com.lambdapioneer.argon2kt.Argon2Kt
import com.lambdapioneer.argon2kt.Argon2Mode
import com.lambdapioneer.argon2kt.Argon2Version
import java.nio.CharBuffer
import java.nio.charset.StandardCharsets
import java.text.Normalizer
import java.util.Base64
import javax.crypto.AEADBadTagException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun interface KeyDeriver {
  fun deriveKey(password: ByteArray, salt: ByteArray, memoryKiB: Int, iterations: Int, parallelism: Int, outputLength: Int): ByteArray
}

class Argon2KeyDeriver(private val argon2Kt: Argon2Kt = Argon2Kt()) : KeyDeriver {
  override fun deriveKey(password: ByteArray, salt: ByteArray, memoryKiB: Int, iterations: Int, parallelism: Int, outputLength: Int): ByteArray {
    val result = argon2Kt.hash(
      mode = Argon2Mode.ARGON2_ID,
      password = password,
      salt = salt,
      tCostInIterations = iterations,
      mCostInKibibyte = memoryKiB,
      parallelism = parallelism,
      hashLengthInBytes = outputLength,
      version = Argon2Version.V13,
    )

    return result.rawHashAsByteArray()
  }
}

sealed interface BackupDecodeResult {
  data class Success(val snapshot: VaultSnapshot) : BackupDecodeResult
  data object InvalidPassphraseOrCorrupted : BackupDecodeResult
  data class UnsupportedVersion(val foundVersion: Int) : BackupDecodeResult
  data object MalformedFile : BackupDecodeResult
}

@Serializable
private data class BackupKdfParams(
  val algorithm: String,
  val memoryKiB: Int,
  val iterations: Int,
  val parallelism: Int,
  val salt: String,
)

@Serializable
private data class BackupCipherParams(
  val algorithm: String,
  val iv: String,
)

@Serializable
private data class BackupHeader(
  val format: String,
  val version: Int,
  val kdf: BackupKdfParams,
  val cipher: BackupCipherParams,
)

@Serializable
private data class BackupEnvelope(
  val format: String,
  val version: Int,
  val kdf: BackupKdfParams,
  val cipher: BackupCipherParams,
  val payload: String,
)

class BackupCodec(private val keyDeriver: KeyDeriver = Argon2KeyDeriver()) {
  companion object {
    const val FORMAT_ID = "cardnest-vault"
    const val SUPPORTED_FORMAT_VERSION = 1
    const val KDF_ALGORITHM = "argon2id"
    const val CIPHER_ALGORITHM = "AES-256-GCM"

    const val DEFAULT_MEMORY_KIB = 32768
    const val DEFAULT_ITERATIONS = 3
    const val DEFAULT_PARALLELISM = 1
    const val SALT_SIZE_BYTES = 16

    private const val MAX_MEMORY_KIB = 524288
    private const val MAX_ITERATIONS = 32
    private const val MAX_PARALLELISM = 8
  }

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val canonicalAadJson = Json {
    encodeDefaults = true
  }

  suspend fun encode(snapshot: VaultSnapshot, passphrase: CharArray): ByteArray = withContext(Dispatchers.Default) {
    val passwordBytes = normalizeToUtf8Bytes(passphrase)
    val salt = VaultCrypto.generateRandomBytes(SALT_SIZE_BYTES)
    val iv = VaultCrypto.generateRandomBytes(VaultCrypto.IV_SIZE_BYTES)
    var derivedKey: ByteArray? = null
    var plaintextBytes: ByteArray? = null

    try {
      derivedKey = keyDeriver.deriveKey(
        password = passwordBytes,
        salt = salt,
        memoryKiB = DEFAULT_MEMORY_KIB,
        iterations = DEFAULT_ITERATIONS,
        parallelism = DEFAULT_PARALLELISM,
        outputLength = VaultCrypto.KEY_SIZE_BYTES,
      )

      val header = BackupHeader(
        format = FORMAT_ID,
        version = SUPPORTED_FORMAT_VERSION,
        kdf = BackupKdfParams(
          algorithm = KDF_ALGORITHM,
          memoryKiB = DEFAULT_MEMORY_KIB,
          iterations = DEFAULT_ITERATIONS,
          parallelism = DEFAULT_PARALLELISM,
          salt = Base64.getEncoder().encodeToString(salt),
        ),
        cipher = BackupCipherParams(
          algorithm = CIPHER_ALGORITHM,
          iv = Base64.getEncoder().encodeToString(iv),
        ),
      )

      val aad = canonicalAadJson.encodeToString(header).toByteArray(StandardCharsets.UTF_8)
      plaintextBytes = json.encodeToString(snapshot).toByteArray(StandardCharsets.UTF_8)

      val ciphertext = encryptWithExplicitIv(plaintextBytes, derivedKey, iv, aad)

      val envelope = BackupEnvelope(
        format = header.format,
        version = header.version,
        kdf = header.kdf,
        cipher = header.cipher,
        payload = Base64.getEncoder().encodeToString(ciphertext),
      )

      json.encodeToString(envelope).toByteArray(StandardCharsets.UTF_8)
    } finally {
      VaultCrypto.wipe(passwordBytes)
      VaultCrypto.wipe(derivedKey)
      VaultCrypto.wipe(plaintextBytes)
    }
  }

  suspend fun decode(encodedBytes: ByteArray, passphrase: CharArray): BackupDecodeResult = withContext(Dispatchers.Default) {
    val envelope = try {
      json.decodeFromString<BackupEnvelope>(encodedBytes.toString(StandardCharsets.UTF_8))
    } catch (_: Throwable) {
      return@withContext BackupDecodeResult.MalformedFile
    }

    when {
      envelope.format != FORMAT_ID -> return@withContext BackupDecodeResult.MalformedFile
      envelope.version > SUPPORTED_FORMAT_VERSION -> return@withContext BackupDecodeResult.UnsupportedVersion(envelope.version)
      envelope.version < 1 -> return@withContext BackupDecodeResult.MalformedFile
      !isValidHeaderParams(envelope) -> return@withContext BackupDecodeResult.MalformedFile
    }

    val salt = decodeBase64OrNull(envelope.kdf.salt) ?: return@withContext BackupDecodeResult.MalformedFile
    val iv = decodeBase64OrNull(envelope.cipher.iv) ?: return@withContext BackupDecodeResult.MalformedFile
    val ciphertext = decodeBase64OrNull(envelope.payload) ?: return@withContext BackupDecodeResult.MalformedFile

    if (salt.size < 8 || iv.size != VaultCrypto.IV_SIZE_BYTES || ciphertext.size < 16) {
      return@withContext BackupDecodeResult.MalformedFile
    }

    val header = BackupHeader(
      format = envelope.format,
      version = envelope.version,
      kdf = envelope.kdf,
      cipher = envelope.cipher,
    )

    val aad = canonicalAadJson.encodeToString(header).toByteArray(StandardCharsets.UTF_8)
    val passwordBytes = normalizeToUtf8Bytes(passphrase)
    var derivedKey: ByteArray? = null
    var plaintextBytes: ByteArray? = null

    try {
      derivedKey = keyDeriver.deriveKey(
        password = passwordBytes,
        salt = salt,
        memoryKiB = envelope.kdf.memoryKiB,
        iterations = envelope.kdf.iterations,
        parallelism = envelope.kdf.parallelism,
        outputLength = VaultCrypto.KEY_SIZE_BYTES,
      )

      plaintextBytes = VaultCrypto.decrypt(
        iv = iv,
        ciphertext = ciphertext,
        key = derivedKey,
        aad = aad,
      )

      val snapshot = json.decodeFromString<VaultSnapshot>(plaintextBytes.toString(StandardCharsets.UTF_8))

      if (snapshot.schemaVersion > VaultSnapshot.CURRENT_SCHEMA_VERSION) {
        return@withContext BackupDecodeResult.UnsupportedVersion(snapshot.schemaVersion)
      }

      BackupDecodeResult.Success(snapshot)
    } catch (_: AEADBadTagException) {
      BackupDecodeResult.InvalidPassphraseOrCorrupted
    } catch (_: Throwable) {
      BackupDecodeResult.InvalidPassphraseOrCorrupted
    } finally {
      VaultCrypto.wipe(passwordBytes)
      VaultCrypto.wipe(derivedKey)
      VaultCrypto.wipe(plaintextBytes)
    }
  }

  private fun encryptWithExplicitIv(plaintext: ByteArray, key: ByteArray, iv: ByteArray, aad: ByteArray): ByteArray {
    val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
    val keySpec = javax.crypto.spec.SecretKeySpec(key, "AES")
    val gcmSpec = javax.crypto.spec.GCMParameterSpec(VaultCrypto.AUTH_TAG_BITS, iv)
    cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
    cipher.updateAAD(aad)
    return cipher.doFinal(plaintext)
  }

  private fun isValidHeaderParams(envelope: BackupEnvelope): Boolean = when {
    envelope.kdf.algorithm != KDF_ALGORITHM -> false
    envelope.cipher.algorithm != CIPHER_ALGORITHM -> false
    envelope.kdf.memoryKiB !in 8..MAX_MEMORY_KIB -> false
    envelope.kdf.iterations !in 1..MAX_ITERATIONS -> false
    envelope.kdf.parallelism !in 1..MAX_PARALLELISM -> false
    else -> true
  }

  private fun decodeBase64OrNull(value: String): ByteArray? = try {
    Base64.getDecoder().decode(value)
  } catch (_: IllegalArgumentException) {
    null
  }

  private fun normalizeToUtf8Bytes(passphrase: CharArray): ByteArray {
    val normalized = Normalizer.normalize(CharBuffer.wrap(passphrase), Normalizer.Form.NFC)
    val byteBuffer = StandardCharsets.UTF_8.encode(normalized)
    val bytes = ByteArray(byteBuffer.remaining())
    byteBuffer.get(bytes)

    if (byteBuffer.hasArray()) {
      byteBuffer.array().fill(0)
    }

    return bytes
  }
}
