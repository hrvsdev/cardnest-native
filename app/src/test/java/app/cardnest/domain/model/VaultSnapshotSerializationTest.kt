package app.cardnest.domain.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class VaultSnapshotSerializationTest {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun roundTripsVaultSnapshotWithAllAppearanceTypes() {
    val original = VaultSnapshot(
      schemaVersion = VaultSnapshot.CURRENT_SCHEMA_VERSION,
      exportedAt = 1_760_000_000_000L,
      cards = listOf(
        CardRecord(
          id = "card-1",
          number = "4111111111114821",
          expiryMonth = 9,
          expiryYear = 2029,
          cardholderName = "Harsh Vyas",
          network = CardNetwork.VISA,
          cvv = "123",
          pin = "4821",
          issuer = "HDFC",
          nickname = "Millennia",
          type = CardType.CREDIT,
          notes = "5% cashback on Amazon",
          appearance = CardAppearance.Preset("obsidian"),
          createdAt = 100L,
          modifiedAt = 200L,
          usedAt = 300L,
        ),
        CardRecord(
          id = "card-2",
          number = "378282246318431",
          expiryMonth = 11,
          expiryYear = 2028,
          cardholderName = "Harsh Vyas",
          network = CardNetwork.AMEX,
          cvv = "4321",
          appearance = CardAppearance.Custom(
            shader = CardShader.SILK,
            finish = CardFinish.FLUTED_GLASS,
            colors = listOf(0xFF0F172A, 0xFF1E3A8A, 0xFF38BDF8),
            seed = 0.42f,
            grain = 0.2f,
          ),
          createdAt = 150L,
          modifiedAt = 150L,
        ),
      ),
      tombstones = listOf(
        CardTombstone(cardId = "deleted-1", deletedAt = 250L),
      ),
    )

    val encoded = json.encodeToString(original)
    val decoded = json.decodeFromString<VaultSnapshot>(encoded)

    assertEquals(original, decoded)
  }
}
