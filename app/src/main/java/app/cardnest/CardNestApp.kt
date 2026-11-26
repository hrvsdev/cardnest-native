package app.cardnest

import android.app.Application
import app.cardnest.di.AppContainer

class CardNestApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    container.sessionLifecycleCoordinator.attach()
  }
}
