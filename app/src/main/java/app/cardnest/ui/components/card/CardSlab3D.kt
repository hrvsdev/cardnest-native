package app.cardnest.ui.components.card

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cardnest.domain.model.CardFinish
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import org.intellij.lang.annotations.Language

// Authentic metal credit card proportion (~0.8mm / 85.6mm ≈ 0.93% of card width -> ~3.0dp on mobile).
internal val CARD_SLAB_THICKNESS: Dp = 3.0.dp
internal const val CARD_CAMERA_DISTANCE_FACTOR = 15f
internal const val ANDROID_CAMERA_UNIT_PX = 72f

// 20 segments keep a 22dp corner within a tenth of a pixel of a true arc. The hull is rebuilt every flip frame, so more only costs time.
private const val CORNER_SEGMENTS = 20

// The face's own silhouette sits 1px inside its bounds. The slab behind it starts a little further in, so it shows only
// where its thickness really turns into view and never as an outline on all four sides.
private const val SLAB_INSET_PX = 1.5f

internal data class SlabPose(
  val rotationXDeg: Float,
  val rotationYDeg: Float,
  val scale: Float,
  val cameraDistance: Float,
)

internal data class FaceTransform(
  val translationX: Float,
  val translationY: Float,
  val scale: Float,
)

internal data class PerimeterPoint(
  val x: Float,
  val y: Float,
)

internal data class Point2D(
  val x: Float,
  val y: Float,
)

// Reusable primitive scratch buffers for zero-allocation 120fps convex hull construction.
internal class ConvexHullBuffer(maxPoints: Int) {
  var allX: FloatArray = FloatArray(maxPoints)
  var allY: FloatArray = FloatArray(maxPoints)
  var sortedIdx: IntArray = IntArray(maxPoints)
  var hullIdx: IntArray = IntArray(maxPoints + 1)
  var hullCount: Int = 0

  fun ensureCapacity(required: Int) {
    if (allX.size >= required) return
    allX = FloatArray(required)
    allY = FloatArray(required)
    sortedIdx = IntArray(required)
    hullIdx = IntArray(required + 1)
  }
}

internal object CardSlabProjection {
  fun buildPerimeter(width: Float, height: Float, cornerRadius: Float): List<PerimeterPoint> {
    if (width <= 0f || height <= 0f) return emptyList()

    val hw = width * 0.5f
    val hh = height * 0.5f
    val r = cornerRadius.coerceIn(0f, minOf(hw, hh))
    val points = ArrayList<PerimeterPoint>(CORNER_SEGMENTS * 4 + 4)

    val corners = arrayOf(
      floatArrayOf(hw - r, -hh + r, -PI.toFloat() * 0.5f, 0f),
      floatArrayOf(hw - r, hh - r, 0f, PI.toFloat() * 0.5f),
      floatArrayOf(-hw + r, hh - r, PI.toFloat() * 0.5f, PI.toFloat()),
      floatArrayOf(-hw + r, -hh + r, PI.toFloat(), PI.toFloat() * 1.5f),
    )

    for (corner in corners) {
      val cx = corner[0]
      val cy = corner[1]
      val start = corner[2]
      val end = corner[3]

      for (i in 0..CORNER_SEGMENTS) {
        val t = i.toFloat() / CORNER_SEGMENTS
        val a = start + (end - start) * t
        points.add(PerimeterPoint(cx + cos(a) * r, cy + sin(a) * r))
      }
    }

    return points
  }

  // Matches Android RenderNode / Sk3DView conventions in screen space (+X right, +Y down, +Z into screen):
  // - Positive rotationX tilts TOP closer (-Z) and BOTTOM farther (+Z).
  // - Positive rotationY tilts LEFT closer (-Z) and RIGHT farther (+Z).
  fun computeFaceTransform(zLocal: Float, pose: SlabPose, cameraDistPx: Float = pose.cameraDistance * ANDROID_CAMERA_UNIT_PX): FaceTransform {
    val rx = pose.rotationXDeg * (PI.toFloat() / 180f)
    val ry = pose.rotationYDeg * (PI.toFloat() / 180f)
    val cosX = cos(rx)
    val sinX = sin(rx)
    val cosY = cos(ry)
    val sinY = sin(ry)

    val x1 = -zLocal * sinY
    val z1 = zLocal * cosY
    val y2 = -z1 * sinX
    val z2 = z1 * cosX

    val tx = x1 * pose.scale
    val ty = y2 * pose.scale
    val tz = z2 * pose.scale

    val d = max(cameraDistPx, 1f)
    val persp = d / max(d + tz, 1f)

    return FaceTransform(
      translationX = tx * persp,
      translationY = ty * persp,
      scale = pose.scale * persp,
    )
  }

