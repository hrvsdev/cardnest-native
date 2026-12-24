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
  fun deckOrderHasSingleLightToDarkCrossing() {
    val lightFlags = CardPresets.deckOrder.map { CardPresets.fromPreset(it).useDarkInk }
    val crossings = lightFlags.zipWithNext().count { (a, b) -> a != b }
    assertTrue("Expected deck to start with light cards", lightFlags.first())
    assertFalse("Expected deck to end with dark cards", lightFlags.last())
    assertEquals("Expected exactly one light-to-dark crossing across deckOrder", 1, crossings)
  }

  @Test
  fun liveAtmosphereMatchesResolvedPresetAtmosphere() {
    listOf("obsidian", "sapphire_wave", "champagne", "glacier_frost").forEach { id ->
      val preset = CardPresets.byId(id)
      val resolved = CardPresets.fromPreset(preset)
      val live = CardPresets.atmosphereForColors(preset.colors.map { Color(it) })
      assertEquals(resolved.atmosphere, live)
    }
  }

  @Test
  fun roomControlsStayReadableOnEveryPresetAndEdit() {
    val extremes = listOf(
      listOf(Color(0xFFFDFDFF), Color(0xFFF8F7FC), Color(0xFFFFFFFF)),
      listOf(Color(0xFF050507), Color(0xFF0A0A0E), Color(0xFF101016)),
    )
    val rooms = extremes + CardPresets.all.flatMap { preset ->
      val recipe = CardColorRecipe.fromColors(preset.colors, preset.shader)
      listOf(
        preset.colors.map { Color(it) },
        recipe.withCoordinates(depth = 1f).evaluateComposeColors(),
        recipe.withCoordinates(depth = 1f, pigment = 0f).evaluateComposeColors(),
        recipe.withCoordinates(depth = 0f, pigment = 0f).evaluateComposeColors(),
      )
    }

    rooms.forEach { colors ->
      val at = CardPresets.atmosphereForColors(colors)
      assertContrast(1.30f, at.tonalContainer, at.dockSurface, "button on dock", colors)
      assertContrast(1.18f, at.tonalContainer, at.stageTop, "button on stage", colors)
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
    val navyApricot = CardPresets.fromPreset(CardPresets.all.first { it.name == "Navy & Apricot" }).atmosphere
    assertTrue("Expected navy buttons, was ${hue(navyApricot.tonalContainer)}", hue(navyApricot.tonalContainer) in 240f..285f)
    assertTrue("Expected an apricot pill, was ${hue(navyApricot.activeContainer)}", hue(navyApricot.activeContainer) in 30f..75f)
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
