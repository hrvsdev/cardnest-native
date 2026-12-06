package app.cardnest.ui.components.card

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import kotlin.math.pow

enum class PresetCollection(val label: String, val orbPrimary: Color, val orbSecondary: Color) {
  METALS("Metals", Color(0xFF8C97AB), Color(0xFFD6BE96)),
  BLUES("Blues", Color(0xFF2B62E0), Color(0xFF66CCF2)),
  GREENS("Greens", Color(0xFF0E8F6E), Color(0xFF72DFB8)),
  PURPLES("Purples", Color(0xFF6348DC), Color(0xFFD972A8)),
  WARM("Warm", Color(0xFFD4433B), Color(0xFFF3B167)),
  LIGHT("Light", Color(0xFFF3EAE0), Color(0xFFCDBEA8)),
}

data class CardPreset(
  val id: String,
  val name: String,
  val collection: PresetCollection,
  val shader: CardShader,
  val finish: CardFinish,
  val colors: List<Long>,
  val seed: Float,
  val grain: Float,
)

data class CardAtmosphere(
  val stageTop: Color,
  val stageBottom: Color,
  val stageGlow: Color,
  val dockSurface: Color,
  val tonalContainer: Color,
  val onTonalContainer: Color,
  val activeContainer: Color,
  val onActiveContainer: Color,
  val onStage: Color,
  val onStageMuted: Color,
)

data class CardSurfaceSpec(
  val shader: CardShader,
  val finish: CardFinish,
  val color0: Color,
  val color1: Color,
  val color2: Color,
  val color3: Color,
  val colorCount: Int,
  val seed: Float,
  val grain: Float,
  val useDarkInk: Boolean,
  val ambientColor: Color,
  val atmosphere: CardAtmosphere,
)

