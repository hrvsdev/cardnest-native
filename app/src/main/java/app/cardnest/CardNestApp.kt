package app.cardnest

import android.app.Application
import android.content.Context
import app.cardnest.di.AppContainer
import app.cardnest.ui.components.Icons
import app.cardnest.ui.components.card.ShaderCacheGuard

class CardNestApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun attachBaseContext(base: Context) {
    super.attachBaseContext(base)
    ShaderCacheGuard.resetIfShadersChanged(base)
  }

  override fun onCreate() {
    super.onCreate()
    Icons.preload(resources)
    container = AppContainer(this)
    container.sessionLifecycleCoordinator.attach()
  }
}
