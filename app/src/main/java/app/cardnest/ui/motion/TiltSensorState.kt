package app.cardnest.ui.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors
import kotlin.math.abs

private const val TILT_CHANGE_EPSILON = 0.004f

// Single serial executor keeps SensorManager Binder calls off the main thread while guaranteeing register/unregister ordering.
private val sensorExecutor by lazy { Executors.newSingleThreadExecutor { r -> Thread(r, "tilt-sensor").apply { isDaemon = true } } }
private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

@Composable
fun rememberTiltOffset(enabled: Boolean = true): State<Offset> {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val tiltState = remember { mutableStateOf(Offset.Zero) }

  DisposableEffect(context, lifecycleOwner, enabled) {
    if (!enabled) {
      tiltState.value = Offset.Zero
      return@DisposableEffect onDispose {}
    }

    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    if (sensorManager == null) {
      return@DisposableEffect onDispose {}
    }

    var smoothX = 0f
    var smoothY = 0f
    var lastEmittedX = 0f
    var lastEmittedY = 0f
    var baselineY: Float? = null
    var isListening = false
    var registeredOnBg = false

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        // Unregistering happens on another thread, so a last reading can still arrive after stopping.
        if (!isListening || event.values.size < 2) return

        val gx = event.values[0]
        val gy = event.values[1]
        val currentBaseline = baselineY

        val updatedBaseline = if (currentBaseline == null) {
          gy
        } else {
          currentBaseline + (gy - currentBaseline) * 0.005f
        }

        baselineY = updatedBaseline

        val targetX = (-gx / 6.5f).coerceIn(-1f, 1f)
        val targetY = ((gy - updatedBaseline) / 5.5f).coerceIn(-1f, 1f)

        smoothX += (targetX - smoothX) * 0.14f
        smoothY += (targetY - smoothY) * 0.14f

        if (abs(smoothX - lastEmittedX) > TILT_CHANGE_EPSILON || abs(smoothY - lastEmittedY) > TILT_CHANGE_EPSILON) {
          lastEmittedX = smoothX
          lastEmittedY = smoothY
          tiltState.value = Offset(smoothX, smoothY)
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun startListening() {
      if (isListening) return
      isListening = true
      baselineY = null
      sensorExecutor.execute {
        if (registeredOnBg) return@execute
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
          ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
          ?: return@execute
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME, mainHandler)
        registeredOnBg = true
      }
    }

    fun stopListening() {
      if (!isListening) return
      isListening = false
      smoothX = 0f
      smoothY = 0f
      lastEmittedX = 0f
      lastEmittedY = 0f
      tiltState.value = Offset.Zero
      sensorExecutor.execute {
        if (!registeredOnBg) return@execute
        sensorManager.unregisterListener(listener)
        registeredOnBg = false
      }
    }

    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
      startListening()
    }

    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> startListening()
        Lifecycle.Event.ON_PAUSE -> stopListening()
        else -> Unit
      }
    }

    lifecycleOwner.lifecycle.addObserver(observer)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      stopListening()
    }
  }

  return tiltState
}