object CardPresets {
  val all: List<CardPreset> = listOf(
    // METALS (6)
    CardPreset(
      id = "obsidian",
      name = "Obsidian Titanium",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0B0D14, 0xFF242B3A, 0xFF7B8AA6),
      seed = 0.14f,
      grain = 0.28f,
    ),
    CardPreset(
      id = "champagne",
      name = "Brushed Champagne",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFFCBB492, 0xFF947750, 0xFFFFF4E0),
      seed = 0.37f,
      grain = 0.24f,
    ),
    CardPreset(
      id = "silver_slate",
      name = "Machined Silver",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFFC9D0DA, 0xFF8C97A8, 0xFFF4F7FB),
      seed = 0.21f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "rose_titanium",
      name = "Rose Titanium",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFF422329, 0xFF8C565E, 0xFFE6B5AE),
      seed = 0.62f,
      grain = 0.22f,
    ),
    CardPreset(
      id = "carbon_noir",
      name = "Carbon Noir",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF0C0E12, 0xFF1E222B, 0xFF566073),
      seed = 0.88f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "bronze_patina",
      name = "Aged Bronze",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF1D130D, 0xFF5E3C25, 0xFFC89B6E),
      seed = 0.49f,
      grain = 0.26f,
    ),

    // BLUES (6)
    CardPreset(
      id = "sapphire_wave",
      name = "Sapphire Horizon",
      collection = PresetCollection.BLUES,
      shader = CardShader.HORIZON,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0F172A, 0xFF172554, 0xFF2454D6, 0xFF3CB4EC),
      seed = 4.5f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "glacier_frost",
      name = "Glacier Frost",
      collection = PresetCollection.BLUES,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFFDCE8F4, 0xFFA2BCD9, 0xFFF4F8FC),
      seed = 0.31f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "arctic_crystal",
      name = "Arctic Crystal",
      collection = PresetCollection.BLUES,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF0D2138, 0xFF1A548A, 0xFF4CA4DE, 0xFFB8E2FA),
      seed = 2.2f,
      grain = 0.10f,
    ),
    CardPreset(
      id = "abyssal_indigo",
      name = "Abyssal Liquid",
      collection = PresetCollection.BLUES,
      shader = CardShader.FLUID,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0A1024, 0xFF1A2959, 0xFF3655B3, 0xFF7CA4F0),
      seed = 3.4f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "cobalt_orbs",
      name = "Cobalt Horizon",
      collection = PresetCollection.BLUES,
      shader = CardShader.ORBS,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF0B132B, 0xFF1D3E8A, 0xFF2F72E8, 0xFF66C9F2),
      seed = 1.9f,
      grain = 0.12f,
    ),
    CardPreset(
      id = "nordic_steel",
      name = "Nordic Steel",
      collection = PresetCollection.BLUES,
      shader = CardShader.METALLIC,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFF162230, 0xFF364D68, 0xFF93AEC8),
      seed = 0.72f,
      grain = 0.22f,
    ),

    // GREENS (5)
    CardPreset(
      id = "aurora_silk",
      name = "Aurora Horizon",
      collection = PresetCollection.GREENS,
      shader = CardShader.HORIZON,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0F172A, 0xFF064E3B, 0xFF109E75, 0xFF68D9AF),
      seed = 1.4f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "ocean_depths",
      name = "Ocean Depths",
      collection = PresetCollection.GREENS,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF0A1A26, 0xFF0A4A4F, 0xFF118B87, 0xFF5DD1C8),
      seed = 6.1f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "jade_sunburst",
      name = "Jade Sunburst",
      collection = PresetCollection.GREENS,
      shader = CardShader.MESH,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF08241C, 0xFF145C46, 0xFF349E7A, 0xFF8BE0BE),
      seed = 0.84f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "pine_carbon",
      name = "Pine Carbon",
      collection = PresetCollection.GREENS,
      shader = CardShader.MESH,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF0B1712, 0xFF1A3A2D, 0xFF3A725A),
      seed = 1.15f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "matcha_ceramic",
      name = "Matcha Ceramic",
      collection = PresetCollection.GREENS,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFDCE6D5, 0xFFA6BA9B, 0xFFF2F7EE),
      seed = 0.52f,
      grain = 0.20f,
    ),

    // PURPLES (5)
    CardPreset(
      id = "velvet_dusk",
      name = "Velvet Dusk",
      collection = PresetCollection.PURPLES,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF0B0D12, 0xFF380B5E, 0xFF4A43D8, 0xFFF26E84),
      seed = 5.3f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "amethyst_flow",
      name = "Amethyst Flow",
      collection = PresetCollection.PURPLES,
      shader = CardShader.FLUID,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFF190E2E, 0xFF4C2485, 0xFF8B5CE0, 0xFFD9B2FA),
      seed = 2.8f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "lavender_pearl",
      name = "Lavender Pearl",
      collection = PresetCollection.PURPLES,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFFE4DDF2, 0xFFB8A6DB, 0xFFF7F4FC),
      seed = 0.67f,
      grain = 0.15f,
    ),
    CardPreset(
      id = "ultraviolet_silk",
      name = "Ultraviolet Glow",
      collection = PresetCollection.PURPLES,
      shader = CardShader.HORIZON,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF100A26, 0xFF331B7A, 0xFF6344DE, 0xFFA98AFA),
      seed = 3.9f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "mulberry_sunburst",
      name = "Mulberry Sunburst",
      collection = PresetCollection.PURPLES,
      shader = CardShader.HORIZON,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF210B1E, 0xFF611C52, 0xFFA84284, 0xFFE694C2),
      seed = 2.1f,
      grain = 0.16f,
    ),

    // WARM (6)
    CardPreset(
      id = "ember_mesh",
      name = "Ember Mesh",
      collection = PresetCollection.WARM,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF120B0E, 0xFF541024, 0xFFC83440, 0xFFF2AA70),
      seed = 0.27f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "amber_sunburst",
      name = "Amber Sunburst",
      collection = PresetCollection.WARM,
      shader = CardShader.MESH,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF2B1A13, 0xFF8A4B24, 0xFFCC6E0C, 0xFFF5B26E),
      seed = 0.74f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "crimson_liquid",
      name = "Crimson Liquid",
      collection = PresetCollection.WARM,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF1E080C, 0xFF6E1224, 0xFFC42B3E, 0xFFF5827C),
      seed = 4.2f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "terracotta_clay",
      name = "Terracotta Clay",
      collection = PresetCollection.WARM,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF3A1D16, 0xFF8F4533, 0xFFD47B5B, 0xFFF2B999),
      seed = 1.6f,
      grain = 0.24f,
    ),
    CardPreset(
      id = "solar_gold",
      name = "Solar Gold",
      collection = PresetCollection.WARM,
      shader = CardShader.HORIZON,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFF291A08, 0xFF7A5114, 0xFFC9922C, 0xFFF7D67E),
      seed = 5.1f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "coral_nacre",
      name = "Coral Nacre",
      collection = PresetCollection.WARM,
      shader = CardShader.ORBS,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFF33151C, 0xFF9C3E4F, 0xFFE3786B, 0xFFFAD2B4),
      seed = 3.2f,
      grain = 0.18f,
    ),

    // LIGHT (4)
    CardPreset(
      id = "sandstone",
      name = "Sandstone Matte",
      collection = PresetCollection.LIGHT,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFE7DDD0, 0xFFC0AC91, 0xFFFAF5EC),
      seed = 0.41f,
      grain = 0.22f,
    ),
    CardPreset(
      id = "porcelain_pearl",
      name = "Porcelain Pearl",
      collection = PresetCollection.LIGHT,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFFECEAE6, 0xFFCFCCC4, 0xFFFAF9F7),
      seed = 0.19f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "sakura_frost",
      name = "Sakura Frost",
      collection = PresetCollection.LIGHT,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFFF3E2E6, 0xFFD9B2BE, 0xFFFCF4F6),
      seed = 0.58f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "alabaster_glass",
      name = "Alabaster Glass",
      collection = PresetCollection.LIGHT,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFFEAE7E0, 0xFFCFC8BA, 0xFFF9F7F2),
      seed = 1.8f,
      grain = 0.10f,
    ),
  )

  fun byId(id: String): CardPreset = all.firstOrNull { it.id == id } ?: all.first()

  fun byCollection(collection: PresetCollection?): List<CardPreset> = if (collection == null) {
    all
  } else {
    all.filter { it.collection == collection }
  }

  fun resolve(appearance: CardAppearance): CardSurfaceSpec = when (appearance) {
    is CardAppearance.Preset -> fromPreset(byId(appearance.presetId))
    is CardAppearance.Custom -> buildSpec(
      shader = appearance.shader,
      finish = appearance.finish,
      colors = appearance.colors,
      seed = appearance.seed,
      grain = appearance.grain,
    )
  }

  fun fromPreset(preset: CardPreset): CardSurfaceSpec = buildSpec(
    shader = preset.shader,
    finish = preset.finish,
    colors = preset.colors,
    seed = preset.seed,
    grain = preset.grain,
  )

  fun suggestNextPresetId(existingIds: List<String>): String {
    val lastId = existingIds.lastOrNull()
    val counts = existingIds.groupingBy { it }.eachCount()

    return all
      .filter { it.id != lastId }
      .minByOrNull { counts[it.id] ?: 0 }
      ?.id
      ?: all.first().id
  }

  private const val DARK_INK_LUMINANCE_THRESHOLD = 0.34f

  fun atmosphereForColors(colors: List<Color>): CardAtmosphere {
    val c0 = colors.getOrElse(0) { Color(0xFF0B0D14) }
    val c1 = colors.getOrElse(1) { c0 }
    val c2 = colors.getOrElse(2) { c1 }
    val count = colors.size.coerceIn(1, 4)

    val avgLuminance = (relativeLuminance(c0) * 0.45f) + (relativeLuminance(c1) * 0.35f) + (relativeLuminance(c2) * 0.20f)
    val useDarkInk = avgLuminance > DARK_INK_LUMINANCE_THRESHOLD
    val anchorAccent = if (count >= 3) c2 else c1

    return deriveAtmosphere(c0, c1, anchorAccent, useDarkInk)
  }

  private fun buildSpec(shader: CardShader, finish: CardFinish, colors: List<Long>, seed: Float, grain: Float): CardSurfaceSpec {
    val safeColors = if (colors.isEmpty()) listOf(0xFF0B0D14, 0xFF242B3A, 0xFF7B8AA6) else colors
    val c0 = Color(safeColors[0])
    val c1 = Color(safeColors.getOrElse(1) { safeColors[0] })
    val c2 = Color(safeColors.getOrElse(2) { safeColors.getOrElse(1) { safeColors[0] } })
    val c3 = Color(safeColors.getOrElse(3) { safeColors.getOrElse(2) { safeColors.getOrElse(1) { safeColors[0] } } })
    val count = safeColors.size.coerceIn(1, 4)

    val avgLuminance = (relativeLuminance(c0) * 0.45f) + (relativeLuminance(c1) * 0.35f) + (relativeLuminance(c2) * 0.20f)
    val useDarkInk = avgLuminance > DARK_INK_LUMINANCE_THRESHOLD
    val anchorAccent = if (count >= 3) c2 else c1

    return CardSurfaceSpec(
      shader = shader,
      finish = finish,
      color0 = c0,
      color1 = c1,
      color2 = c2,
      color3 = c3,
      colorCount = count,
      seed = seed,
      grain = grain.coerceIn(0f, 1f),
      useDarkInk = useDarkInk,
      ambientColor = anchorAccent,
      atmosphere = deriveAtmosphere(c0, c1, anchorAccent, useDarkInk),
    )
  }

  private fun deriveAtmosphere(c0: Color, c1: Color, accent: Color, isLightCard: Boolean): CardAtmosphere {
    val deepInk = Color(0xFF0A0C12)
    val warmSlate = Color(0xFF12151C)
    val crispWhite = Color(0xFFF6F7FA)
    val calmHue = lerp(c1, accent, 0.35f)

    return if (isLightCard) {
      val stageTop = lerp(c0, crispWhite, 0.22f)
      val stageBottom = lerp(calmHue, Color(0xFF9EA5B2), 0.30f)
      val dockSurface = lerp(c0, crispWhite, 0.80f)
      val tonalContainer = deriveLightTonalContainer(c0, c1, accent, dockSurface, crispWhite)
      val activeContainer = lerp(calmHue, deepInk, 0.78f)

      CardAtmosphere(
        stageTop = stageTop,
        stageBottom = stageBottom,
        stageGlow = lerp(accent, crispWhite, 0.45f),
        dockSurface = dockSurface,
        tonalContainer = tonalContainer,
        onTonalContainer = lerp(calmHue, deepInk, 0.86f),
        activeContainer = activeContainer,
        onActiveContainer = lerp(c0, crispWhite, 0.90f),
        onStage = lerp(calmHue, deepInk, 0.88f),
        onStageMuted = lerp(calmHue, deepInk, 0.62f),
      )
    } else {
      val stageTop = lerp(calmHue, deepInk, 0.74f)
      val stageBottom = lerp(c0, deepInk, 0.88f)
      val dockSurface = lerp(calmHue, warmSlate, 0.78f)
      val tonalContainer = deriveDarkTonalContainer(calmHue, dockSurface, crispWhite)
      val activeContainer = lerp(lerp(accent, crispWhite, 0.56f), Color(0xFFD8DEE9), 0.26f)

      CardAtmosphere(
        stageTop = stageTop,
        stageBottom = stageBottom,
        stageGlow = lerp(accent, calmHue, 0.35f),
        dockSurface = dockSurface,
        tonalContainer = tonalContainer,
        onTonalContainer = lerp(accent, crispWhite, 0.78f),
        activeContainer = activeContainer,
        onActiveContainer = lerp(c0, deepInk, 0.82f),
        onStage = crispWhite,
        onStageMuted = lerp(accent, crispWhite, 0.65f).copy(alpha = 0.72f),
      )
    }
  }

  private fun deriveLightTonalContainer(c0: Color, c1: Color, accent: Color, dockSurface: Color, crispWhite: Color): Color {
    val alpha = 0.78f
    val baseRgb = lerp(c1, crispWhite, 0.64f)
    val baseComposited = lerp(dockSurface, baseRgb, alpha)
    val dockOk = toOklch(dockSurface)
    val baseCompOk = toOklch(baseComposited)
    val minDeltaL = 0.028f
    val deltaL = dockOk.l - baseCompOk.l

    if (deltaL >= minDeltaL) {
      return baseRgb.copy(alpha = alpha)
    }

    val blend = ((minDeltaL - deltaL) / minDeltaL).coerceIn(0f, 1f)
    val anchor = listOf(toOklch(c0), toOklch(c1), toOklch(accent)).maxBy { it.c }
    val targetCompL = (dockOk.l - 0.050f).coerceAtLeast(0f)
    val targetRgbL = ((targetCompL - (1f - alpha) * dockOk.l) / alpha).coerceIn(0.68f, 0.96f)
    val baseOk = toOklch(baseRgb)
    val fallbackHue = if (anchor.c > 0.012f) anchor.h else baseOk.h
    val anchorMaxChroma = CardColorRecipe.maxChromaInSrgb(anchor.l, anchor.h)
    val anchorFill = if (anchorMaxChroma > 1e-4f) (anchor.c / anchorMaxChroma).coerceIn(0f, 1f) else 0f
    val gamutCap = CardColorRecipe.maxChromaInSrgb(targetRgbL, fallbackHue) * 0.85f
    val desiredChroma = minOf(maxOf(anchor.c * 0.65f, 0.042f * anchorFill), 0.044f, gamutCap)
    val fallbackChroma = maxOf(baseOk.c, desiredChroma).coerceAtMost(gamutCap)
    val fallbackRgb = Color(CardColorRecipe.oklchToPackedArgb(targetRgbL, fallbackChroma, fallbackHue))

    return lerp(baseRgb, fallbackRgb, blend).copy(alpha = alpha)
  }

  private fun deriveDarkTonalContainer(calmHue: Color, dockSurface: Color, crispWhite: Color): Color {
    val alpha = 0.24f
    val baseRgb = lerp(calmHue, crispWhite, 0.14f)
    val baseComposited = lerp(dockSurface, baseRgb, alpha)
    val dockOk = toOklch(dockSurface)
    val baseCompOk = toOklch(baseComposited)
    val minDeltaL = 0.036f
    val deltaL = baseCompOk.l - dockOk.l

    if (deltaL >= minDeltaL) {
      return baseRgb.copy(alpha = alpha)
    }

    val blend = ((minDeltaL - deltaL) / minDeltaL).coerceIn(0f, 1f)
    return lerp(calmHue, crispWhite, 0.14f + 0.24f * blend).copy(alpha = alpha)
  }

  private fun toOklch(color: Color): Oklch = CardColorRecipe.packedArgbToOklch(color.toArgb().toLong() and 0xFFFFFFFFL)

  fun relativeLuminance(color: Color): Float {
    val r = toLinear(color.red)
    val g = toLinear(color.green)
    val b = toLinear(color.blue)
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
  }

  private fun toLinear(channel: Float): Float = if (channel <= 0.04045f) {
    channel / 12.92f
  } else {
    ((channel + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
  }
}