  // Displaces BOTH front (-halfT) and back (+halfT) perimeters symmetrically from the z=0 center
  // plane using true per-vertex 3D perspective depth, so the extruded slab silhouette is completely
  // invariant to isShowingBack across 90° and 270° flip transitions with zero silhouette jump.
  fun computeSymmetric3DPerimeters(perimeter: List<PerimeterPoint>, centerPts: FloatArray, outFrontPts: FloatArray, outBackPts: FloatArray, halfThicknessPx: Float, pose: SlabPose, cameraDistPx: Float) {
    val count = perimeter.size
    if (count == 0 || centerPts.size < count * 2 || outFrontPts.size < count * 2 || outBackPts.size < count * 2) return

    val rx = pose.rotationXDeg * (PI.toFloat() / 180f)
    val ry = pose.rotationYDeg * (PI.toFloat() / 180f)
    val cosX = cos(rx)
    val sinX = sin(rx)
    val cosY = cos(ry)
    val sinY = sin(ry)
    val s = pose.scale
    val d = max(cameraDistPx, 1f)

    // True 3D local Z-offset vector for +halfT (front uses -offset, back uses +offset).
    val zx = -halfThicknessPx * sinY
    val zz1 = halfThicknessPx * cosY
    val zy = -zz1 * sinX
    val zz = zz1 * cosX

    for (i in 0 until count) {
      val p = perimeter[i]

      // Plane point (p.x, p.y, 0) rotated by Ry then Rx.
      val px1 = p.x * cosY
      val pz1 = p.x * sinY
      val py2 = p.y * cosX - pz1 * sinX
      val pz2 = p.y * sinX + pz1 * cosX

      val x0 = px1 * s
      val y0 = py2 * s
      val z0 = pz2 * s
      val w0 = d / max(d + z0, 1f)
      val sx0 = x0 * w0
      val sy0 = y0 * w0

      // Front face at z = -halfThicknessPx
      val xF = (px1 - zx) * s
      val yF = (py2 - zy) * s
      val zF = (pz2 - zz) * s
      val wF = d / max(d + zF, 1f)

      // Back face at z = +halfThicknessPx
      val xB = (px1 + zx) * s
      val yB = (py2 + zy) * s
      val zB = (pz2 + zz) * s
      val wB = d / max(d + zB, 1f)

      val i2 = i * 2
      val cxPt = centerPts[i2]
      val cyPt = centerPts[i2 + 1]
      outFrontPts[i2] = cxPt + (xF * wF - sx0)
      outFrontPts[i2 + 1] = cyPt + (yF * wF - sy0)
      outBackPts[i2] = cxPt + (xB * wB - sx0)
      outBackPts[i2 + 1] = cyPt + (yB * wB - sy0)
    }
  }

  // Zero-allocation Andrew's monotone chain operating directly on reusable primitive arrays.
  fun computeConvexHullInPlace(frontPts: FloatArray, backPts: FloatArray, buffer: ConvexHullBuffer): Int {
    val countF = frontPts.size / 2
    val countB = backPts.size / 2
    val total = countF + countB
    if (total < 3) {
      buffer.hullCount = 0
      return 0
    }

    buffer.ensureCapacity(total)
    val allX = buffer.allX
    val allY = buffer.allY
    val sortedIdx = buffer.sortedIdx
    var n = 0

    for (i in 0 until countF) {
      val x = frontPts[i * 2]
      val y = frontPts[i * 2 + 1]
      if (x.isFinite() && y.isFinite()) {
        allX[n] = x
        allY[n] = y
        sortedIdx[n] = n
        n++
      }
    }
    for (i in 0 until countB) {
      val x = backPts[i * 2]
      val y = backPts[i * 2 + 1]
      if (x.isFinite() && y.isFinite()) {
        allX[n] = x
        allY[n] = y
        sortedIdx[n] = n
        n++
      }
    }
    if (n < 3) {
      buffer.hullCount = 0
      return 0
    }

    quickSortIndices(sortedIdx, allX, allY, 0, n - 1)

    val hull = buffer.hullIdx
    var k = 0

    // Lower hull
    for (i in 0 until n) {
      val p = sortedIdx[i]
      while (k >= 2 && crossIdx(allX, allY, hull[k - 2], hull[k - 1], p) <= 0f) {
        k--
      }
      hull[k++] = p
    }

    // Upper hull
    val lowerSize = k + 1
    for (i in n - 2 downTo 0) {
      val p = sortedIdx[i]
      while (k >= lowerSize && crossIdx(allX, allY, hull[k - 2], hull[k - 1], p) <= 0f) {
        k--
      }
      hull[k++] = p
    }

    val count = if (k > 1) k - 1 else k
    buffer.hullCount = count
    return count
  }

  private fun crossIdx(xs: FloatArray, ys: FloatArray, o: Int, a: Int, b: Int): Float {
    return (xs[a] - xs[o]) * (ys[b] - ys[o]) - (ys[a] - ys[o]) * (xs[b] - xs[o])
  }

