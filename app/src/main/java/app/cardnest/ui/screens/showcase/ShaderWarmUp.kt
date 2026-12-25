package app.cardnest.ui.screens.showcase

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import app.cardnest.ui.components.card.CARD_SLAB_THICKNESS
import app.cardnest.ui.components.card.CardSlabEdgeLayer
import app.cardnest.ui.components.card.CardSurfaceSpec
import app.cardnest.ui.components.card.EngravingMask
import app.cardnest.ui.components.card.MOOD_PAD_AGSL
import app.cardnest.ui.components.card.ShaderCacheGuard
import app.cardnest.ui.components.card.SlabPose
import app.cardnest.ui.components.card.engravedMark
import app.cardnest.ui.components.card.finishSpecimenSurface
import app.cardnest.ui.components.card.staticCardShaderSurface
import app.cardnest.ui.motion.MorphPolygonShape
import kotlinx.coroutines.delay

private const val START_DELAY_MS = 1_100L
private const val STEP_GAP_MS = 60L

// About the size of a real card: small shapes are drawn another way.
private val SAMPLE_WIDTH = 170.dp
private val SAMPLE_HEIGHT = 107.dp

// Android writes compiled shaders to disk a few seconds after the last new one.
private const val SAVE_DELAY_MS = 6_000L
private const val SAMPLES = 10

// The phone builds a separate version for each of these: flat, inside a fading layer, resized, and both.
private const val WAYS_DRAWN = 4

/**
 * The phone compiles each card shader the first time it is drawn, up to a tenth of a second for one, and keeps the result. So
 * once after each update, every shader is drawn here ahead of its first real use: a speck each, one at a time, only while
 * nothing moves. Place this under the opaque room, where it cannot be seen.
 */
@Composable
internal fun ShaderWarmUp(spec: CardSurfaceSpec, isAtRest: () -> Boolean) {
  val isCold = remember { ShaderCacheGuard.isCold }
  if (!isCold) return

  val context = LocalContext.current
  var step by remember { mutableIntStateOf(-1) }
  LaunchedEffect(Unit) {
    delay(START_DELAY_MS)
    for (next in 0 until SAMPLES * WAYS_DRAWN) {
      while (!isAtRest()) delay(STEP_GAP_MS)
      step = next
      repeat(2) { withFrameNanos {} }
      delay(STEP_GAP_MS)
    }
    step = -1
    delay(SAVE_DELAY_MS)
    ShaderCacheGuard.markWarm(context)
  }

  if (step < 0) return
  val way = step % WAYS_DRAWN
  Box(
    Modifier.size(SAMPLE_WIDTH, SAMPLE_HEIGHT).graphicsLayer {
      if (way == 1 || way == 3) {
        compositingStrategy = CompositingStrategy.Offscreen
        alpha = 0.9f
      }
      if (way >= 2) {
        scaleX = 0.937f
        scaleY = 0.937f
        rotationZ = 2f
      }
    },
  ) {
    key(step) { Sample(step / WAYS_DRAWN, spec) }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Sample(index: Int, spec: CardSurfaceSpec) {
  val density = LocalDensity.current.density
  when (index) {
    0 -> Spacer(Modifier.fillMaxSize().staticCardShaderSurface(spec, { Offset.Zero }))

    1 -> {
      val mask = remember { EngravingMask(Bitmap.createBitmap(48, 24, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }, Offset.Zero) }
      Spacer(Modifier.fillMaxSize().engravedMark({ mask }, spec, { Offset.Zero }, 16.dp, { 1f }, { 1f }, { 0f }, { Color.Black }, { 0f }))
    }

    2, 3 -> {
      val morph = remember { Morph(MaterialShapes.Square, MaterialShapes.Cookie9Sided) }
      Spacer(
        Modifier
          .size(72.dp)
          .graphicsLayer {
            clip = true
            shape = if (index == 2) MorphPolygonShape(morph, 0f) else MorphPolygonShape(morph, 1f, 12f)
          }
          .finishSpecimenSurface(spec, { Offset.Zero }),
      )
    }

    4 -> {
      val shader = remember { RuntimeShader(MOOD_PAD_AGSL) }
      Spacer(
        Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).drawBehind {
          shader.setFloatUniform("uSize", size.width, size.height)
          shader.setFloatUniform("uPigment", 0.5f)
          drawRect(ShaderBrush(shader))
        },
      )
    }

    5 -> CardSlabEdgeLayer(
      cornerRadius = 16.dp,
      thickness = CARD_SLAB_THICKNESS,
      surfaceSpec = spec,
      poseProvider = { SlabPose(rotationXDeg = 4f, rotationYDeg = 40f, scale = 1f, cameraDistance = 12f * density) },
      tiltProvider = { Offset.Zero },
      liveColorsProvider = null,
    )

    6 -> PressedSample(RoundedCornerShape(12.dp))
    7 -> PressedSample(CircleShape)
    8 -> PressedSample(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 4.dp, bottomEnd = 4.dp))

    // A turning card: its face is drawn flat, then turned as a picture.
    9 -> Spacer(
      Modifier
        .fillMaxSize()
        .graphicsLayer {
          compositingStrategy = CompositingStrategy.Offscreen
          rotationY = 40f
          rotationX = 4f
          cameraDistance = 12f * density
        }
        .background(Color.Gray, RoundedCornerShape(16.dp)),
    )
  }
}

// The ripple of a pressed button is a shader too.
@Composable
private fun PressedSample(shape: Shape) {
  val interactions = remember { MutableInteractionSource() }
  LaunchedEffect(Unit) { interactions.emit(PressInteraction.Press(Offset(4f, 4f))) }
  Spacer(
    Modifier
      .fillMaxSize()
      .graphicsLayer { colorFilter = ColorFilter.colorMatrix(controlColorMatrix(Color.Gray, Color.White, Color.White, Color.Black)) }
      .clip(shape)
      .background(Color.Black)
      .indication(interactions, ripple()),
  )
}
