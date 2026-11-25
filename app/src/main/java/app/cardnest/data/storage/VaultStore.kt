package app.cardnest.data.storage

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.dataStoreFile
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface VaultStorage {
  val data: Flow<EncryptedVaultRecord>

  suspend fun read(): EncryptedVaultRecord
  suspend fun write(record: EncryptedVaultRecord)
  suspend fun clear()
}

internal object EncryptedVaultRecordSerializer : Serializer<EncryptedVaultRecord> {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  override val defaultValue: EncryptedVaultRecord = EncryptedVaultRecord()

  override suspend fun readFrom(input: InputStream): EncryptedVaultRecord = try {
    val text = input.readBytes().toString(StandardCharsets.UTF_8)

    if (text.isBlank()) {
      defaultValue
    } else {
      json.decodeFromString<EncryptedVaultRecord>(text)
    }
  } catch (e: Throwable) {
    throw CorruptionException("Unable to read encrypted vault store", e)
  }

  override suspend fun writeTo(t: EncryptedVaultRecord, output: OutputStream) {
    output.write(json.encodeToString(t).toByteArray(StandardCharsets.UTF_8))
  }
}

class DataStoreVaultStorage(private val dataStore: DataStore<EncryptedVaultRecord>) : VaultStorage {
  override val data: Flow<EncryptedVaultRecord> = dataStore.data

  override suspend fun read(): EncryptedVaultRecord = dataStore.data.first()

  override suspend fun write(record: EncryptedVaultRecord) {
    dataStore.updateData { record }
  }

  override suspend fun clear() {
    dataStore.updateData { EncryptedVaultRecord() }
  }

  companion object {
    const val FILE_NAME = "vault_v2.json"

    fun create(context: Context): DataStoreVaultStorage {
      val store = DataStoreFactory.create(
        serializer = EncryptedVaultRecordSerializer,
        produceFile = { context.dataStoreFile(FILE_NAME) },
      )

      return DataStoreVaultStorage(store)
    }
  }
}
