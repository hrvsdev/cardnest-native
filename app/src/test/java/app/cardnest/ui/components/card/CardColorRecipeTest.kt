package app.cardnest.ui.components.card

import app.cardnest.domain.model.CardShader
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardColorRecipeTest {
  @Test
  fun zeroMotionPickupReturnsExactOriginalBytesForEveryPreset() {
    CardPresets.all.forEach { preset ->
      val recipe = CardColorRecipe.fromColors(preset.colors, preset.shader)
      assertTrue("Expected ${preset.id} to start at origin", recipe.isAtOrigin)
      assertEquals("Exact pickup mismatch on ${preset.id}", preset.colors, recipe.evaluateColors())
    }
  }

  @Test
  fun returningToOriginAfterEditsRestoresExactOriginalPreset() {
    val champagne = CardPresets.byId("champagne")
    val recipe = CardColorRecipe.fromColors(champagne.colors, champagne.shader)
    val edited = recipe.withCoordinates(hue = recipe.origin.hue + 140f, depth = 0.25f, pigment = 0.9f, separation = 0.5f)
    val restored = edited.resetToOrigin()

    assertTrue(restored.isAtOrigin)
    assertEquals(champagne.colors, restored.evaluateColors())
  }

  @Test
  fun depthSweepPreservesTonalReliefAndStopOrder() {
    val champagne = CardPresets.byId("champagne")
    val recipe = CardColorRecipe.fromColors(champagne.colors, champagne.shader)

    val obsidianMoved = recipe.withCoordinates(depth = 0f).evaluateColors().map { CardColorRecipe.packedArgbToOklch(it) }
    val porcelainMoved = recipe.withCoordinates(depth = 1f).evaluateColors().map { CardColorRecipe.packedArgbToOklch(it) }

    // Champagne has c1 darker than c0 and c2 brightest; both extremes must preserve that relief
    assertTrue(obsidianMoved[1].l < obsidianMoved[0].l)
    assertTrue(obsidianMoved[0].l < obsidianMoved[2].l)
    assertTrue((obsidianMoved[2].l - obsidianMoved[1].l) > 0.14f)

    assertTrue(porcelainMoved[1].l < porcelainMoved[0].l)
    assertTrue(porcelainMoved[0].l < porcelainMoved[2].l)
    assertTrue((porcelainMoved[2].l - porcelainMoved[1].l) > 0.12f)
  }

  @Test
  fun zeroPigmentProducesNeutralMetalWhileKeepingRelief() {
    val sapphire = CardPresets.byId("sapphire_wave")
    val recipe = CardColorRecipe.fromColors(sapphire.colors, sapphire.shader)
    val neutral = recipe.withCoordinates(pigment = 0f).evaluateColors().map { CardColorRecipe.packedArgbToOklch(it) }

    neutral.forEach { stop ->
      assertTrue("Expected near-zero chroma, got ${stop.c}", stop.c < 0.01f)
    }

    val lightnessSpan = neutral.maxOf { it.l } - neutral.minOf { it.l }
    assertTrue("Expected preserved tonal relief, got $lightnessSpan", lightnessSpan > 0.35f)
  }

  @Test
  fun alignHuesEliminatesHueSpreadAcrossAllStops() {
    val velvet = CardPresets.byId("velvet_dusk")
    val recipe = CardColorRecipe.fromColors(velvet.colors, velvet.shader)
    val aligned = recipe.withCoordinates(pigment = 0.7f).alignHues()
    val stops = aligned.evaluateColors().map { CardColorRecipe.packedArgbToOklch(it) }.filter { it.c > 0.02f }

    assertTrue(stops.size >= 2)
    val refHue = stops.first().h
    stops.forEach { stop ->
      val delta = abs(CardColorRecipe.wrap180(stop.h - refHue))
      assertTrue("Expected aligned hue within 4 deg, got $delta", delta < 4f)
    }
  }

  @Test
  fun freshSeparationStaysWithinMudFreeArc() {
    val obsidian = CardPresets.byId("obsidian")
    val recipe = CardColorRecipe.fromColors(obsidian.colors, CardShader.METALLIC)
    val split = recipe.withCoordinates(hue = 220f, depth = 0.45f, pigment = 0.85f, separation = 1f)
    val stops = split.evaluateColors().map { CardColorRecipe.packedArgbToOklch(it) }

    val spread = abs(CardColorRecipe.wrap180(stops[2].h - stops[0].h))
    assertTrue("Expected separation <= 82 deg, got $spread", spread <= 82f)
    assertTrue("Expected visible separation >= 65 deg, got $spread", spread >= 65f)
  }

  @Test
  fun depthNeverInvertsOnVeryLightOrVeryDarkPresets() {
    val porcelain = CardPresets.byId("porcelain_pearl")
    val lightRecipe = CardColorRecipe.fromColors(porcelain.colors, porcelain.shader)
    val origLight = porcelain.colors.map { CardColorRecipe.packedArgbToOklch(it).l }
    val maxLight = lightRecipe.withCoordinates(depth = 1f).evaluateColors().map { CardColorRecipe.packedArgbToOklch(it).l }

    origLight.indices.forEach { i ->
      assertTrue("Porcelain stop $i darkened on depth=1 (${origLight[i]} -> ${maxLight[i]})", maxLight[i] >= origLight[i] - 0.01f)
    }

    val velvet = CardPresets.byId("velvet_dusk")
    val darkRecipe = CardColorRecipe.fromColors(velvet.colors, velvet.shader)
    val origDark = velvet.colors.map { CardColorRecipe.packedArgbToOklch(it).l }
    val minDark = darkRecipe.withCoordinates(depth = 0f).evaluateColors().map { CardColorRecipe.packedArgbToOklch(it).l }

    origDark.indices.forEach { i ->
      assertTrue("Velvet stop $i lightened on depth=0 (${origDark[i]} -> ${minDark[i]})", minDark[i] <= origDark[i] + 0.01f)
    }
  }

  @Test
  fun twoStopPaletteWithChromaticSecondStopSeparatesCleanly() {
    val twoStop = listOf(0xFF101318, 0xFF2F72E8)
    val recipe = CardColorRecipe.fromColors(twoStop, CardShader.MESH)
    assertTrue(recipe.bodyIndex != recipe.glowIndex)

    val separated = recipe.withCoordinates(pigment = 0.85f, separation = 1f).evaluateColors().map { CardColorRecipe.packedArgbToOklch(it) }
    val diff = abs(CardColorRecipe.wrap180(separated[1].h - separated[0].h))
    assertTrue("Expected two-stop hue spread >= 60 deg, got $diff", diff >= 60f)
  }

  @Test
  fun continuousOklchStopsGlideWithoutEightBitQuantizationJitter() {
    val obsidian = CardPresets.byId("obsidian")
    val recipe = CardColorRecipe.fromColors(obsidian.colors, obsidian.shader).withCoordinates(depth = 0.12f, pigment = 0.15f, separation = 0f, clearResiduals = true)

    val h1 = recipe.withCoordinates(hue = 120f).evaluateOklchStops()
    val h2 = recipe.withCoordinates(hue = 121.5f).evaluateOklchStops()

    h1.indices.forEach { i ->
      val delta = CardColorRecipe.wrap180(h2[i].h - h1[i].h)
      assertEquals("Stop $i hue should advance smoothly by exact delta", 1.5f, delta, 0.01f)
    }
  }

  @Test
  fun switchingShaderPreservesOriginalPresetForReset() {
    val ember = CardPresets.byId("ember_mesh")
    val recipe = CardColorRecipe.fromColors(ember.colors, ember.shader)
    val tinted = recipe.withCoordinates(hue = recipe.origin.hue + 90f)
    val switched = tinted.withShader(CardShader.METALLIC).withShader(CardShader.FLUID)

    assertTrue(!switched.isAtOrigin)
    assertEquals(ember.colors, switched.resetToOrigin().evaluateColors())
  }

  @Test
  fun wrap360NeverReturnsThreeSixtyForTinyNegativeValues() {
    val wrapped = CardColorRecipe.wrap360(-1e-7f)
    assertTrue("Expected strictly < 360f, got $wrapped", wrapped >= 0f && wrapped < 360f)
  }
}
