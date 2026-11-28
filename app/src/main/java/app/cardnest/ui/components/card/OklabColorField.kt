package app.cardnest.ui.components.card

import android.graphics.RuntimeShader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.intellij.lang.annotations.Language

@Language("AGSL")
private const val ORBITAL_WHEEL_AGSL = """
uniform float2 uSize;
uniform float uTone;

float3 oklabToLinear(float3 lab) {
  float l_ = lab.x + 0.3963377774 * lab.y + 0.2158037573 * lab.z;
  float m_ = lab.x - 0.1055613458 * lab.y - 0.0638541728 * lab.z;
  float s_ = lab.x - 0.0894841775 * lab.y - 1.2914855480 * lab.z;
  float l = l_ * l_ * l_;
  float m = m_ * m_ * m_;
  float s = s_ * s_ * s_;
  return float3(
    +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
    -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
    -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
  );
}

float3 linearToSrgb(float3 c) {
  return pow(max(c, float3(1e-6)), float3(1.0 / 2.2));
}

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 d = (fragCoord / res) * 2.0 - 1.0;
  float r = min(length(d), 1.0);
  float angle = atan(d.y, d.x);
  float t = clamp(uTone, 0.0, 1.0);

  float lightness = clamp(0.22 + t * 0.68 - r * 0.06 * (1.0 - t), 0.14, 0.94);
  float toneBell = clamp(sin((0.15 + t * 0.75) * 3.14159265), 0.18, 1.0);
  float chroma = pow(max(r, 1e-6), 1.15) * 0.135 * toneBell;

  float3 lab = float3(lightness, chroma * cos(angle), chroma * sin(angle));
  float3 rgb = linearToSrgb(oklabToLinear(lab));
  return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
}
"""

fun defaultOrbitalNodes(count: Int): List<Offset> = when (count) {
  1 -> listOf(Offset(0.32f, -0.34f))
  2 -> listOf(Offset(-0.46f, 0.38f), Offset(0.56f, -0.32f))
  else -> listOf(Offset(-0.48f, 0.44f), Offset(0.58f, -0.24f), Offset(-0.18f, -0.58f))
}

fun orbitalNodesToCardColors(nodes: List<Offset>, tone: Float): List<Long> {
  if (nodes.isEmpty()) return listOf(0xFF0B0D14, 0xFF242B3A, 0xFF7B8AA6)

  val t = tone.coerceIn(0f, 1f)
  val rawColors = if (nodes.size == 1) {
    val n = nodes.first()
    val deep = CardPresets.sampleOrbitalWheel(n.x * 0.65f, n.y * 0.65f, (t - 0.24f).coerceIn(0f, 1f))
    val mid = CardPresets.sampleOrbitalWheel(n.x, n.y, t)
    val glow = CardPresets.sampleOrbitalWheel(n.x * 0.85f, n.y * 0.85f, (t + 0.28f).coerceIn(0f, 1f))
    listOf(deep, mid, glow)
  } else if (nodes.size == 2) {
    val c0 = CardPresets.sampleOrbitalWheel(nodes[0].x, nodes[0].y, (t - 0.16f).coerceIn(0f, 1f))
    val c1 = CardPresets.sampleOrbitalWheel((nodes[0].x + nodes[1].x) * 0.5f, (nodes[0].y + nodes[1].y) * 0.5f, t)
    val c2 = CardPresets.sampleOrbitalWheel(nodes[1].x, nodes[1].y, (t + 0.20f).coerceIn(0f, 1f))
    listOf(c0, c1, c2)
  } else {
    val c0 = CardPresets.sampleOrbitalWheel(nodes[0].x, nodes[0].y, (t - 0.18f).coerceIn(0f, 1f))
    val c1 = CardPresets.sampleOrbitalWheel(nodes[1].x, nodes[1].y, t)
    val c2 = CardPresets.sampleOrbitalWheel(nodes[2].x, nodes[2].y, (t + 0.22f).coerceIn(0f, 1f))
    listOf(c0, c1, c2)
  }

  return rawColors.map { it.toArgb().toLong() and 0xFFFFFFFFL }
}

