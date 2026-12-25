package app.cardnest.ui.motion

import android.content.Context
import android.os.PerformanceHintManager
import android.os.Process
import android.view.MotionEvent
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Asks the phone to speed up the moment a finger lands. Left alone it notices the load a few frames later, and the first frames
 * of every gesture, which have the most to do, run at a third of its speed. Phones without support ignore it.
 */
class TouchBoost(context: Context) {
  private val hints: PerformanceHintManager? = context.getSystemService(PerformanceHintManager::class.java)
  @Volatile private var session: PerformanceHintManager.Session? = null

  fun onTouch(event: MotionEvent) {
    val action = event.actionMasked
    if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_UP) return
    val session = session ?: return
    // Reporting work that ran well over its time is how an app says it needs more speed.
    try {
      session.reportActualWorkDuration(FRAME_NANOS * 3)
    } catch (_: RuntimeException) {
      // Only a speed-up: a phone that refuses it must still get the touch.
    }
  }

  /** Keeps the boost ready until cancelled. Getting it ready is slow, so it is done off the main thread, after the first frames. */
  suspend fun keepReady() {
    if (hints == null) return
    try {
      delay(OPEN_DELAY_MS)
      withContext(Dispatchers.Default) { session = open() }
      awaitCancellation()
    } finally {
      session?.close()
      session = null
    }
  }

  // The main thread has the same id as the process.
  private fun open(): PerformanceHintManager.Session? = try {
    hints?.createHintSession(intArrayOf(Process.myPid(), renderThreadId()).filter { it > 0 }.toIntArray(), FRAME_NANOS / 2)
  } catch (_: RuntimeException) {
    null
  }

  private fun renderThreadId(): Int = File("/proc/self/task").listFiles()
    ?.firstOrNull { task -> runCatching { File(task, "comm").readText().trim() == "RenderThread" }.getOrDefault(false) }
    ?.name?.toIntOrNull() ?: 0

  private companion object {
    const val FRAME_NANOS = 8_333_333L
    const val OPEN_DELAY_MS = 300L
  }
}
