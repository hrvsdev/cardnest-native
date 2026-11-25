package app.cardnest.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface PreferencesStorage {
  val data: Flow<AppPreferences>

  suspend fun update(transform: (AppPreferences) -> AppPreferences)
}

internal object AppPreferencesSerializer : Serializer<AppPreferences> {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  override val defaultValue: AppPreferences = AppPreferences()

  override suspend fun readFrom(input: InputStream): AppPreferences = try {
    val text = input.readBytes().toString(StandardCharsets.UTF_8)

    if (text.isBlank()) {
      defaultValue
    } else {
      json.decodeFromString<AppPreferences>(text)
    }
  } catch (_: Throwable) {
    defaultValue
  }

  override suspend fun writeTo(t: AppPreferences, output: OutputStream) {
    output.write(json.encodeToString(t).toByteArray(StandardCharsets.UTF_8))
  }
}

class DataStorePreferencesStorage(private val dataStore: DataStore<AppPreferences>) : PreferencesStorage {
  override val data: Flow<AppPreferences> = dataStore.data

  override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
    dataStore.updateData(transform)
  }

  companion object {
    const val FILE_NAME = "preferences_v2.json"

    fun create(context: Context): DataStorePreferencesStorage {
      val store = DataStoreFactory.create(
        serializer = AppPreferencesSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { AppPreferences() },
        produceFile = { context.dataStoreFile(FILE_NAME) },
      )

      return DataStorePreferencesStorage(store)
    }
  }
}