  private fun quickSortIndices(idx: IntArray, xs: FloatArray, ys: FloatArray, low: Int, high: Int) {
    var l = low
    var h = high
    while (l < h) {
      if (h - l < 16) {
        insertionSortIndices(idx, xs, ys, l, h)
        return
      }

      val mid = (l + h) ushr 1
      val pivot = idx[mid]
      val px = xs[pivot]
      val py = ys[pivot]
      var i = l
      var j = h

      while (i <= j) {
        while (comparePoint(xs[idx[i]], ys[idx[i]], px, py) < 0) i++
        while (comparePoint(xs[idx[j]], ys[idx[j]], px, py) > 0) j--
        if (i <= j) {
          val tmp = idx[i]
          idx[i] = idx[j]
          idx[j] = tmp
          i++
          j--
        }
      }

      if (j - l < h - i) {
        if (l < j) quickSortIndices(idx, xs, ys, l, j)
        l = i
      } else {
        if (i < h) quickSortIndices(idx, xs, ys, i, h)
        h = j
      }
    }
  }

  private fun insertionSortIndices(idx: IntArray, xs: FloatArray, ys: FloatArray, low: Int, high: Int) {
    for (i in low + 1..high) {
      val key = idx[i]
      val kx = xs[key]
      val ky = ys[key]
      var j = i - 1
      while (j >= low && comparePoint(xs[idx[j]], ys[idx[j]], kx, ky) > 0) {
        idx[j + 1] = idx[j]
        j--
      }
      idx[j + 1] = key
    }
  }

  private fun comparePoint(ax: Float, ay: Float, bx: Float, by: Float): Int {
    return when {
      ax < bx -> -1
      ax > bx -> 1
      ay < by -> -1
      ay > by -> 1
      else -> 0
    }
  }

  // Pure-JVM projection helper for unit tests matching true-3D RenderNode perspective.
  fun projectSlabHull(perimeter: List<PerimeterPoint>, width: Float, height: Float, thicknessPx: Float, pose: SlabPose): List<Point2D> {
    val count = perimeter.size
    if (count < 4 || thicknessPx <= 0.01f) return emptyList()

    val cx = width * 0.5f
    val cy = height * 0.5f
    val halfT = thicknessPx * 0.5f
    val d = max(pose.cameraDistance * ANDROID_CAMERA_UNIT_PX, 1f)
    val rx = pose.rotationXDeg * (PI.toFloat() / 180f)
    val ry = pose.rotationYDeg * (PI.toFloat() / 180f)
    val cosX = cos(rx)
    val sinX = sin(rx)
    val cosY = cos(ry)
    val sinY = sin(ry)
    val s = pose.scale

    val centerPts = FloatArray(count * 2)
    val frontPts = FloatArray(count * 2)
    val backPts = FloatArray(count * 2)

    for (i in 0 until count) {
      val p = perimeter[i]
      val x1 = p.x * cosY
      val z1 = p.x * sinY
      val y2 = p.y * cosX - z1 * sinX
      val z2 = p.y * sinX + z1 * cosX
      val w = d / max(d + z2 * s, 1f)
      centerPts[i * 2] = cx + (x1 * s) * w
      centerPts[i * 2 + 1] = cy + (y2 * s) * w
    }

    computeSymmetric3DPerimeters(
      perimeter = perimeter,
      centerPts = centerPts,
      outFrontPts = frontPts,
      outBackPts = backPts,
      halfThicknessPx = halfT,
      pose = pose,
      cameraDistPx = d,
    )

    val buf = ConvexHullBuffer(count * 2)
    val hullCount = computeConvexHullInPlace(frontPts, backPts, buf)
    return List(hullCount) { i ->
      val idx = buf.hullIdx[i]
      Point2D(buf.allX[idx], buf.allY[idx])
    }
  }
}

