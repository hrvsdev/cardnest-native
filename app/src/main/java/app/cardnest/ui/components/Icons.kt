package app.cardnest.ui.components

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.vectorResource
import app.cardnest.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * The app's vector icons, read from their XML once and kept. painterResource only holds them weakly, so the same icon was often
 * read again in the middle of an animation.
 */
object Icons {
  private val ALL = intArrayOf(
    R.drawable.ic_lock, R.drawable.ic_eye, R.drawable.ic_flip, R.drawable.ic_shuffle, R.drawable.ic_contactless, R.drawable.ic_network_visa,
    R.drawable.ic_eye_off, R.drawable.ic_reset, R.drawable.ic_network_mastercard, R.drawable.ic_network_rupay, R.drawable.ic_network_amex,
    R.drawable.ic_network_diners, R.drawable.ic_network_discover, R.drawable.ic_network_jcb, R.drawable.ic_network_unionpay,
  )

  private val vectors = ConcurrentHashMap<Int, ImageVector>()

  // Off the main thread, so no icon is first read while something moves.
  fun preload(resources: Resources) {
    thread(name = "icons") { preloadSync(resources) }
  }

  fun preloadSync(resources: Resources) {
    ALL.forEach { load(resources, it) }
  }

  fun load(resources: Resources, @DrawableRes id: Int): ImageVector = vectors.computeIfAbsent(id) { ImageVector.vectorResource(null, resources, id) }
}

@Composable
fun rememberIcon(@DrawableRes id: Int): Painter = rememberVectorPainter(Icons.load(LocalResources.current, id))
