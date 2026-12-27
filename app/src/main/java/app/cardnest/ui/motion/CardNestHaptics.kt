package app.cardnest.ui.motion

import android.content.Context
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
import java.util.concurrent.Executors
import kotlin.math.roundToInt

// Talking to the vibrator can hold the caller for up to 2 ms, a quarter of a frame, so all of it happens on this thread.
private val hapticThread = Executors.newSingleThreadExecutor { task -> Thread(task, "card-haptics").apply { isDaemon = true } }

@Volatile
private var sharedEngine: HapticEngine? = null

private fun prepareEngine(context: Context) {
  if (sharedEngine != null) return
  hapticThread.execute { if (sharedEngine == null) sharedEngine = HapticEngine(context) }
}

@Stable
class CardNestHaptics(private val view: View) {
  init {
    prepareEngine(view.context.applicationContext)
  }

  private var lastDragTickMs = 0L
  private var lastSegmentTickMs = 0L

  // A new vibration cuts off the one still playing, so a small tick right behind a strong one would swallow it.
  private var strongUntilMs = 0L

  fun sliderGrab() {
    playOrFallback({ it.grabEffect }, HapticFeedbackConstants.CLOCK_TICK)
  }

  fun sliderTick(progress: Float, velocityFactor: Float = 0f) {
    val now = SystemClock.uptimeMillis()
    if (now < strongUntilMs || now - lastDragTickMs < (sharedEngine?.minSliderTickIntervalMs ?: HapticEngine.MIN_SLIDER_TICK_INTERVAL_MS)) return
    lastDragTickMs = now

    val clampedProgress = progress.coerceIn(0f, 1f)
    val clampedVelocity = velocityFactor.coerceIn(0f, 1f)
    val targetScale = (HapticEngine.MIN_DRAG_SCALE + clampedProgress * HapticEngine.PROGRESS_SCALE_SPAN + clampedVelocity * HapticEngine.VELOCITY_SCALE_SPAN)
      .coerceIn(HapticEngine.MIN_DRAG_SCALE, HapticEngine.MAX_DRAG_SCALE)

    playDragBucket(targetScale)
  }

  fun padDragTick(depth: Float = 0.5f, velocityFactor: Float = 0f) {
    val now = SystemClock.uptimeMillis()
    if (now < strongUntilMs || now - lastDragTickMs < (sharedEngine?.minPadTickIntervalMs ?: HapticEngine.MIN_PAD_TICK_INTERVAL_MS)) return
    lastDragTickMs = now

    val clampedDepth = depth.coerceIn(0f, 1f)
    val clampedVelocity = velocityFactor.coerceIn(0f, 1f)
    val targetScale = (HapticEngine.MIN_DRAG_SCALE + clampedDepth * 0.08f + clampedVelocity * 0.06f)
      .coerceIn(HapticEngine.MIN_DRAG_SCALE, HapticEngine.MAX_PAD_DRAG_SCALE)

    playDragBucket(targetScale)
  }

  /** The ends of a slider or of the color pad. */
  fun bookend(upper: Boolean) {
    lastDragTickMs = SystemClock.uptimeMillis()
    val effect: (HapticEngine) -> VibrationEffect? = if (upper) ({ it.upperBookendEffect }) else ({ it.lowerBookendEffect })
    val fallback = if (upper) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CLOCK_TICK
    playOrFallback(effect, fallback)
  }

  /** A row has reached its first or last item. */
  fun rowEnd() {
    playStrong({ it.rowEndEffect }, HapticFeedbackConstants.CONFIRM)
  }

  /** Moving into another family of cards: deeper than [segmentTick], so it can be told apart without looking. Rails use [segmentTick] instead, as their other ticks are lighter. */
  fun familyTick() {
    if (SystemClock.uptimeMillis() < strongUntilMs) return
    playStrong({ it.familyEffect }, HapticFeedbackConstants.CLOCK_TICK)
  }

  /** Picking one of several: a tab, a preset, a network, a remix. */
  fun segmentTick() = playSegment { it.lightTickEffect }

  /** A swatch on a ruler. The faint marks leading up to it take the edge off, so it is a little stronger than [segmentTick]. */
  fun rulerTick() = playSegment { it.rulerTickEffect }

