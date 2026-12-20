package app.cardnest.ui.motion

import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import kotlin.math.roundToInt

@Stable
class CardNestHaptics(private val view: View) {
  private val vibrator: Vibrator? = view.context.getSystemService(VibratorManager::class.java)?.defaultVibrator?.takeIf { it.hasVibrator() }
  private val touchAttributes = VibrationAttributes.Builder()
    .setUsage(VibrationAttributes.USAGE_TOUCH)
    .build()

  private val primitiveSupport: BooleanArray = vibrator?.arePrimitivesSupported(
    VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
    VibrationEffect.Composition.PRIMITIVE_TICK,
    VibrationEffect.Composition.PRIMITIVE_CLICK,
  ) ?: BooleanArray(3)

  private val supportsLowTick = primitiveSupport[0]
  private val supportsTick = primitiveSupport[1]
  private val supportsClick = primitiveSupport[2]
  private val hasAmplitudeControl = vibrator?.hasAmplitudeControl() == true
  private val isOplusOneShotFallback = !supportsLowTick && !supportsTick && !hasAmplitudeControl && isOplusColorOsDevice()
  private val minSliderTickIntervalMs = if (isOplusOneShotFallback) OPLUS_SLIDER_TICK_INTERVAL_MS else MIN_SLIDER_TICK_INTERVAL_MS
  private val minPadTickIntervalMs = if (isOplusOneShotFallback) OPLUS_PAD_TICK_INTERVAL_MS else MIN_PAD_TICK_INTERVAL_MS

  // Pre-compose quantized drag-texture buckets once so 120Hz drags allocate zero objects per tick.
  private val dragTextureBuckets: Array<VibrationEffect?> = Array(DRAG_BUCKET_COUNT) { index ->
    val t = index.toFloat() / (DRAG_BUCKET_COUNT - 1)
    val scale = MIN_DRAG_SCALE + t * (MAX_DRAG_SCALE - MIN_DRAG_SCALE)
    composeDragTexture(scale)
  }

  private val grabEffect = composeDragTexture(0.12f)
  private val lightTickEffect = composeTick(0.24f)
  private val toggleOnEffect = composeTick(0.28f)
  private val toggleOffEffect = composeDragTexture(0.18f)
  private val lowerBookendEffect = composeClick(0.22f)
  private val upperBookendEffect = composeClick(0.42f)
  private val confirmEffect = composeClick(0.46f)

  private var lastDragTickMs = 0L

  fun sliderGrab() {
    playOrFallback(grabEffect, HapticFeedbackConstants.CLOCK_TICK)
  }

  fun sliderTick(progress: Float, velocityFactor: Float = 0f) {
    val now = SystemClock.uptimeMillis()
    if (now - lastDragTickMs < minSliderTickIntervalMs) return
    lastDragTickMs = now

    val clampedProgress = progress.coerceIn(0f, 1f)
    val clampedVelocity = velocityFactor.coerceIn(0f, 1f)
    val targetScale = (MIN_DRAG_SCALE + clampedProgress * PROGRESS_SCALE_SPAN + clampedVelocity * VELOCITY_SCALE_SPAN)
      .coerceIn(MIN_DRAG_SCALE, MAX_DRAG_SCALE)

    playDragBucket(targetScale)
  }

  fun padDragTick(depth: Float = 0.5f, velocityFactor: Float = 0f) {
    val now = SystemClock.uptimeMillis()
    if (now - lastDragTickMs < minPadTickIntervalMs) return
    lastDragTickMs = now

    val clampedDepth = depth.coerceIn(0f, 1f)
    val clampedVelocity = velocityFactor.coerceIn(0f, 1f)
    val targetScale = (MIN_DRAG_SCALE + clampedDepth * 0.08f + clampedVelocity * 0.06f)
      .coerceIn(MIN_DRAG_SCALE, MAX_PAD_DRAG_SCALE)

    playDragBucket(targetScale)
  }

  fun frequentTick() {
    padDragTick(depth = 0.5f, velocityFactor = 0f)
  }

  fun bookend(upper: Boolean) {
    lastDragTickMs = SystemClock.uptimeMillis()
    val effect = if (upper) upperBookendEffect else lowerBookendEffect
    val fallback = if (upper) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CLOCK_TICK
    playOrFallback(effect, fallback)
  }

  fun segmentTick() {
    lastDragTickMs = SystemClock.uptimeMillis()
    playOrFallback(lightTickEffect, HapticFeedbackConstants.CLOCK_TICK)
  }

  fun toggleOn() {
    playOrFallback(toggleOnEffect, HapticFeedbackConstants.CLOCK_TICK)
  }

  fun toggleOff() {
    playOrFallback(toggleOffEffect, HapticFeedbackConstants.CLOCK_TICK)
  }

  fun threshold() {
    bookend(upper = true)
  }

  fun confirm() {
    playOrFallback(confirmEffect, HapticFeedbackConstants.CONFIRM)
  }

  private fun playDragBucket(scale: Float) {
    if (!view.isHapticFeedbackEnabled) return
    val activeVibrator = vibrator ?: return
    val normalized = ((scale - MIN_DRAG_SCALE) / (MAX_DRAG_SCALE - MIN_DRAG_SCALE)).coerceIn(0f, 1f)
    val bucketIndex = (normalized * (DRAG_BUCKET_COUNT - 1)).roundToInt().coerceIn(0, DRAG_BUCKET_COUNT - 1)
    val effect = dragTextureBuckets[bucketIndex] ?: return
    activeVibrator.vibrate(effect, touchAttributes)
  }

