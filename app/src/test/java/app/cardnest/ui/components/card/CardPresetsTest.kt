package app.cardnest.ui.components.card

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
    assertEquals(58, CardPresets.all.size)
    assertEquals(CardPresets.all.size, CardPresets.deckOrder.size)
    assertEquals("obsidian", CardPresets.all.first().id)
    assertEquals(CardPresets.all.size, CardPresets.all.map { it.id }.distinct().size)

    PresetCollection.entries.forEach { collection ->
      assertTrue(CardPresets.byCollection(collection).size >= 5)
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
  fun tonalContainerPreservesChromaticTintAndContrastAcrossPresetsAndCustomExtremes() {
    val lavender = CardPresets.fromPreset(CardPresets.byId("lavender_pearl")).atmosphere
    val lavenderComp = compositeOver(lavender.tonalContainer, lavender.dockSurface)
    val lavenderChroma = CardColorRecipe.packedArgbToOklch(lavenderComp.toArgb().toLong() and 0xFFFFFFFFL).c
    assertEquals(0.78f, lavender.tonalContainer.alpha, 0.005f)
    assertTrue("Expected Lavender Pearl pill to stay visibly lilac, not gray", lavenderChroma >= 0.020f)
    assertTrue("Expected Lavender Pearl contrast over dock", contrastRatio(lavenderComp, lavender.dockSurface) >= 1.14f)

    val sapphireAtMaxDepth = CardColorRecipe.fromColors(CardPresets.byId("sapphire_wave").colors, CardShader.HORIZON)
      .withCoordinates(depth = 1f)
      .evaluateComposeColors()
    val customLightBlue = CardPresets.atmosphereForColors(sapphireAtMaxDepth)
    val customBlueComp = compositeOver(customLightBlue.tonalContainer, customLightBlue.dockSurface)
    val customBlueChroma = CardColorRecipe.packedArgbToOklch(customBlueComp.toArgb().toLong() and 0xFFFFFFFFL).c
    assertEquals(0.78f, customLightBlue.tonalContainer.alpha, 0.005f)
    assertTrue("Expected custom pastel blue pill to stay tinted, not gray", customBlueChroma >= 0.018f)
    assertTrue("Expected custom pastel blue separation over dock", contrastRatio(customBlueComp, customLightBlue.dockSurface) >= 1.10f)

    val extremeLight = CardPresets.atmosphereForColors(listOf(Color(0xFFFDFDFF), Color(0xFFF8F7FC), Color(0xFFFFFFFF)))
    val extremeLightComp = compositeOver(extremeLight.tonalContainer, extremeLight.dockSurface)
    assertEquals(0.78f, extremeLight.tonalContainer.alpha, 0.005f)
    assertTrue("Expected clean separation on near-white card", contrastRatio(extremeLightComp, extremeLight.dockSurface) >= 1.12f)

    val extremeDark = CardPresets.atmosphereForColors(listOf(Color(0xFF050507), Color(0xFF0A0A0E), Color(0xFF101016)))
    val extremeDarkComp = compositeOver(extremeDark.tonalContainer, extremeDark.dockSurface)
    assertEquals(0.24f, extremeDark.tonalContainer.alpha, 0.005f)
    assertTrue("Expected clean separation on near-black card", contrastRatio(extremeDarkComp, extremeDark.dockSurface) >= 1.07f)

    CardPresets.all.forEach { preset ->
      val recipe = CardColorRecipe.fromColors(preset.colors, preset.shader)
      val checks = listOf(
        preset.colors.map { Color(it) },
        recipe.withCoordinates(depth = 1f).evaluateComposeColors(),
        recipe.withCoordinates(depth = 1f, pigment = 0f).evaluateComposeColors(),
        recipe.withCoordinates(depth = 0f, pigment = 0f).evaluateComposeColors(),
      )

      checks.forEach { colors ->
        val at = CardPresets.atmosphereForColors(colors)
        val comp = compositeOver(at.tonalContainer, at.dockSurface)
        assertTrue("Expected readable separation for ${preset.id}", contrastRatio(comp, at.dockSurface) >= 1.08f)
      }
    }
  }

  private fun compositeOver(foreground: Color, background: Color): Color = lerp(background, foreground.copy(alpha = 1f), foreground.alpha)

  private fun contrastRatio(a: Color, b: Color): Float {
    val la = CardPresets.relativeLuminance(a)
    val lb = CardPresets.relativeLuminance(b)
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
  }
}
