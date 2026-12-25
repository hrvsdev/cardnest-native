package app.cardnest.ui.components.card

import android.content.Context
import android.os.Build
import java.io.File

// Android keeps the compiled card shaders in one file with a size limit, and never drops old versions from it. Once a few
// app updates have filled it, nothing new is saved and every launch compiles from scratch. So when our shader code changes,
// start that file again. Must run before anything is drawn, as Android reads the file on the first frame.
internal object ShaderCacheGuard {
  private const val WARM_MARKER_FILE = "card_shader_warmed"
  private const val MARKER_FILE = "card_shader_version"

  // Android's own name for the file. If a future version renames it, this simply stops having an effect.
  private const val SYSTEM_CACHE_FILE = "com.android.skia.shaders_cache"

  // True until every card shader has been compiled and saved once. See ShaderWarmUp.
  var isCold = false
    private set

  fun markWarm(context: Context) {
    isCold = false
    try {
      File(context.createDeviceProtectedStorageContext().cacheDir ?: return, WARM_MARKER_FILE).writeText(shaderVersion())
    } catch (_: Exception) {
      // It is warmed again next time.
    }
  }

  fun resetIfShadersChanged(context: Context) {
    try {
      val dir = context.createDeviceProtectedStorageContext().cacheDir ?: return
      val marker = File(dir, MARKER_FILE)
      val version = shaderVersion()
      val warmed = File(dir, WARM_MARKER_FILE)
      isCold = !warmed.exists() || warmed.readText() != version
      if (marker.exists() && marker.readText() == version) return
      File(dir, SYSTEM_CACHE_FILE).delete()
      marker.writeText(version)
    } catch (_: Exception) {
      // Only a speed-up: the app works the same without it.
    }
  }

  // A system update brings its own compiler, so what was saved before it is no use either.
  private fun shaderVersion(): String = Integer.toHexString(Build.FINGERPRINT.hashCode()) + "-" + listOf(CARD_UNIFIED_FACE_AGSL, CARD_SURFACE_ONLY_AGSL, FINISH_SPECIMEN_AGSL, CARD_SLAB_EDGE_AGSL, MOOD_PAD_AGSL)
    .joinToString("-") { Integer.toHexString(it.hashCode()) }
}
