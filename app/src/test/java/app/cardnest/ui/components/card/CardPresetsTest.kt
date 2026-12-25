package app.cardnest.ui.components.card

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class CardPresetsTest {
  @Test
  fun resolvesLightAndDarkInkContrastAutomatically() {
    val obsidian = CardPresets.resolve(CardAppearance.Preset("obsidian"))
    assertFalse(obsidian.useDarkInk)

    val champagne = CardPresets.resolve(CardAppearance.Preset("champagne"))
    assertTrue(champagne.useDarkInk)

    val glacier = CardPresets.resolve(CardAppearance.Preset("glacier_frost"))
    assertTrue(glacier.useDarkInk)

    val customDark = CardPresets.resolve(
      CardAppearance.Custom(
        shader = CardShader.FLUID,
        finish = CardFinish.SUNBURST,
        colors = listOf(0xFF0A0F14, 0xFF142430, 0xFF204054),
      ),
    )

    assertFalse(customDark.useDarkInk)

    val singleLightColor = CardPresets.resolve(
      CardAppearance.Custom(
        shader = CardShader.MESH,
        finish = CardFinish.SATIN_MATTE,
        colors = listOf(0xFFEAE3D8),
      ),
    )

    assertEquals(singleLightColor.color0, singleLightColor.color1)
    assertEquals(singleLightColor.color0, singleLightColor.color2)
    assertTrue(singleLightColor.useDarkInk)
  }

  @Test
  fun avoidsBackToBackDuplicatePresetsWhenSuggestingNext() {
    val next = CardPresets.suggestNextPresetId(listOf("obsidian"))
    assertNotEquals("obsidian", next)

    val afterAll = CardPresets.suggestNextPresetId(CardPresets.all.map { it.id })
    assertNotEquals(CardPresets.all.last().id, afterAll)
  }

  @Test
  fun presetLibraryCoversAllCollectionsShadersAndFinishes() {
    assertEquals(64, CardPresets.all.size)
    assertEquals(CardPresets.all.size, CardPresets.deckOrder.size)
    assertEquals("obsidian", CardPresets.all.first().id)
    assertEquals(CardPresets.all.size, CardPresets.all.map { it.id }.distinct().size)

    PresetCollection.entries.forEach { collection ->
      assertEquals("Expected exactly 8 presets in $collection for clean 2x4 family pages", 8, CardPresets.byCollection(collection).size)
    }

    CardShader.entries.forEach { shader ->
      assertTrue(CardPresets.all.any { it.shader == shader })
    }

    CardFinish.entries.forEach { finish ->
      assertTrue(CardPresets.all.any { it.finish == finish })
    }
  }

  @Test
  fun everyFamilyPutsLightCardsFirst() {
    PresetCollection.entries.forEach { collection ->
      val lightFlags = CardPresets.byCollection(collection).map { CardPresets.fromPreset(it).useDarkInk }
      assertEquals("Expected light cards first in $collection", lightFlags.sortedDescending(), lightFlags)
    }
  }

  @Test
  fun liveAtmosphereMatchesResolvedPresetAtmosphere() {
    CardPresets.all.forEach { preset ->
      val resolved = CardPresets.fromPreset(preset)
      val live = CardPresets.atmosphereForColors(preset.colors.map { Color(it) }, preset.finish)
      assertEquals(preset.id, resolved.atmosphere, live)
      assertEquals(preset.id, resolved.useDarkInk, live.isLight)
    }
  }

  @Test
  fun roomControlsStayReadableOnEveryPresetAndEdit() {
    val extremes = listOf(
      listOf(Color(0xFFFDFDFF), Color(0xFFF8F7FC), Color(0xFFFFFFFF)),
      listOf(Color(0xFF050507), Color(0xFF0A0A0E), Color(0xFF101016)),
    )
    val rooms = extremes.map { it to null } + CardPresets.all.flatMap { preset ->
      val recipe = CardColorRecipe.fromColors(preset.colors, preset.shader)
      listOf(
        preset.colors.map { Color(it) },
        recipe.withCoordinates(depth = 1f).evaluateComposeColors(),
        recipe.withCoordinates(depth = 1f, pigment = 0f).evaluateComposeColors(),
        recipe.withCoordinates(depth = 0f, pigment = 0f).evaluateComposeColors(),
      ).map { it to preset.finish }
    }

    rooms.forEach { (colors, finish) ->
      val at = CardPresets.atmosphereForColors(colors, finish)
      assertContrast(1.30f, at.tonalContainer, at.dockSurface, "button on dock", colors)
      assertContrast(1.18f, at.tonalContainer, at.stageTop, "button on stage", colors)
      assertContrast(1.25f, at.tonalContainer, at.dockStart, "tab on left of dock", colors)
      assertContrast(1.25f, at.tonalContainer, at.dockEnd, "tab on right of dock", colors)
      assertContrast(7f, at.onTonalContainer, at.tonalStart, "left button text", colors)
      assertContrast(7f, at.onTonalContainer, at.tonalEnd, "right button text", colors)
      assertContrast(4.5f, at.onStageMuted, at.dockStart, "muted text on left dock", colors)
      assertContrast(4.5f, at.onStageMuted, at.dockEnd, "muted text on right dock", colors)
      assertContrast(8f, at.onTonalContainer, at.tonalContainer, "button text", colors)
      assertContrast(8f, at.onActiveContainer, at.activeContainer, "active text", colors)
      assertContrast(8f, at.activeContainer, at.dockSurface, "active pill on dock", colors)
      assertContrast(4.5f, at.onStageMuted, at.dockSurface, "muted text on dock", colors)
      assertContrast(4.5f, at.onStageMuted, at.stageTop, "muted text on stage", colors)
    }
  }

  @Test
  fun roomColorsComeFromTheCard() {
    fun chroma(color: Color) = CardColorRecipe.packedArgbToOklch(color.toArgb().toLong() and 0xFFFFFFFFL).c
    fun hue(color: Color) = CardColorRecipe.packedArgbToOklch(color.toArgb().toLong() and 0xFFFFFFFFL).h

    val lavender = CardPresets.fromPreset(CardPresets.byId("lavender_pearl")).atmosphere
    assertTrue("Expected lilac buttons, not gray", chroma(lavender.tonalContainer) >= 0.035f)

    // A two-tone card keeps both: body color on the buttons, accent on the active pill.
    val twoTone = CardPresets.atmosphereForColors(listOf(Color(0xFF0E1730), Color(0xFF1E356B), Color(0xFFE07D54), Color(0xFFFAC496)))
    assertTrue("Expected navy buttons, was ${hue(twoTone.tonalContainer)}", hue(twoTone.tonalContainer) in 240f..285f)
    assertTrue("Expected an apricot pill, was ${hue(twoTone.activeContainer)}", hue(twoTone.activeContainer) in 30f..75f)

    // A muted ink body still owns the room, even beside a much more saturated red.
    val ink = CardPresets.fromPreset(CardPresets.byId("ink_vermilion")).atmosphere
    assertTrue("Expected ink blue buttons, was ${hue(ink.tonalContainer)}", hue(ink.tonalContainer) in 240f..285f)

    val marigold = CardPresets.fromPreset(CardPresets.byId("marigold_satin")).atmosphere
    assertTrue("Expected a honey pill, not olive, was ${hue(marigold.activeContainer)}", hue(marigold.activeContainer) in 45f..80f)
  }

  // Small steps between neighboring shades are fine, since the screen eases them. A room changing to another color is not.
  @Test
  fun roomNeverJumpsDuringASlowDrag() {
    fun step(a: Color, b: Color) = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    CardPresets.all.forEach { preset ->
      val recipe = CardColorRecipe.fromColors(preset.colors, preset.shader)
      val steps = 500
      val drags = mapOf(
        "pigment" to (0..steps).map { recipe.withCoordinates(pigment = it / steps.toFloat()) },
        "hue" to (0..steps).map { recipe.withCoordinates(hue = 360f * it / steps) },
      )
      drags.forEach { (name, recipes) ->
        val rooms = recipes.map { CardPresets.atmosphereForColors(it.evaluateComposeColors(), preset.finish) }
        rooms.zipWithNext().forEachIndexed { i, (a, b) ->
          // Crossing between a dark and a light room is a real switch, which the screen animates.
          if (a.isLight == b.isLight) {
            listOf(a.stageTop to b.stageTop, a.stageBottom to b.stageBottom, a.dockSurface to b.dockSurface, a.tonalContainer to b.tonalContainer, a.activeContainer to b.activeContainer).forEach { (from, to) ->
              assertTrue("${preset.id} jumps by ${step(from, to)} at $name step $i", step(from, to) < 0.12f)
            }
          }
        }
      }
    }
  }

  @Test
  fun onlyLightCardsWithTwoDistinctColorsGetTwoToneRooms() {
    val twoTone = CardPresets.all.filter { CardPresets.fromPreset(it).atmosphere.twoTone > 0f }.map { it.id }
    assertEquals(listOf("lemon_mint", "peach_lilac", "sky_rose"), twoTone.sorted())

    // Everywhere else all controls share one color, wherever they sit on screen.
    CardPresets.all.filterNot { it.id in twoTone }.map { CardPresets.fromPreset(it) }.forEach { spec ->
      val at = spec.atmosphere
      assertEquals(listOf(at.tonalContainer, at.tonalContainer), listOf(at.tonalStart, at.tonalEnd))
      assertEquals(listOf(at.dockSurface, at.dockSurface), listOf(at.dockStart, at.dockEnd))
    }
  }

  private fun assertContrast(minimum: Float, a: Color, b: Color, role: String, card: List<Color>) {
    val ratio = contrastRatio(a, b)
    assertTrue("$role is $ratio on $card", ratio >= minimum)
  }

  private fun contrastRatio(a: Color, b: Color): Float {
    val la = CardPresets.relativeLuminance(a)
    val lb = CardPresets.relativeLuminance(b)
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
  }
}