@Language("AGSL")
internal const val CARD_SLAB_EDGE_AGSL = """
uniform float2 uSize;
uniform float2 uTilt;
uniform float uRotYRad;
uniform float uRotXRad;
uniform float uLightCard;
uniform float uFinishKind; // 0 = metallic/anodized, 1 = matte/ceramic, 2 = crystal/fluted glass
uniform float uColorCount;
uniform float3 uColor0;
uniform float3 uColor1;
uniform float3 uColor2;
uniform float3 uColor3;

float3 srgbToLinear(float3 c) {
  return pow(max(c, float3(0.0)), float3(2.2));
}

float3 linearToSrgb(float3 c) {
  return pow(max(c, float3(0.0)), float3(1.0 / 2.2));
}

float3 linearToOklab(float3 c) {
  float l = 0.4122214708 * c.r + 0.5363325363 * c.g + 0.0514459929 * c.b;
  float m = 0.2119034982 * c.r + 0.6806995451 * c.g + 0.1073969566 * c.b;
  float s = 0.0883024619 * c.r + 0.2817188376 * c.g + 0.6299787005 * c.b;
  float l_ = pow(max(l, 0.0), 1.0 / 3.0);
  float m_ = pow(max(m, 0.0), 1.0 / 3.0);
  float s_ = pow(max(s, 0.0), 1.0 / 3.0);
  return float3(
    0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_,
    1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_,
    0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_
  );
}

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

float3 sampleEdgeLab(float t) {
  float3 o0 = linearToOklab(srgbToLinear(uColor0));
  float3 o1 = linearToOklab(srgbToLinear(uColor1));
  float3 o2 = linearToOklab(srgbToLinear(uColor2));
  float3 o3 = linearToOklab(srgbToLinear(uColor3));
  t = clamp(t, 0.0, 1.0);
  float3 p2 = mix(o0, o1, t);
  float s3 = t * 2.0;
  float3 p3 = s3 < 1.0 ? mix(o0, o1, s3) : mix(o1, o2, s3 - 1.0);
  float s4 = t * 3.0;
  float3 p4 = s4 < 1.0 ? mix(o0, o1, s4) : (s4 < 2.0 ? mix(o1, o2, s4 - 1.0) : mix(o2, o3, s4 - 2.0));
  float w3 = clamp(uColorCount - 2.0, 0.0, 1.0);
  float w4 = clamp(uColorCount - 3.0, 0.0, 1.0);
  return mix(mix(p2, p3, w3), p4, w4);
}

half4 main(float2 fragCoord) {
  float2 res = max(uSize, float2(1.0));
  float2 uv = fragCoord / res;

  float flowT = clamp(uv.y * 0.78 + uv.x * 0.22, 0.0, 1.0);
  float3 lab = sampleEdgeLab(flowT);

  // High-contrast studio environment reflections sweeping dynamically along the machined rail.
  // Use x * x (never pow(x, 2.0)) so negative inputs stay strictly defined in AGSL/SkSL.
  float phase = sin(uRotYRad) * 0.34 + sin(uRotXRad) * 0.42 + uTilt.y * 0.32 + uTilt.x * 0.14;
  float v = uv.y + phase;

  float dKey = (v - 0.30) * 10.5;
  float dKeyCore = (v - 0.30) * 28.0;
  float dDark = (v - 0.56) * 7.5;
  float dFill = (v - 0.78) * 11.0;
  float dTop = (v - 0.06) * 12.0;

  float keyGlint = exp(-(dKey * dKey));
  float keyCore = exp(-(dKeyCore * dKeyCore));
  float darkHorizon = exp(-(dDark * dDark));
  float fillGlint = exp(-(dFill * dFill));
  float topRimCatch = exp(-(dTop * dTop)) * 0.70;

  // Smooth horizontal anisotropic brushed metal striation along the long edge (zero coarse pixel sand).
  float fineBrush = sin(uv.y * 190.0 + uRotYRad * 4.0) * 0.008 + sin(uv.y * 410.0) * 0.005;

  float3 outLab = lab;
  float3 specRgb = float3(1.0);
  float specBoost = 0.0;

  if (uFinishKind > 1.5) {
    outLab.x = clamp(lab.x * 1.08 + 0.05 - darkHorizon * 0.14 + keyGlint * 0.20 + fillGlint * 0.12 + topRimCatch * 0.10, 0.34, 0.94);
    outLab.yz = lab.yz * 1.22;
    specRgb = linearToSrgb(max(oklabToLinear(float3(0.97, lab.yz * 0.38)), float3(0.0)));
    specBoost = keyCore * 0.44 + fillGlint * 0.16 + topRimCatch * 0.12;
  } else if (uLightCard > 0.5) {
    float isMatte = step(0.5, uFinishKind);
    // The lower wall faces the lit table, so it glows in the card's own colour instead of going gray.
    float foot = smoothstep(0.88, 0.98, uv.y);
    float baseL = mix(clamp(lab.x * 0.88, 0.56, 0.86), clamp(lab.x * 0.86, 0.52, 0.82), isMatte);
    baseL = mix(baseL, clamp(lab.x * 1.01, 0.60, 0.97), foot);
    float darkDip = mix(0.24, 0.09, isMatte) * darkHorizon * (1.0 - foot);
    float lightLift = mix(0.22, 0.08, isMatte) * keyGlint + mix(0.14, 0.04, isMatte) * fillGlint + mix(0.12, 0.04, isMatte) * topRimCatch;
    outLab.x = clamp(baseL - darkDip + lightLift + fineBrush * (1.0 - isMatte), 0.56, 0.98);
    outLab.yz = lab.yz * mix(1.12, 1.02, isMatte);
    specRgb = linearToSrgb(max(oklabToLinear(float3(0.99, lab.yz * 0.22)), float3(0.0)));
    specBoost = mix(keyCore * 0.42 + fillGlint * 0.14 + topRimCatch * 0.10, keyCore * 0.08, isMatte);
  } else {
    float isMatte = step(0.5, uFinishKind);
    float baseL = mix(clamp(lab.x * 0.88 + 0.03, 0.18, 0.56), clamp(lab.x * 0.82 + 0.02, 0.16, 0.48), isMatte);
    float darkDip = mix(0.16, 0.06, isMatte) * darkHorizon;
    float lightLift = mix(0.28, 0.09, isMatte) * keyGlint + mix(0.16, 0.05, isMatte) * fillGlint + mix(0.14, 0.04, isMatte) * topRimCatch;
    outLab.x = clamp(baseL - darkDip + lightLift + fineBrush * (1.0 - isMatte), 0.10, 0.86);
    outLab.yz = lab.yz * mix(1.08, 1.00, isMatte);
    specRgb = linearToSrgb(max(oklabToLinear(float3(0.96, lab.yz * 0.42)), float3(0.0)));
    specBoost = mix(keyCore * 0.46 + fillGlint * 0.16 + topRimCatch * 0.12, keyCore * 0.08, isMatte);
  }

  float3 srgb = linearToSrgb(max(oklabToLinear(outLab), float3(0.0)));
  srgb = clamp(srgb + specRgb * specBoost, 0.0, 1.0);
  return half4(half3(srgb), 1.0);
}
"""

