package app.cardnest.ui.components.card

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardSlab3DTest {
  @Test
  fun perimeterBuildsClosedRoundedRectWithinBounds() {
    val perimeter = CardSlabProjection.buildPerimeter(width = 960f, height = 605f, cornerRadius = 66f)
    assertTrue(perimeter.size >= 80)

    for (p in perimeter) {
      assertTrue(abs(p.x) <= 480.01f)
      assertTrue(abs(p.y) <= 302.51f)
    }
  }

  @Test
  fun edgeOnNinetyDegreesProducesFullThicknessSolidHull() {
    val perimeter = CardSlabProjection.buildPerimeter(width = 960f, height = 605f, cornerRadius = 66f)
    val thicknessPx = 15f
    val pose = SlabPose(rotationXDeg = 0f, rotationYDeg = 90f, scale = 0.95f, cameraDistance = 45f)

    val hull = CardSlabProjection.projectSlabHull(
      perimeter = perimeter,
      width = 960f,
      height = 605f,
      thicknessPx = thicknessPx,
      pose = pose,
    )

    assertTrue("Expected solid convex hull at 90 degrees", hull.size >= 4)
    val minX = hull.minOf { it.x }
    val maxX = hull.maxOf { it.x }
    // At 90 degrees, the nearer vertical edge (x = -480 -> z = -480*0.95) is perspective-magnified.
    val d = 45f * ANDROID_CAMERA_UNIT_PX
    val nearScale = d / (d - 480f * 0.95f)
    assertEquals(thicknessPx * 0.95f * nearScale, maxX - minX, 0.35f)
  }

  @Test
  fun hullIsSymmetricAndInvariantAcrossNinetyAndTwoSeventyFlipBoundary() {
    val perimeter = CardSlabProjection.buildPerimeter(width = 960f, height = 605f, cornerRadius = 66f)
    val thicknessPx = 9f
    for (angle in listOf(-90f, 90f, 270f)) {
      val poseBefore = SlabPose(rotationXDeg = 0f, rotationYDeg = angle - 0.001f, scale = 0.95f, cameraDistance = 45f)
      val poseAfter = SlabPose(rotationXDeg = 0f, rotationYDeg = angle + 0.001f, scale = 0.95f, cameraDistance = 45f)

      val hullBefore = CardSlabProjection.projectSlabHull(perimeter, 960f, 605f, thicknessPx, poseBefore)
      val hullAfter = CardSlabProjection.projectSlabHull(perimeter, 960f, 605f, thicknessPx, poseAfter)

      assertEquals(hullBefore.size, hullAfter.size)
      assertEquals(hullBefore.minOf { it.x }, hullAfter.minOf { it.x }, 0.05f)
      assertEquals(hullBefore.maxOf { it.x }, hullAfter.maxOf { it.x }, 0.05f)
      assertEquals(hullBefore.minOf { it.y }, hullAfter.minOf { it.y }, 0.05f)
      assertEquals(hullBefore.maxOf { it.y }, hullAfter.maxOf { it.y }, 0.05f)
    }
  }

  @Test
  fun positiveRotationYShiftsFrontFaceRightAndBackFaceLeft() {
    val thicknessPx = 12f
    val pose = SlabPose(rotationXDeg = 0f, rotationYDeg = 35f, scale = 1f, cameraDistance = 45f)
    val front = CardSlabProjection.computeFaceTransform(-thicknessPx * 0.5f, pose)
    val back = CardSlabProjection.computeFaceTransform(thicknessPx * 0.5f, pose)

    assertTrue("Front face should shift right on +rotY", front.translationX > 0f)
    assertTrue("Back face should shift left on +rotY", back.translationX < 0f)
    assertTrue("Front face should be slightly closer (larger scale)", front.scale > back.scale)
  }

  @Test
  fun positiveRotationXShiftsFrontFaceDownAndBackFaceUp() {
    val thicknessPx = 12f
    val pose = SlabPose(rotationXDeg = 20f, rotationYDeg = 0f, scale = 1f, cameraDistance = 45f)
    val front = CardSlabProjection.computeFaceTransform(-thicknessPx * 0.5f, pose)
    val back = CardSlabProjection.computeFaceTransform(thicknessPx * 0.5f, pose)

    assertTrue("Front face should shift down on +rotX", front.translationY > 0f)
    assertTrue("Back face should shift up on +rotX", back.translationY < 0f)
    assertTrue("Front face should be slightly closer (larger scale)", front.scale > back.scale)
  }

  @Test
  fun fullFlipSweepProducesValidConvexHullsContainingAllEndpoints() {
    val perimeter = CardSlabProjection.buildPerimeter(width = 960f, height = 605f, cornerRadius = 66f)
    for (deg in 0..360 step 15) {
      val pose = SlabPose(rotationXDeg = -8f, rotationYDeg = deg.toFloat(), scale = 0.96f, cameraDistance = 45f)
      val hull = CardSlabProjection.projectSlabHull(
        perimeter = perimeter,
        width = 960f,
        height = 605f,
        thicknessPx = 15f,
        pose = pose,
      )

      assertTrue("Expected valid hull at $deg deg", hull.size >= 4)
      for (i in hull.indices) {
        val a = hull[i]
        val b = hull[(i + 1) % hull.size]
        val c = hull[(i + 2) % hull.size]
        assertTrue(a.x.isFinite() && a.y.isFinite())
        // Strict convexity invariant (consistent turn direction along Andrew's monotone chain)
        val cross = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
        assertTrue("Hull must stay convex at $deg deg (cross=$cross)", cross > -1e-2f)
      }
    }
  }

  @Test
  fun rimLightCatchesOnlyTheEdgeThatSwingsTowardTheViewer() {
    val outline = CardRimLight.buildOutline(960f, 605f, 66f)
    fun brightest(degrees: Float, onEdge: (Float, Float) -> Boolean): Float {
      val a = Math.toRadians(degrees.toDouble())
      return outline.points.indices.filter { onEdge(outline.normals[it * 2], outline.normals[it * 2 + 1]) }.maxOf {
        CardRimLight.glint(outline.points[it].x, outline.points[it].y, outline.normals[it * 2], outline.normals[it * 2 + 1], 960f, false, 1f, 0f, kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat(), 20f)
      }
    }
    val left = brightest(38f) { x, _ -> x < -0.99f }
    val right = brightest(38f) { x, _ -> x > 0.99f }
    val bottom = brightest(38f) { _, y -> y > 0.99f }
    assertTrue("near edge lights up: $left", left > 0.35f)
    assertTrue("far and lower edges stay dark: $right $bottom", right < 0.02f && bottom < 0.05f)
    assertTrue("the light grows with the turn", brightest(8f) { x, _ -> x < -0.99f } < left * 0.5f)
  }
}
