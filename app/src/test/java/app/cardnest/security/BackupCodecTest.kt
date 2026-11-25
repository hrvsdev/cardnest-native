package app.cardnest.security

import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardRecord
import app.cardnest.domain.model.CardTombstone
import app.cardnest.domain.model.VaultSnapshot
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
  private val testKeyDeriver = KeyDeriver { password, salt, memoryKiB, iterations, parallelism, outputLength ->
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(password)
    digest.update(salt)
    digest.update("$memoryKiB:$iterations:$parallelism".toByteArray(StandardCharsets.UTF_8))
    digest.digest().copyOf(outputLength)
  }

  private val codec = BackupCodec(testKeyDeriver)

  private val sampleSnapshot = VaultSnapshot(
    schemaVersion = VaultSnapshot.CURRENT_SCHEMA_VERSION,
    exportedAt = 1_760_000_000_000L,
    cards = listOf(
      CardRecord(
        id = "card-1",
        number = "4111111111114821",
        expiryMonth = 12,
        expiryYear = 2029,
        cardholderName = "Harsh Vyas",
        network = CardNetwork.VISA,
        cvv = "123",
        issuer = "HDFC",
        nickname = "Millennia",
        createdAt = 100L,
        modifiedAt = 200L,
        usedAt = 300L,
      ),
    ),
    tombstones = listOf(
      CardTombstone(cardId = "deleted-1", deletedAt = 150L),
    ),
  )

  @Test
  fun roundTripsBackupAndNormalizesUnicodePassphrase() = runTest {
    val composedPassphrase = "caf\u00E9 velvet mango orbit"
    val decomposedPassphrase = "cafe\u0301 velvet mango orbit"

    val encoded = codec.encode(sampleSnapshot, composedPassphrase.toCharArray())
    val decoded = codec.decode(encoded, decomposedPassphrase.toCharArray())

    assertEquals(BackupDecodeResult.Success(sampleSnapshot), decoded)
  }

  @Test
  fun rejectsWrongPassphrase() = runTest {
    val encoded = codec.encode(sampleSnapshot, "correct horse battery staple".toCharArray())
    val decoded = codec.decode(encoded, "wrong horse battery staple".toCharArray())

    assertEquals(BackupDecodeResult.InvalidPassphraseOrCorrupted, decoded)
  }

  @Test
  fun rejectsTamperedHeaderViaAad() = runTest {
    val passphrase = "correct horse battery staple"
    val encoded = codec.encode(sampleSnapshot, passphrase.toCharArray())
    val tampered = encoded.toString(StandardCharsets.UTF_8)
      .replace("\"iterations\":3", "\"iterations\":4")
      .toByteArray(StandardCharsets.UTF_8)

    val decoded = codec.decode(tampered, passphrase.toCharArray())

    assertEquals(BackupDecodeResult.InvalidPassphraseOrCorrupted, decoded)
  }

  @Test
  fun reportsUnsupportedFormatVersion() = runTest {
    val passphrase = "correct horse battery staple"
    val encoded = codec.encode(sampleSnapshot, passphrase.toCharArray())
    val futureVersion = encoded.toString(StandardCharsets.UTF_8)
      .replace("\"version\":1", "\"version\":99")
      .toByteArray(StandardCharsets.UTF_8)

    val decoded = codec.decode(futureVersion, passphrase.toCharArray())

    assertEquals(BackupDecodeResult.UnsupportedVersion(99), decoded)
  }

  @Test
  fun reportsMalformedFileOnGarbageInput() = runTest {
    val decoded = codec.decode("not valid json".toByteArray(), "some valid passphrase".toCharArray())

    assertTrue(decoded is BackupDecodeResult.MalformedFile)
  }
}