private class SlabRenderCache {
  var size: Size = Size.Zero
  var calibratedCamDist: Float = -1f
  var calibratedDistPx: Float = 0f
  var points: List<PerimeterPoint> = emptyList()
  var localPts: FloatArray = FloatArray(0)
  var centerPts: FloatArray = FloatArray(0)
  var frontPts: FloatArray = FloatArray(0)
  var backPts: FloatArray = FloatArray(0)
  val hullBuffer: ConvexHullBuffer = ConvexHullBuffer((CORNER_SEGMENTS * 4 + 4) * 2)
  val probeNode: RenderNode = RenderNode("CardSlab3DProbe")
  val matrix: AndroidMatrix = AndroidMatrix()
  val matrixValues: FloatArray = FloatArray(9)
  val nativeHullPath: AndroidPath = AndroidPath()
  val edgeShader: RuntimeShader = RuntimeShader(CARD_SLAB_EDGE_AGSL)
  val edgePaint: AndroidPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    style = AndroidPaint.Style.FILL
    shader = edgeShader
  }
}

internal fun calibrateAndroidCameraDistancePx(cacheNode: RenderNode, matrix: AndroidMatrix, values: FloatArray, width: Float, height: Float, cameraDistance: Float): Float {
  val wInt = width.roundToInt().coerceAtLeast(1)
  val hInt = height.roundToInt().coerceAtLeast(1)
  val cx = width * 0.5f
  val cy = height * 0.5f

  cacheNode.setPosition(0, 0, wInt, hInt)
  cacheNode.pivotX = cx
  cacheNode.pivotY = cy
  cacheNode.cameraDistance = cameraDistance
  cacheNode.rotationX = 0f
  cacheNode.rotationY = 30f
  cacheNode.scaleX = 1f
  cacheNode.scaleY = 1f
  cacheNode.translationX = 0f
  cacheNode.translationY = 0f
  cacheNode.getMatrix(matrix)
  matrix.getValues(values)

  // Projective w(x, y) = v[6]*x + v[7]*y + v[8]. Slope along X normalized at pivot is sin(30°) / D_px.
  val wCenter = values[6] * cx + values[7] * cy + values[8]
  val slope = if (abs(wCenter) > 1e-6f) abs(values[6] / wCenter) else 0f
  return if (slope > 1e-7f) {
    sin(30f * (PI.toFloat() / 180f)) / slope
  } else {
    cameraDistance * ANDROID_CAMERA_UNIT_PX
  }
}

