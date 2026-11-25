package app.cardnest

import android.app.Application

class CardNestApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}

class AppContainer(
  @Suppress("unused")
  private val application: Application,
)
