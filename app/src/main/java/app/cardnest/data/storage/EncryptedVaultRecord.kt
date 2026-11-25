package app.cardnest.data.storage

import kotlinx.serialization.Serializable

@Serializable
data class EncryptedVaultRecord(
  val formatVersion: Int = CURRENT_FORMAT_VERSION,
  val wrappedDekIv: String = "",
  val wrappedDekCiphertext: String = "",
  val vaultIv: String = "",
  val vaultCiphertext: String = "",
) {
  val isInitialized: Boolean
    get() = wrappedDekIv.isNotEmpty() && wrappedDekCiphertext.isNotEmpty() && vaultIv.isNotEmpty() && vaultCiphertext.isNotEmpty()

  companion object {
    const val CURRENT_FORMAT_VERSION = 1
  }
}