@Composable
internal fun CardSlabEdgeLayer(cornerRadius: Dp, thickness: Dp, surfaceSpec: CardSurfaceSpec, poseProvider: () -> SlabPose, tiltProvider: () -> Offset, liveColorsProvider: (() -> List<Color>?)?, modifier: Modifier = Modifier) {
  val cache = remember { SlabRenderCache() }

  Canvas(modifier.fillMaxSize()) {
    if (size.width <= 0f || size.height <= 0f) return@Canvas

    val pose = poseProvider()
    val normY = ((pose.rotationYDeg % 180f) + 180f) % 180f
    val flatY = minOf(normY, 180f - normY)
    // The phone's own tilt moves a resting card by a few degrees, so the wall eases in rather than switching on.
    // Check exposure before matrix/perimeter/hull work so flat resting frames skip everything cleanly.
    val exposure = smoothstep01((abs(pose.rotationXDeg) + flatY - 0.5f) / 7.5f)
    if (exposure <= 0.005f) return@Canvas

    if (cache.size != size || cache.points.isEmpty()) {
      val pts = CardSlabProjection.buildPerimeter(
        width = size.width - SLAB_INSET_PX * 2f,
        height = size.height - SLAB_INSET_PX * 2f,
        cornerRadius = cornerRadius.toPx() - SLAB_INSET_PX,
      )
      val cx = size.width * 0.5f
      val cy = size.height * 0.5f
      val local = FloatArray(pts.size * 2)
      for (i in pts.indices) {
        local[i * 2] = cx + pts[i].x
        local[i * 2 + 1] = cy + pts[i].y
      }
      cache.size = size
      cache.points = pts
      cache.localPts = local
      cache.centerPts = FloatArray(pts.size * 2)
      cache.frontPts = FloatArray(pts.size * 2)
      cache.backPts = FloatArray(pts.size * 2)
      cache.calibratedCamDist = -1f
    }

    if (cache.calibratedCamDist != pose.cameraDistance) {
      cache.calibratedDistPx = calibrateAndroidCameraDistancePx(
        cacheNode = cache.probeNode,
        matrix = cache.matrix,
        values = cache.matrixValues,
        width = size.width,
        height = size.height,
        cameraDistance = pose.cameraDistance,
      )
      cache.calibratedCamDist = pose.cameraDistance
    }

    // Map the z=0 center plane via Android HWUI's RenderNode.getMatrix(), then displace both front
    // (-halfT) and back (+halfT) symmetrically so the 3D silhouette is invariant across 90°/270° flips.
    val node = cache.probeNode
    val wInt = size.width.roundToInt().coerceAtLeast(1)
    val hInt = size.height.roundToInt().coerceAtLeast(1)
    node.setPosition(0, 0, wInt, hInt)
    node.pivotX = size.width * 0.5f
    node.pivotY = size.height * 0.5f
    node.cameraDistance = pose.cameraDistance
    node.rotationX = pose.rotationXDeg
    node.rotationY = pose.rotationYDeg
    node.scaleX = pose.scale
    node.scaleY = pose.scale
    node.translationX = 0f
    node.translationY = 0f
    node.getMatrix(cache.matrix)
    cache.matrix.mapPoints(cache.centerPts, cache.localPts)

    val halfT = thickness.toPx() * 0.5f
    CardSlabProjection.computeSymmetric3DPerimeters(
      perimeter = cache.points,
      centerPts = cache.centerPts,
      outFrontPts = cache.frontPts,
      outBackPts = cache.backPts,
      halfThicknessPx = halfT,
      pose = pose,
      cameraDistPx = cache.calibratedDistPx,
    )

    val hullCount = CardSlabProjection.computeConvexHullInPlace(cache.frontPts, cache.backPts, cache.hullBuffer)
    if (hullCount < 3) return@Canvas

    val buf = cache.hullBuffer
    val nativeHull = cache.nativeHullPath
    nativeHull.rewind()
    val firstIdx = buf.hullIdx[0]
    nativeHull.moveTo(buf.allX[firstIdx], buf.allY[firstIdx])
    for (i in 1 until hullCount) {
      val idx = buf.hullIdx[i]
      nativeHull.lineTo(buf.allX[idx], buf.allY[idx])
    }
    nativeHull.close()

    val live = liveColorsProvider?.invoke()?.takeIf { it.isNotEmpty() }
    val c0 = live?.getOrNull(0) ?: surfaceSpec.color0
    val c1 = live?.getOrElse(1) { c0 } ?: surfaceSpec.color1
    val c2 = live?.getOrElse(2) { c1 } ?: surfaceSpec.color2
    val c3 = live?.getOrElse(3) { c2 } ?: surfaceSpec.color3
    val colorCount = (live?.size ?: surfaceSpec.colorCount).coerceIn(1, 4).toFloat()

    val finishKind = when (surfaceSpec.finish) {
      CardFinish.LIQUID_GLASS, CardFinish.FROSTED_GLASS -> 2f
      CardFinish.SATIN_MATTE -> 1f
      else -> 0f
    }

    val tilt = tiltProvider()
    val shader = cache.edgeShader
    shader.setFloatUniform("uSize", size.width, size.height)
    shader.setFloatUniform("uTilt", tilt.x, tilt.y)
    shader.setFloatUniform("uRotYRad", pose.rotationYDeg * (PI.toFloat() / 180f))
    shader.setFloatUniform("uRotXRad", pose.rotationXDeg * (PI.toFloat() / 180f))
    shader.setFloatUniform("uLightCard", if (surfaceSpec.useDarkInk) 1f else 0f)
    shader.setFloatUniform("uFinishKind", finishKind)
    shader.setFloatUniform("uColorCount", colorCount)
    shader.setFloatUniform("uColor0", c0.red, c0.green, c0.blue)
    shader.setFloatUniform("uColor1", c1.red, c1.green, c1.blue)
    shader.setFloatUniform("uColor2", c2.red, c2.green, c2.blue)
    shader.setFloatUniform("uColor3", c3.red, c3.green, c3.blue)

    cache.edgePaint.shader = shader
    cache.edgePaint.alpha = (exposure * 255f).roundToInt().coerceIn(0, 255)

    drawIntoCanvas { canvas ->
      canvas.nativeCanvas.drawPath(nativeHull, cache.edgePaint)
    }
  }
}

