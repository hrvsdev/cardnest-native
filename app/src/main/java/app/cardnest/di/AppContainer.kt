package app.cardnest.di

import android.app.Application
import app.cardnest.data.repository.KeystoreDekProtector
import app.cardnest.data.repository.PreferencesRepository
import app.cardnest.data.repository.VaultRepository
import app.cardnest.data.storage.DataStorePreferencesStorage
import app.cardnest.data.storage.DataStoreVaultStorage
import app.cardnest.data.storage.LegacyV1Cleaner
import app.cardnest.security.AppSessionLifecycleCoordinator
import app.cardnest.security.BackupCodec
import app.cardnest.security.KeystoreManager
import app.cardnest.security.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
  val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  val keystoreManager: KeystoreManager = KeystoreManager(application)
  val sessionManager: SessionManager = SessionManager()
  val backupCodec: BackupCodec = BackupCodec()

  private val vaultStorage = DataStoreVaultStorage.create(application)
  private val preferencesStorage = DataStorePreferencesStorage.create(application)
  private val legacyV1Cleaner = LegacyV1Cleaner(application, keystoreManager)

  val preferencesRepository: PreferencesRepository = PreferencesRepository(
    storage = preferencesStorage,
    scope = appScope,
  )

  val vaultRepository: VaultRepository = VaultRepository(
    storage = vaultStorage,
    dekProtector = KeystoreDekProtector(keystoreManager),
    sessionManager = sessionManager,
    scope = appScope,
  )

  val sessionLifecycleCoordinator: AppSessionLifecycleCoordinator = AppSessionLifecycleCoordinator(
    context = application,
    sessionManager = sessionManager,
    vaultRepository = vaultRepository,
    preferencesRepository = preferencesRepository,
    scope = appScope,
  )

  init {
    appScope.launch {
      legacyV1Cleaner.cleanupIfPresent()
      vaultRepository.initialize()
    }
  }
}
