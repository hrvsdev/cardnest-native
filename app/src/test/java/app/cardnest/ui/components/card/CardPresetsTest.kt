package app.cardnest.ui.components.card

import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
        finish = CardFinish.FLUTED_GLASS,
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
    assertTrue(CardPresets.all.size >= 30)
    assertEquals(CardPresets.all.size, CardPresets.all.map { it.id }.distinct().size)

    PresetCollection.entries.forEach { collection ->
      assertTrue(CardPresets.byCollection(collection).isNotEmpty())
    }

    CardShader.entries.forEach { shader ->
      assertTrue(CardPresets.all.any { it.shader == shader })
    }

    CardFinish.entries.forEach { finish ->
      assertTrue(CardPresets.all.any { it.finish == finish })
    }
  }
}