private fun smoothstep01(x: Float): Float {
  val t = x.coerceIn(0f, 1f)
  return t * t * (3f - 2f * t)
}

// Light on the card's bevelled edge. The bevel is a real surface here: each point has a direction it faces, turns with the
// card, and is bright only while it mirrors a fixed lamp up and to the left. So a turning card lights the edge that swings
// toward you, strongest near the lamp, and the light travels off it again. The other edges stay dark.
internal object CardRimLight {
  const val CORNER_STEPS = 8
  const val SIDE_STEPS = 10

  // Lamp position relative to the card's centre, in card widths. +Y is down and -Z is toward the viewer.
  private const val LAMP_X = -0.40f
  private const val LAMP_Y = -0.62f
  private const val LAMP_Z = -1.45f
  private const val BEVEL = 0.70710677f

  class Outline(val points: List<PerimeterPoint>, val normals: FloatArray)

  // Straight sides get their own points, or the light could not fade along them.
  fun buildOutline(width: Float, height: Float, cornerRadius: Float): Outline {
    val hw = width * 0.5f
    val hh = height * 0.5f
    val r = cornerRadius.coerceIn(0f, minOf(hw, hh))
    val points = ArrayList<PerimeterPoint>()
    val normals = ArrayList<Float>()
    val centers = arrayOf(floatArrayOf(hw - r, -hh + r), floatArrayOf(hw - r, hh - r), floatArrayOf(-hw + r, hh - r), floatArrayOf(-hw + r, -hh + r))

    for (c in 0..3) {
      val start = (c - 1) * PI.toFloat() * 0.5f
      for (i in 0..CORNER_STEPS) {
        val a = start + PI.toFloat() * 0.5f * i / CORNER_STEPS
        points.add(PerimeterPoint(centers[c][0] + cos(a) * r, centers[c][1] + sin(a) * r))
        normals.add(cos(a))
        normals.add(sin(a))
      }
      val end = start + PI.toFloat() * 0.5f
      val nx = cos(end)
      val ny = sin(end)
      val from = points.last()
      val next = centers[(c + 1) % 4]
      val to = PerimeterPoint(next[0] + nx * r, next[1] + ny * r)
      for (i in 1 until SIDE_STEPS) {
        val t = i.toFloat() / SIDE_STEPS
        points.add(PerimeterPoint(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t))
        normals.add(nx)
        normals.add(ny)
      }
    }
    return Outline(points, normals.toFloatArray())
  }

  // How brightly the bevel at one point mirrors the lamp, 0..1.
  fun glint(x: Float, y: Float, normalX: Float, normalY: Float, width: Float, isBack: Boolean, cosX: Float, sinX: Float, cosY: Float, sinY: Float, sharpness: Float): Float {
    val faceZ = if (isBack) BEVEL else -BEVEL
    val bx = normalX * BEVEL
    val by = normalY * BEVEL
    val nx = bx * cosY - faceZ * sinY
    val nz1 = bx * sinY + faceZ * cosY
    val ny = by * cosX - nz1 * sinX
    val nz = by * sinX + nz1 * cosX

    val px = x * cosY
    val pz1 = x * sinY
    val py = y * cosX - pz1 * sinX
    val pz = y * sinX + pz1 * cosX

    var lx = LAMP_X * width - px
    var ly = LAMP_Y * width - py
    var lz = LAMP_Z * width - pz
    val lInv = 1f / max(sqrt(lx * lx + ly * ly + lz * lz), 1e-4f)
    lx *= lInv
    ly *= lInv
    lz = lz * lInv - 1f
    val hInv = 1f / max(sqrt(lx * lx + ly * ly + lz * lz), 1e-4f)
    val facing = (nx * lx + ny * ly + nz * lz) * hInv
    return if (facing <= 0f) 0f else facing.pow(sharpness)
  }
}

private class RimLightCache {
  var size: Size = Size.Zero
  var outline: CardRimLight.Outline? = null
  var rows: List<PerimeterPoint> = emptyList()
  var localPts: FloatArray = FloatArray(0)
  var centerPts: FloatArray = FloatArray(0)
  var frontPts: FloatArray = FloatArray(0)
  var backPts: FloatArray = FloatArray(0)
  var colors: IntArray = IntArray(0)
  var indices: ShortArray = ShortArray(0)
  var distancePx: Float = 0f
  val node: RenderNode = RenderNode("CardRimLightProbe")
  val matrix: AndroidMatrix = AndroidMatrix()
  val matrixValues: FloatArray = FloatArray(9)
  val paint: AndroidPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
}