  private fun playOrFallback(effect: VibrationEffect?, fallbackConstant: Int) {
    if (!view.isHapticFeedbackEnabled) return

    val activeVibrator = vibrator
    if (activeVibrator != null && effect != null) {
      activeVibrator.vibrate(effect, touchAttributes)
    } else {
      view.performHapticFeedback(fallbackConstant)
    }
  }

  private fun composeDragTexture(scale: Float): VibrationEffect? {
    val clamped = scale.coerceIn(0.04f, 1f)
    return when {
      supportsLowTick -> VibrationEffect.startComposition()
        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, clamped)
        .compose()

      supportsTick -> VibrationEffect.startComposition()
        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (clamped * 0.75f).coerceIn(0.04f, 1f))
        .compose()

      hasAmplitudeControl -> VibrationEffect.createOneShot(4L, (16f + clamped * 44f).roundToInt().coerceIn(1, 255))

      isOplusOneShotFallback -> {
        val normalized = ((clamped - MIN_DRAG_SCALE) / (MAX_DRAG_SCALE - MIN_DRAG_SCALE)).coerceIn(0f, 1f)
        val oplusAmp = (OPLUS_MIN_DRAG_AMP + normalized * (OPLUS_MAX_DRAG_AMP - OPLUS_MIN_DRAG_AMP)).roundToInt().coerceIn(1, 255)
        VibrationEffect.createOneShot(4L, oplusAmp)
      }

      else -> null
    }
  }

  private fun composeTick(scale: Float): VibrationEffect? {
    val clamped = scale.coerceIn(0.05f, 1f)
    return when {
      supportsTick -> VibrationEffect.startComposition()
        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, clamped)
        .compose()

      supportsLowTick -> VibrationEffect.startComposition()
        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (clamped * 1.2f).coerceIn(0.05f, 1f))
        .compose()

      hasAmplitudeControl -> VibrationEffect.createOneShot(6L, (28f + clamped * 60f).roundToInt().coerceIn(1, 255))

      isOplusOneShotFallback -> {
        val oplusAmp = (OPLUS_TICK_BASE_AMP + clamped * OPLUS_TICK_SPAN_AMP).roundToInt().coerceIn(1, 255)
        VibrationEffect.createOneShot(4L, oplusAmp)
      }

      else -> null
    }
  }

  private fun composeClick(scale: Float): VibrationEffect? {
    val clamped = scale.coerceIn(0.05f, 1f)
    return when {
      supportsClick -> VibrationEffect.startComposition()
        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, clamped)
        .compose()

      supportsTick -> VibrationEffect.startComposition()
        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (clamped * 1.15f).coerceIn(0.05f, 1f))
        .compose()

      hasAmplitudeControl -> VibrationEffect.createOneShot(8L, (40f + clamped * 90f).roundToInt().coerceIn(1, 255))

      isOplusOneShotFallback -> {
        val oplusAmp = (OPLUS_CLICK_BASE_AMP + clamped * OPLUS_CLICK_SPAN_AMP).roundToInt().coerceIn(1, 255)
        VibrationEffect.createOneShot(5L, oplusAmp)
      }

      else -> null
    }
  }

  companion object {
    private const val MIN_SLIDER_TICK_INTERVAL_MS = 28L
    private const val MIN_PAD_TICK_INTERVAL_MS = 32L
    private const val OPLUS_SLIDER_TICK_INTERVAL_MS = 42L
    private const val OPLUS_PAD_TICK_INTERVAL_MS = 44L
    private const val DRAG_BUCKET_COUNT = 12
    private const val MIN_DRAG_SCALE = 0.06f
    private const val MAX_PAD_DRAG_SCALE = 0.20f
    private const val MAX_DRAG_SCALE = 0.26f
    private const val PROGRESS_SCALE_SPAN = 0.13f
    private const val VELOCITY_SCALE_SPAN = 0.07f
    private const val OPLUS_MIN_DRAG_AMP = 82f
    private const val OPLUS_MAX_DRAG_AMP = 136f
    private const val OPLUS_TICK_BASE_AMP = 92f
    private const val OPLUS_TICK_SPAN_AMP = 115f
    private const val OPLUS_CLICK_BASE_AMP = 100f
    private const val OPLUS_CLICK_SPAN_AMP = 160f

    private fun isOplusColorOsDevice(): Boolean {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
      val manufacturer = Build.MANUFACTURER.orEmpty()
      val brand = Build.BRAND.orEmpty()
      return manufacturer.equals("OPPO", ignoreCase = true) ||
        manufacturer.equals("OnePlus", ignoreCase = true) ||
        manufacturer.equals("realme", ignoreCase = true) ||
        brand.equals("OPPO", ignoreCase = true) ||
        brand.equals("OnePlus", ignoreCase = true) ||
        brand.equals("realme", ignoreCase = true)
    }
  }
}

@Composable
fun rememberCardNestHaptics(): CardNestHaptics {
  val view = LocalView.current
  return remember(view) { CardNestHaptics(view) }
}
