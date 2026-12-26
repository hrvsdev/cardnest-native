package app.cardnest

import android.app.Application
import android.content.Context
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import app.cardnest.di.AppContainer
import app.cardnest.ui.components.Icons
import app.cardnest.ui.components.card.ShaderCacheGuard
import app.cardnest.ui.components.card.preloadFirstFrameShaders
import app.cardnest.ui.theme.CardFonts
import kotlin.concurrent.thread

class CardNestApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun attachBaseContext(base: Context) {
    super.attachBaseContext(base)
    ShaderCacheGuard.resetIfShadersChanged(base)
  }

  override fun onCreate() {
    super.onCreate()
    // Pre-warm icons, first-frame fonts, and the two first-frame RuntimeShaders off the main thread.
    val appContext = applicationContext
    thread(name = "startup-warm") {
      preloadFirstFrameShaders()
      preloadFirstFrameFonts(appContext)
      Icons.preloadSync(appContext.resources)
    }
    container = AppContainer(this)
    container.sessionLifecycleCoordinator.attach()
  }

  private fun preloadFirstFrameFonts(context: Context) {
    runCatching {
      val resolver = createFontFamilyResolver(context)
      resolver.resolve(CardFonts.appUi, FontWeight.SemiBold)
      resolver.resolve(CardFonts.appUi, FontWeight.Medium)
      resolver.resolve(CardFonts.appUi, FontWeight.Normal)
      resolver.resolve(CardFonts.appUi, CardFonts.UI_ACTIVE_WEIGHT)
      resolver.resolve(CardFonts.cardFace, CardFonts.CARD_ISSUER_WEIGHT)
      resolver.resolve(CardFonts.cardFace, CardFonts.CARD_NUMERAL_WEIGHT)
      resolver.resolve(CardFonts.cardFace, FontWeight.Normal)
      resolver.resolve(CardFonts.cardFace, FontWeight.Medium)
    }
  }
}