// Drawn over the faces as a thin band that is clear at both sides, so it needs no antialiasing of its own.
@Composable
internal fun CardRimLightLayer(cornerRadius: Dp, thickness: Dp, isShowingBack: () -> Boolean, finish: CardFinish, poseProvider: () -> SlabPose, modifier: Modifier = Modifier) {
  val cache = remember { RimLightCache() }

  Canvas(modifier.fillMaxSize()) {
    if (size.width <= 0f || size.height <= 0f) return@Canvas

    val pose = poseProvider()
    val normY = ((pose.rotationYDeg % 180f) + 180f) % 180f
    val turn = abs(pose.rotationXDeg) + minOf(normY, 180f - normY)
    // The resting face already draws its own quiet rim. This takes over from nothing as the card turns.
    val exposure = smoothstep01((turn - 0.5f) / 22f)
    if (exposure <= 0.004f) return@Canvas

    if (cache.size != size) {
      val insets = floatArrayOf(0.5f, 0.5.dp.toPx() + 1f, 1.5.dp.toPx() + 1f)
      val rows = ArrayList<PerimeterPoint>()
      for (inset in insets) {
        rows.addAll(CardRimLight.buildOutline(size.width - inset * 2f, size.height - inset * 2f, cornerRadius.toPx() - inset).points)
      }
      cache.outline = CardRimLight.buildOutline(size.width, size.height, cornerRadius.toPx())
      cache.rows = rows
      cache.localPts = FloatArray(rows.size * 2) { if (it % 2 == 0) size.width * 0.5f + rows[it / 2].x else size.height * 0.5f + rows[it / 2].y }
      cache.centerPts = FloatArray(rows.size * 2)
      cache.frontPts = FloatArray(rows.size * 2)
      cache.backPts = FloatArray(rows.size * 2)
      cache.colors = IntArray(rows.size)
      val n = rows.size / 3
      cache.indices = ShortArray(n * 12)
      var k = 0
      for (row in 0..1) {
        for (i in 0 until n) {
          val a = row * n + i
          val b = row * n + (i + 1) % n
          for (v in intArrayOf(a, b, a + n, b, b + n, a + n)) cache.indices[k++] = v.toShort()
        }
      }
      cache.distancePx = calibrateAndroidCameraDistancePx(cache.node, cache.matrix, cache.matrixValues, size.width, size.height, pose.cameraDistance)
      cache.size = size
    }

    val outline = cache.outline ?: return@Canvas
    val node = cache.node
    node.setPosition(0, 0, size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
    node.pivotX = size.width * 0.5f
    node.pivotY = size.height * 0.5f
    node.cameraDistance = pose.cameraDistance
    node.rotationX = pose.rotationXDeg
    node.rotationY = pose.rotationYDeg
    node.scaleX = pose.scale
    node.scaleY = pose.scale
    node.getMatrix(cache.matrix)
    cache.matrix.mapPoints(cache.centerPts, cache.localPts)
    CardSlabProjection.computeSymmetric3DPerimeters(cache.rows, cache.centerPts, cache.frontPts, cache.backPts, thickness.toPx() * 0.5f, pose, cache.distancePx)

    val sharpness: Float
    val strength: Float
    when (finish) {
      CardFinish.SATIN_MATTE -> { sharpness = 9f; strength = 0.30f }
      CardFinish.FROSTED_GLASS -> { sharpness = 12f; strength = 0.62f }
      CardFinish.LIQUID_GLASS -> { sharpness = 26f; strength = 1f }
      else -> { sharpness = 20f; strength = 0.85f }
    }

    val rx = pose.rotationXDeg * (PI.toFloat() / 180f)
    val ry = pose.rotationYDeg * (PI.toFloat() / 180f)
    val cosX = cos(rx)
    val sinX = sin(rx)
    val cosY = cos(ry)
    val sinY = sin(ry)
    val isBack = isShowingBack()
    val n = outline.points.size
    for (i in 0 until n) {
      val point = outline.points[i]
      val glint = CardRimLight.glint(point.x, point.y, outline.normals[i * 2], outline.normals[i * 2 + 1], size.width, isBack, cosX, sinX, cosY, sinY, sharpness)
      val alpha = (glint * strength * exposure * 255f).roundToInt().coerceIn(0, 255)
      cache.colors[i] = 0x00FFFFFF
      cache.colors[n + i] = (alpha shl 24) or 0x00FFFFFF
      cache.colors[n * 2 + i] = 0x00FFFFFF
    }

    val verts = if (isBack) cache.backPts else cache.frontPts
    drawIntoCanvas { canvas ->
      canvas.nativeCanvas.drawVertices(AndroidCanvas.VertexMode.TRIANGLES, verts.size, verts, 0, null, 0, cache.colors, 0, cache.indices, 0, cache.indices.size, cache.paint)
    }
  }
}