  private fun playSegment(effect: (HapticEngine) -> VibrationEffect?) {
    val now = SystemClock.uptimeMillis()
    if (now < strongUntilMs || now - lastSegmentTickMs < MIN_SEGMENT_TICK_INTERVAL_MS) return
    lastSegmentTickMs = now
    lastDragTickMs = now
    playOrFallback(effect, HapticFeedbackConstants.CLOCK_TICK)
  }

  /** One card on the rail, where many pass in a short drag: lighter than [segmentTick], and never closer together than can be felt. */
  fun railTick() {
    val now = SystemClock.uptimeMillis()
    if (now < strongUntilMs || now - lastDragTickMs < (sharedEngine?.minSliderTickIntervalMs ?: HapticEngine.MIN_SLIDER_TICK_INTERVAL_MS)) return
    lastDragTickMs = now
    playOrFallback({ it.railTickEffect }, HapticFeedbackConstants.CLOCK_TICK)
  }

  /** Something opens, shows itself or switches on. [toggleOff] is its softer return. */
  fun toggleOn() {
    playOrFallback({ it.lightTickEffect }, HapticFeedbackConstants.CLOCK_TICK)
  }

  fun toggleOff() {
    playOrFallback({ it.toggleOffEffect }, HapticFeedbackConstants.CLOCK_TICK)
  }

  /** A gesture has gone far enough to count: the card turns over, the decks fold. */
  fun threshold() {
    playStrong({ it.thresholdEffect }, HapticFeedbackConstants.CONFIRM)
  }

  /** Something held tight gives way a little: stronger the more it is under [strain], from 0 to 1. */
  fun strainTick(strain: Float) {
    val now = SystemClock.uptimeMillis()
    if (now < strongUntilMs || now - lastDragTickMs < (sharedEngine?.minSliderTickIntervalMs ?: HapticEngine.MIN_SLIDER_TICK_INTERVAL_MS)) return
    lastDragTickMs = now
    playOrFallback({ it.strainEffects[(strain.coerceIn(0f, 1f) * it.strainEffects.lastIndex).roundToInt()] }, HapticFeedbackConstants.CLOCK_TICK)
  }

  /** What was held tight comes loose at once. The strongest of all. */
  fun breakaway() {
    playStrong({ it.breakawayEffect }, HapticFeedbackConstants.CONFIRM)
  }

  /** Something is done that a tap cannot simply undo, such as a reset or locking up. */
  fun confirm() {
    playStrong({ it.confirmEffect }, HapticFeedbackConstants.CONFIRM)
  }

  private fun playStrong(effect: (HapticEngine) -> VibrationEffect?, fallbackConstant: Int) {
    val now = SystemClock.uptimeMillis()
    lastDragTickMs = now
    strongUntilMs = now + STRONG_EFFECT_MS
    playOrFallback(effect, fallbackConstant)
  }

  private fun playDragBucket(scale: Float) {
    if (!view.isHapticFeedbackEnabled) return
    hapticThread.execute { sharedEngine?.let { it.play(it.dragTexture(scale)) } }
  }

  private fun playOrFallback(effect: (HapticEngine) -> VibrationEffect?, fallbackConstant: Int) {
    if (!view.isHapticFeedbackEnabled) return
    val engine = sharedEngine
    if (engine != null && !engine.canPlay(effect(engine))) {
      view.performHapticFeedback(fallbackConstant)
      return
    }
    hapticThread.execute {
      val ready = sharedEngine ?: return@execute
      if (ready.canPlay(effect(ready))) ready.play(effect(ready)) else view.post { view.performHapticFeedback(fallbackConstant) }
    }
  }
}

private const val MIN_SEGMENT_TICK_INTERVAL_MS = 32L
private const val STRONG_EFFECT_MS = 70L

// What this phone can play, asked once per app start.
private class HapticEngine(context: Context) {
  private val vibrator: Vibrator? = context.getSystemService(VibratorManager::class.java)?.defaultVibrator?.takeIf { it.hasVibrator() }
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
  val minSliderTickIntervalMs = if (isOplusOneShotFallback) OPLUS_SLIDER_TICK_INTERVAL_MS else MIN_SLIDER_TICK_INTERVAL_MS
  val minPadTickIntervalMs = if (isOplusOneShotFallback) OPLUS_PAD_TICK_INTERVAL_MS else MIN_PAD_TICK_INTERVAL_MS

  // Pre-compose quantized drag-texture buckets once so 120Hz drags allocate zero objects per tick.
  private val dragTextureBuckets: Array<VibrationEffect?> = Array(DRAG_BUCKET_COUNT) { index ->
    val t = index.toFloat() / (DRAG_BUCKET_COUNT - 1)
    val scale = MIN_DRAG_SCALE + t * (MAX_DRAG_SCALE - MIN_DRAG_SCALE)
    composeDragTexture(scale)
  }