@Composable
fun ArcOrbitalColorWheel(nodes: List<Offset>, tone: Float, borderColor: Color, modifier: Modifier = Modifier, onNodesChange: (List<Offset>) -> Unit) {
  val haptics = LocalHapticFeedback.current
  val currentNodes by rememberUpdatedState(nodes)
  val currentTone by rememberUpdatedState(tone)
  val currentOnChange by rememberUpdatedState(onNodesChange)
  var draggedIndex by remember { mutableIntStateOf(-1) }

  val shader = remember { RuntimeShader(ORBITAL_WHEEL_AGSL) }
  val brush = remember(shader) { ShaderBrush(shader) }

  fun clampToWheel(raw: Offset): Offset {
    val dist = hypot(raw.x, raw.y)
    return if (dist <= 0.88f) raw else Offset(raw.x / dist * 0.88f, raw.y / dist * 0.88f)
  }

  fun toUnitCoord(pos: Offset, width: Int, height: Int): Offset {
    val nx = (pos.x / width.coerceAtLeast(1)) * 2f - 1f
    val ny = (pos.y / height.coerceAtLeast(1)) * 2f - 1f
    return clampToWheel(Offset(nx, ny))
  }

  fun updateNode(index: Int, unitPos: Offset) {
    val updated = currentNodes.toMutableList()
    if (index in updated.indices) {
      updated[index] = unitPos
      currentOnChange(updated)
    }
  }

  val tapModifier = Modifier.pointerInput(Unit) {
    detectTapGestures { pos ->
      val unitPos = toUnitCoord(pos, size.width, size.height)
      val nearest = findNearestOrbitalIndex(currentNodes, unitPos)
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      updateNode(nearest, unitPos)
    }
  }

  val dragModifier = Modifier.pointerInput(Unit) {
    detectDragGestures(
      onDragStart = { start ->
        val unitPos = toUnitCoord(start, size.width, size.height)
        draggedIndex = findNearestOrbitalIndex(currentNodes, unitPos)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        updateNode(draggedIndex, unitPos)
      },
      onDragEnd = { draggedIndex = -1 },
      onDragCancel = { draggedIndex = -1 },
      onDrag = { change, _ ->
        change.consume()
        val unitPos = toUnitCoord(change.position, size.width, size.height)
        if (draggedIndex >= 0) {
          updateNode(draggedIndex, unitPos)
        }
      },
    )
  }

  val wheelModifier = modifier
    .clip(CircleShape)
    .border(1.5.dp, borderColor, CircleShape)
    .drawBehind {
      if (size.width <= 0f || size.height <= 0f) return@drawBehind
      shader.setFloatUniform("uSize", size.width, size.height)
      shader.setFloatUniform("uTone", currentTone)
      drawRect(brush)
    }
    .then(tapModifier)
    .then(dragModifier)

  Box(wheelModifier) {
    Canvas(Modifier.fillMaxSize()) {
      val halfW = size.width * 0.5f
      val halfH = size.height * 0.5f
      val pts = nodes.map { Offset(halfW + it.x * halfW, halfH + it.y * halfH) }

      if (pts.size >= 2) {
        val geometry = Path().apply {
          moveTo(pts[0].x, pts[0].y)
          for (i in 1 until pts.size) {
            lineTo(pts[i].x, pts[i].y)
          }
          if (pts.size == 3) close()
        }

        drawPath(
          path = geometry,
          color = Color.White.copy(alpha = 0.62f),
          style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }

      nodes.forEachIndexed { index, node ->
        val center = pts[index]
        val isActive = draggedIndex == index
        val outerR = if (isActive) 13.5.dp.toPx() else 10.5.dp.toPx()
        val innerR = if (isActive) 9.5.dp.toPx() else 7.dp.toPx()
        val dotColor = CardPresets.sampleOrbitalWheel(node.x, node.y, tone)

        drawCircle(
          color = Color.Black.copy(alpha = 0.28f),
          radius = outerR + 2.dp.toPx(),
          center = Offset(center.x, center.y + 1.5.dp.toPx()),
        )

        drawCircle(
          color = Color.White.copy(alpha = 0.96f),
          radius = outerR,
          center = center,
        )

        drawCircle(
          color = dotColor,
          radius = innerR,
          center = center,
        )
      }
    }
  }
}

@Composable
fun VerticalTonePill(tone: Float, accentColor: Color, borderColor: Color, modifier: Modifier = Modifier, onToneChange: (Float) -> Unit) {
  val haptics = LocalHapticFeedback.current
  val currentOnChange by rememberUpdatedState(onToneChange)
  val pillShape = RoundedCornerShape(22.dp)

  fun updateFromY(y: Float, height: Int) {
    val newTone = (1f - (y / height.coerceAtLeast(1))).coerceIn(0f, 1f)
    currentOnChange(newTone)
  }

  val pillModifier = modifier
    .clip(pillShape)
    .border(1.dp, borderColor, pillShape)
    .drawBehind {
      val grad = Brush.verticalGradient(
        colors = listOf(Color(0xFFF3ECE1), accentColor, Color(0xFF0E1118)),
      )

      drawRect(grad)
    }
    .pointerInput(Unit) {
      detectTapGestures { pos ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        updateFromY(pos.y, size.height)
      }
    }
    .pointerInput(Unit) {
      detectDragGestures(
        onDragStart = { pos ->
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          updateFromY(pos.y, size.height)
        },
        onDrag = { change, _ ->
          change.consume()
          updateFromY(change.position.y, size.height)
        },
      )
    }

  Box(pillModifier) {
    Canvas(Modifier.fillMaxSize()) {
      val thumbY = (1f - tone.coerceIn(0f, 1f)) * (size.height - 20.dp.toPx()) + 10.dp.toPx()
      val center = Offset(size.width * 0.5f, thumbY)

      drawCircle(
        color = Color.Black.copy(alpha = 0.25f),
        radius = 10.dp.toPx(),
        center = Offset(center.x, center.y + 1.5.dp.toPx()),
      )

      drawCircle(
        color = Color.White,
        radius = 8.5.dp.toPx(),
        center = center,
      )
    }
  }
}

private fun findNearestOrbitalIndex(nodes: List<Offset>, target: Offset): Int {
  if (nodes.isEmpty()) return 0

  var bestIndex = 0
  var bestDist = Float.MAX_VALUE

  nodes.forEachIndexed { index, node ->
    val d = hypot(node.x - target.x, node.y - target.y)
    if (d < bestDist) {
      bestDist = d
      bestIndex = index
    }
  }

  return bestIndex
}
