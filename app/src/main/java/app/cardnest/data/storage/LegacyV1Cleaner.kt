package app.cardnest.data.storage

import android.content.Context
import androidx.datastore.dataStoreFile
import app.cardnest.security.KeystoreManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LegacyV1Cleaner(private val context: Context, private val keystoreManager: KeystoreManager) {
  companion object {
    private val LEGACY_DATASTORE_FILES = listOf(
      "cards_data.json",
      "auth_data.json",
      "preferences_data.json",
    )
  }

  suspend fun cleanupIfPresent() = withContext(Dispatchers.IO) {
    for (fileName in LEGACY_DATASTORE_FILES) {
      runCatching {
        val file = context.dataStoreFile(fileName)

        if (file.exists()) {
          file.delete()
        }
      }
    }

    runCatching {
      keystoreManager.deleteLegacyV1Key()
    }
  }
}