  val grabEffect = composeDragTexture(0.12f)
  // Tuned by hand on the Find X9: 170 was too faint to notice, and the system's own click is audible, which tires on every card.
  val lightTickEffect = composeTick(0.24f, oplusAmplitude = 215)
  val toggleOffEffect = composeTick(0.20f, oplusAmplitude = 170)
  val rulerTickEffect = composeTick(0.30f, oplusAmplitude = 245)
  val railTickEffect = composeTick(0.16f, oplusAmplitude = 145)
  val lowerBookendEffect = composeClick(0.22f, oplusAmplitude = 205)
  val familyEffect = composeThud(0.22f, oplusAmplitude = 122)
  val thresholdEffect = composeThud(0.42f, oplusAmplitude = 190)
  val rowEndEffect = composeThud(0.30f, oplusAmplitude = 135)
  val upperBookendEffect = composeClick(0.42f, oplusAmplitude = 230)
  val confirmEffect = composeThud(0.50f, oplusAmplitude = 225)
  val breakawayEffect = composeThud(0.80f, oplusAmplitude = 255)
  val strainEffects = Array(6) { step -> composeTick(0.12f + 0.05f * step, oplusAmplitude = 125 + 24 * step) }

  fun canPlay(effect: VibrationEffect?): Boolean = vibrator != null && effect != null

  fun play(effect: VibrationEffect?) {
    if (effect != null) vibrator?.vibrate(effect, touchAttributes)
  }

  fun dragTexture(scale: Float): VibrationEffect? {
    val normalized = ((scale - MIN_DRAG_SCALE) / (MAX_DRAG_SCALE - MIN_DRAG_SCALE)).coerceIn(0f, 1f)
    return dragTextureBuckets[(normalized * (DRAG_BUCKET_COUNT - 1)).roundToInt().coerceIn(0, DRAG_BUCKET_COUNT - 1)]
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

  // ColorOS picks its waveform by length: up to about 10 ms is a small tick, from 20 ms a deeper knock.
  private fun composeThud(scale: Float, oplusAmplitude: Int): VibrationEffect? =
    if (isOplusOneShotFallback) VibrationEffect.createOneShot(OPLUS_THUD_MS, oplusAmplitude) else composeClick(scale)

  private fun composeTick(scale: Float, oplusAmplitude: Int? = null): VibrationEffect? {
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
        val oplusAmp = oplusAmplitude ?: (OPLUS_TICK_BASE_AMP + clamped * OPLUS_TICK_SPAN_AMP).roundToInt().coerceIn(1, 255)
        VibrationEffect.createOneShot(4L, oplusAmp)
      }

      else -> null
    }
  }

  private fun composeClick(scale: Float, oplusAmplitude: Int? = null): VibrationEffect? {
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
        val oplusAmp = oplusAmplitude ?: (OPLUS_CLICK_BASE_AMP + clamped * OPLUS_CLICK_SPAN_AMP).roundToInt().coerceIn(1, 255)
        VibrationEffect.createOneShot(5L, oplusAmp)
      }

      else -> null
    }
  }

  companion object {
    const val MIN_SLIDER_TICK_INTERVAL_MS = 28L
    const val MIN_PAD_TICK_INTERVAL_MS = 32L
    const val OPLUS_SLIDER_TICK_INTERVAL_MS = 42L
    const val OPLUS_PAD_TICK_INTERVAL_MS = 44L
    const val DRAG_BUCKET_COUNT = 12
    const val MIN_DRAG_SCALE = 0.06f
    const val MAX_PAD_DRAG_SCALE = 0.20f
    const val MAX_DRAG_SCALE = 0.26f
    const val PROGRESS_SCALE_SPAN = 0.13f
    const val VELOCITY_SCALE_SPAN = 0.07f
    const val OPLUS_THUD_MS = 20L
    const val OPLUS_MIN_DRAG_AMP = 82f
    const val OPLUS_MAX_DRAG_AMP = 136f
    const val OPLUS_TICK_BASE_AMP = 92f
    const val OPLUS_TICK_SPAN_AMP = 115f
    const val OPLUS_CLICK_BASE_AMP = 100f
    const val OPLUS_CLICK_SPAN_AMP = 160f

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
