package app.cardnest.ui.components.card

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

enum class PresetCollection(val label: String) {
  LIGHT("Light"),
  METALS("Metals"),
  NEUTRALS("Neutrals"),
  BLUES("Blues"),
  GREENS("Greens"),
  WARM("Warm"),
  PURPLES("Purples"),
  MIXES("Mixes"),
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
  val isLight: Boolean,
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
  // A card with two far apart colors runs both across the screen: these are the left and right ends, and the plain tokens
  // above are the middle. On every other card the ends keep these defaults and twoTone is 0.
  val twoTone: Float = 0f,
  val stageStart: Color = stageBottom,
  val stageEnd: Color = stageBottom,
  val dockStart: Color = dockSurface,
  val dockEnd: Color = dockSurface,
  val tonalStart: Color = tonalContainer,
  val tonalEnd: Color = tonalContainer,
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
  // Ordered by hue within each family. A family opens with its light cards and never returns to them after the first dark one.
  // Exactly 8 curated presets per family (64 total) for clean 2x4 horizontal family sheets.
  val deckOrder: List<CardPreset> = listOf(
    // LIGHT (8)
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
      id = "butter_satin",
      name = "Butter Satin",
      collection = PresetCollection.LIGHT,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFEFE6C8, 0xFFD5C38F, 0xFFFBF7EA),
      seed = 1.25f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "apricot_milk",
      name = "Apricot Milk",
      collection = PresetCollection.LIGHT,
      shader = CardShader.HORIZON,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFFF2DED1, 0xFFD9B29A, 0xFFFCF4EE),
      seed = 2.4f,
      grain = 0.14f,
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
      id = "lavender_pearl",
      name = "Lavender Pearl",
      collection = PresetCollection.LIGHT,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFFE4DDF2, 0xFFB8A6DB, 0xFFF7F4FC),
      seed = 0.67f,
      grain = 0.15f,
    ),
    CardPreset(
      id = "glacier_frost",
      name = "Glacier Frost",
      collection = PresetCollection.LIGHT,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFFDCE8F4, 0xFFA2BCD9, 0xFFF4F8FC),
      seed = 0.31f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "matcha_ceramic",
      name = "Matcha Ceramic",
      collection = PresetCollection.LIGHT,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFDCE6D5, 0xFFA6BA9B, 0xFFF2F7EE),
      seed = 0.52f,
      grain = 0.20f,
    ),

    // METALS (8)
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
      id = "rose_gold",
      name = "Rose Gold",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFFD29A8C, 0xFFB87868, 0xFFFFE6DC),
      seed = 0.62f,
      grain = 0.22f,
    ),
    CardPreset(
      id = "copper_brushed",
      name = "Burnished Copper",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFF4A1F10, 0xFF94462A, 0xFFC8703F),
      seed = 0.56f,
      grain = 0.22f,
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
    CardPreset(
      id = "blue_titanium",
      name = "Blue Titanium",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF12243F, 0xFF2A4F80, 0xFF4F7FB8),
      seed = 0.44f,
      grain = 0.26f,
    ),
    CardPreset(
      id = "gunmetal_sunburst",
      name = "Gunmetal Sunburst",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF181D26, 0xFF3B4352, 0xFF8A95A8),
      seed = 0.58f,
      grain = 0.20f,
    ),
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

    // NEUTRALS (8)
    CardPreset(
      id = "dove_ceramic",
      name = "Dove Ceramic",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFD3D4D6, 0xFFB4B6BA, 0xFFF0F1F2),
      seed = 1.45f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "camel_satin",
      name = "Camel Satin",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFB98A5A, 0xFFCFA273, 0xFFE2BE94, 0xFFF2D9B8),
      seed = 2.2f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "onyx_matte",
      name = "Onyx Matte",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF030303, 0xFF0D0D0D, 0xFF191919, 0xFF282828),
      seed = 3.15f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "carbon_noir",
      name = "Carbon Noir",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF0C0E12, 0xFF1E222B, 0xFF566073),
      seed = 0.88f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "obsidian_glass",
      name = "Obsidian Glass",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF090A0D, 0xFF1A1D24, 0xFF424857, 0xFF838C9E),
      seed = 2.4f,
      grain = 0.12f,
    ),
    CardPreset(
      id = "soot_satin",
      name = "Soot Satin",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF141519, 0xFF272A32, 0xFF4F5563),
      seed = 0.33f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "graphite_sunburst",
      name = "Graphite Sunburst",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF1E2128, 0xFF424854, 0xFF8C94A6),
      seed = 0.65f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "espresso_weave",
      name = "Espresso Weave",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.MESH,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF1B1310, 0xFF442E24, 0xFF8C6854),
      seed = 0.92f,
      grain = 0.16f,
    ),

    // BLUES (8)
    CardPreset(
      id = "capri_crystal",
      name = "Capri Crystal",
      collection = PresetCollection.BLUES,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF2E9BF0, 0xFF55B0F7, 0xFF94CFFC, 0xFFCFEAFF),
      seed = 4.1f,
      grain = 0.10f,
    ),
    CardPreset(
      id = "cornflower_satin",
      name = "Cornflower Satin",
      collection = PresetCollection.BLUES,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF6F9BF0, 0xFF96B8F8, 0xFFC0D6FF, 0xFFE6EFFF),
      seed = 3.1f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "electric_indigo",
      name = "Electric Indigo",
      collection = PresetCollection.BLUES,
      shader = CardShader.ORBS,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF090D55, 0xFF1725A8, 0xFF293DF0, 0xFF596DFF),
      seed = 1.9f,
      grain = 0.12f,
    ),
    CardPreset(
      id = "ultramarine_sunburst",
      name = "Ultramarine Sunburst",
      collection = PresetCollection.BLUES,
      shader = CardShader.MESH,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF0C1B6B, 0xFF1734A8, 0xFF2653DF, 0xFF4A74F5),
      seed = 2.7f,
      grain = 0.14f,
    ),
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
      id = "iris_denim",
      name = "Iris Denim",
      collection = PresetCollection.BLUES,
      shader = CardShader.MESH,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF17223B, 0xFF314875, 0xFF7491C2),
      seed = 1.12f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "arctic_crystal",
      name = "Arctic Crystal",
      collection = PresetCollection.BLUES,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF06283F, 0xFF0B5C8F, 0xFF0E86C4, 0xFF1FA6E0),
      seed = 2.2f,
      grain = 0.10f,
    ),

    // GREENS (8)
    CardPreset(
      id = "mint_frost",
      name = "Mint Frost",
      collection = PresetCollection.GREENS,
      shader = CardShader.HORIZON,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF5FC9A4, 0xFF9BE3C8, 0xFFCFF5E6, 0xFFF0FFF9),
      seed = 0.68f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "petrol_frosted",
      name = "Petrol Frost",
      collection = PresetCollection.GREENS,
      shader = CardShader.HORIZON,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF06262E, 0xFF0A4C5C, 0xFF0F7286, 0xFF1A90A5),
      seed = 2.05f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "ocean_depths",
      name = "Ocean Depths",
      collection = PresetCollection.GREENS,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF06202B, 0xFF06504F, 0xFF0A8079, 0xFF14A396),
      seed = 6.1f,
      grain = 0.16f,
    ),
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
      id = "emerald_crystal",
      name = "Emerald Crystal",
      collection = PresetCollection.GREENS,
      shader = CardShader.ORBS,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF05291B, 0xFF0B6B47, 0xFF12945F, 0xFF1FB577),
      seed = 3.85f,
      grain = 0.12f,
    ),
    CardPreset(
      id = "jade_sunburst",
      name = "Jade Sunburst",
      collection = PresetCollection.GREENS,
      shader = CardShader.MESH,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF06281E, 0xFF0E5C46, 0xFF1B8A69, 0xFF2FA985),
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
      id = "cypress_frosted",
      name = "Cypress Frost",
      collection = PresetCollection.GREENS,
      shader = CardShader.HORIZON,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF10301F, 0xFF1F5A3C, 0xFF2F7D55),
      seed = 2.75f,
      grain = 0.16f,
    ),

    // WARM (8)
    CardPreset(
      id = "marigold_satin",
      name = "Marigold Satin",
      collection = PresetCollection.WARM,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFF0B010, 0xFFF9C93A, 0xFFFFE07A, 0xFFFFF3C4),
      seed = 5.1f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "tangerine_glow",
      name = "Tangerine Glow",
      collection = PresetCollection.WARM,
      shader = CardShader.ORBS,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFFF5821F, 0xFFFFA24A, 0xFFFFC27D, 0xFFFFE0B5),
      seed = 0.74f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "terracotta_clay",
      name = "Terracotta Clay",
      collection = PresetCollection.WARM,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF4A1F14, 0xFF8F3F28, 0xFFC05A35, 0xFFD9774B),
      seed = 1.6f,
      grain = 0.24f,
    ),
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
      id = "scarlet_satin",
      name = "Scarlet Satin",
      collection = PresetCollection.WARM,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF7A0F16, 0xFFB91C1C, 0xFFDC2F2F, 0xFFEF4444),
      seed = 3.2f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "crimson_liquid",
      name = "Crimson Liquid",
      collection = PresetCollection.WARM,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF1E080C, 0xFF7A0F22, 0xFFC41F38, 0xFFE8415A),
      seed = 4.2f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "oxblood_weave",
      name = "Oxblood Weave",
      collection = PresetCollection.WARM,
      shader = CardShader.HORIZON,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF210A0E, 0xFF571723, 0xFF992F42, 0xFFB8394E),
      seed = 2.6f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "mahogany_grain",
      name = "Mahogany Grain",
      collection = PresetCollection.WARM,
      shader = CardShader.METALLIC,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF210F0B, 0xFF57291E, 0xFFA65E46),
      seed = 0.38f,
      grain = 0.22f,
    ),

    // PURPLES (8)
    CardPreset(
      id = "peony_frost",
      name = "Peony Frost",
      collection = PresetCollection.PURPLES,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFFE8659F, 0xFFF58ABD, 0xFFFFC0DD, 0xFFFFEAF4),
      seed = 1.75f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "lilac_sunburst",
      name = "Lilac Sunburst",
      collection = PresetCollection.PURPLES,
      shader = CardShader.ORBS,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFFA98AE8, 0xFFC6A8F5, 0xFFE4D3FF, 0xFFF7F0FF),
      seed = 1.52f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "periwinkle_frosted",
      name = "Periwinkle Frost",
      collection = PresetCollection.PURPLES,
      shader = CardShader.ORBS,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF8F97F0, 0xFFB3BAFA, 0xFFD5D9FF, 0xFFF0F1FF),
      seed = 2.95f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "magenta_crystal",
      name = "Magenta Crystal",
      collection = PresetCollection.PURPLES,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF2A0822, 0xFF7A1257, 0xFFC4248A, 0xFFE0489F),
      seed = 4.65f,
      grain = 0.12f,
    ),
    CardPreset(
      id = "mulberry_sunburst",
      name = "Mulberry Sunburst",
      collection = PresetCollection.PURPLES,
      shader = CardShader.HORIZON,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF210B1E, 0xFF611C52, 0xFFA0307A, 0xFFBF4A97),
      seed = 2.1f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "plum_weave",
      name = "Plum Weave",
      collection = PresetCollection.PURPLES,
      shader = CardShader.MESH,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF1E1028, 0xFF4D2766, 0xFF8A56AD),
      seed = 0.95f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "amethyst_flow",
      name = "Amethyst Flow",
      collection = PresetCollection.PURPLES,
      shader = CardShader.FLUID,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFF190E2E, 0xFF4C2485, 0xFF8B5CE0, 0xFFA870F0),
      seed = 2.8f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "ultraviolet_silk",
      name = "Ultraviolet Glow",
      collection = PresetCollection.PURPLES,
      shader = CardShader.HORIZON,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF100A26, 0xFF331B7A, 0xFF6344DE, 0xFF7C6BF2),
      seed = 3.9f,
      grain = 0.14f,
    ),

    // MIXES (8: true multi-hue combinations)
    CardPreset(
      id = "peach_lilac",
      name = "Peach & Lilac",
      collection = PresetCollection.MIXES,
      shader = CardShader.FLUID,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFFB79BEA, 0xFFE3B5E0, 0xFFFFC9B0, 0xFFFFE9D6),
      seed = 5.45f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "sky_rose",
      name = "Sky & Rose",
      collection = PresetCollection.MIXES,
      shader = CardShader.MESH,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF5DB4F2, 0xFFA9C4F5, 0xFFFF9DBE, 0xFFFFD3DF),
      seed = 2.35f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "lemon_mint",
      name = "Lemon & Mint",
      collection = PresetCollection.MIXES,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF6FD3A8, 0xFFB9EBB0, 0xFFF3F29A, 0xFFFFFBD6),
      seed = 3.55f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "velvet_dusk",
      name = "Velvet Dusk",
      collection = PresetCollection.MIXES,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF0B0D12, 0xFF380B5E, 0xFF4A43D8, 0xFFF26E84),
      seed = 5.3f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "indigo_cyan",
      name = "Indigo & Cyan",
      collection = PresetCollection.MIXES,
      shader = CardShader.MESH,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF14104A, 0xFF2A35B0, 0xFF0E8FD0, 0xFF16BFD6),
      seed = 3.05f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "ink_vermilion",
      name = "Ink & Vermilion",
      collection = PresetCollection.MIXES,
      shader = CardShader.MESH,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFF0D1321, 0xFF22304D, 0xFFD9442E, 0xFFF78C6B),
      seed = 1.08f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "wine_tangerine",
      name = "Wine & Tangerine",
      collection = PresetCollection.MIXES,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF3A0620, 0xFF9A1638, 0xFFDB4218, 0xFFF0641E),
      seed = 1.85f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "fuchsia_coral",
      name = "Fuchsia & Coral",
      collection = PresetCollection.MIXES,
      shader = CardShader.ORBS,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF5A0A5E, 0xFFB5128A, 0xFFE8336E, 0xFFEE4B42),
      seed = 4.15f,
      grain = 0.14f,
    ),
  )

  // Keeps Obsidian Titanium first as default fallback and avoids clustering suggestions into one family.
  val all: List<CardPreset> = run {
    val byIdMap = deckOrder.associateBy { it.id }
    val priorityIds = listOf(
      "obsidian",
      "champagne",
      "sapphire_wave",
      "ocean_depths",
      "velvet_dusk",
      "ember_mesh",
      "porcelain_pearl",
      "indigo_cyan",
    )
    val prioritized = priorityIds.mapNotNull { byIdMap[it] }
    val remaining = deckOrder.filterNot { it.id in priorityIds }
    prioritized + remaining
  }

  private val byIdLookup: Map<String, CardPreset> = deckOrder.associateBy { it.id }

  fun byId(id: String): CardPreset = byIdLookup[id] ?: all.first()

  fun byCollection(collection: PresetCollection?): List<CardPreset> = if (collection == null) {
    deckOrder
  } else {
    deckOrder.filter { it.collection == collection }
  }

  fun swatchTint(preset: CardPreset): Color {
    val c0 = Color(preset.colors.first())
    val c1 = Color(preset.colors.getOrElse(1) { preset.colors.first() })
    val c2 = Color(preset.colors.getOrElse(2) { preset.colors.getOrElse(1) { preset.colors.first() } })
    return when (preset.collection) {
      PresetCollection.LIGHT -> lerp(c1, c0, 0.25f)
      PresetCollection.NEUTRALS -> lerp(c1, c2, 0.55f)
      PresetCollection.METALS -> lerp(c1, c2, 0.40f)
      PresetCollection.MIXES -> lerp(c2, c1, 0.25f)
      else -> lerp(c2, c1, 0.20f)
    }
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

  fun atmosphereForColors(colors: List<Color>, finish: CardFinish? = null): CardAtmosphere {
    val c0 = colors.getOrElse(0) { Color(0xFF0B0D14) }
    val c1 = colors.getOrElse(1) { c0 }
    val c2 = colors.getOrElse(2) { c1 }
    val c3 = colors.getOrElse(3) { c2 }
    val count = colors.size.coerceIn(1, 4)

    val useDarkInk = weightedLuminance(c0, c1, c2, c3, count) > DARK_INK_LUMINANCE_THRESHOLD
    val anchorAccent = if (count >= 3) c2 else c1

    return deriveAtmosphere(c0, c1, anchorAccent, c3, useDarkInk, finish)
  }

  /**
   * A room that stays dark, or light, whatever card is in it. The card lends it hue and colorfulness but never lightness, so
   * moving between a pale and a black card does not change how bright the screen is.
   */
  fun steadyAtmosphere(spec: CardSurfaceSpec, isLight: Boolean): CardAtmosphere {
    fun steady(color: Color, lightness: Float): Color {
      val tone = toOklch(color)
      return Color(CardColorRecipe.oklchToPackedArgb(lightness, minOf(tone.c, CardColorRecipe.maxChromaInSrgb(lightness, tone.h)), tone.h))
    }

    val body = if (isLight) 0.87f else 0.42f
    val base = if (isLight) 0.90f else 0.24f
    return deriveAtmosphere(steady(spec.color0, base), steady(spec.color1, body), steady(spec.ambientColor, body), steady(spec.color3, body), isLight, spec.finish)
  }

  /**
   * The same room with a dock that parts from [behind] it. A dark room is about as dark as its dock, and on some cards they would meet, so there the
   * dock goes a little darker, or lighter with its buttons where the room has no darkness left to give.
   */
  fun withDockApartFrom(room: CardAtmosphere, behind: Color): CardAtmosphere {
    fun ratio(a: Color, b: Color): Float {
      val first = relativeLuminance(a) + 0.05f
      val second = relativeLuminance(b) + 0.05f
      return maxOf(first, second) / minOf(first, second)
    }
    fun Color.at(lightness: Float): Color {
      val tone = toOklch(this)
      return Color(CardColorRecipe.oklchToPackedArgb(lightness, minOf(tone.c, CardColorRecipe.maxChromaInSrgb(lightness, tone.h)), tone.h))
    }
    if (room.isLight || ratio(room.dockSurface, behind) >= DOCK_CONTRAST) return room

    val own = toOklch(room.dockSurface).l
    val darker = generateSequence(own) { it - 0.005f }.takeWhile { it >= DARKEST_DOCK }.map { room.dockSurface.at(it) }
      .firstOrNull { relativeLuminance(it) < relativeLuminance(behind) && ratio(it, behind) >= DOCK_CONTRAST }
    val dock = darker ?: generateSequence(own) { it + 0.005f }.map { room.dockSurface.at(it) }
      .first { relativeLuminance(it) > relativeLuminance(behind) && ratio(it, behind) >= DOCK_CONTRAST }
    val raised = (toOklch(dock).l - own).coerceAtLeast(0f)
    val tonal = room.tonalContainer.at(toOklch(room.tonalContainer).l + raised)
    return room.copy(dockSurface = dock, dockStart = dock, dockEnd = dock, tonalContainer = tonal, tonalStart = tonal, tonalEnd = tonal, onTonalContainer = room.onTonalContainer.at((toOklch(room.onTonalContainer).l + raised).coerceAtMost(0.99f)))
  }

  private const val DOCK_CONTRAST = 1.32f
  private const val DARKEST_DOCK = 0.19f

  private fun buildSpec(shader: CardShader, finish: CardFinish, colors: List<Long>, seed: Float, grain: Float): CardSurfaceSpec {
    val safeColors = if (colors.isEmpty()) listOf(0xFF0B0D14, 0xFF242B3A, 0xFF7B8AA6) else colors
    val c0 = Color(safeColors[0])
    val c1 = Color(safeColors.getOrElse(1) { safeColors[0] })
    val c2 = Color(safeColors.getOrElse(2) { safeColors.getOrElse(1) { safeColors[0] } })
    val c3 = Color(safeColors.getOrElse(3) { safeColors.getOrElse(2) { safeColors.getOrElse(1) { safeColors[0] } } })
    val count = safeColors.size.coerceIn(1, 4)

    val useDarkInk = weightedLuminance(c0, c1, c2, c3, count) > DARK_INK_LUMINANCE_THRESHOLD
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
      atmosphere = deriveAtmosphere(c0, c1, anchorAccent, c3, useDarkInk, finish),
    )
  }

  private fun weightedLuminance(c0: Color, c1: Color, c2: Color, c3: Color, count: Int): Float = if (count >= 4) {
    (relativeLuminance(c0) * 0.38f) +
      (relativeLuminance(c1) * 0.30f) +
      (relativeLuminance(c2) * 0.18f) +
      (relativeLuminance(c3) * 0.14f)
  } else {
    (relativeLuminance(c0) * 0.45f) +
      (relativeLuminance(c1) * 0.35f) +
      (relativeLuminance(c2) * 0.20f)
  }

  // Lightness is fixed per role, so a button stands out equally on every card. The card only supplies hue and how colorful
  // the room may be: its body colors the dock and buttons, its accent colors the active pill.
  //
  // Where a card sits between two rules, both rooms are worked out and blended, so a slow drag never makes the room jump.
  private fun deriveAtmosphere(c0: Color, c1: Color, accent: Color, highlight: Color, isLightCard: Boolean, finish: CardFinish?): CardAtmosphere {
    fun room(body: RoomPigment): CardAtmosphere {
      // A pearl finish shows colors its pigments do not have, so a neutral pearl card lends the room its aqua and lilac.
      val nacre = if (isLightCard && finish == CardFinish.FROSTED_PEARL) 1f - body.vividness else 0f
      return blend((nacre - 0.35f) / 0.30f) { deriveRoom(body, c0, c1, accent, highlight, isLightCard, nacre, isPearly = it) }
    }

    val body = RoomPigment.strongest(isLightCard, toOklch(c1) to 1f, toOklch(c0) to 0.7f)
    val accentPull = RoomPigment.accentPull(toOklch(c0), toOklch(c1), toOklch(accent))
    return blend(accentPull) { usesAccent -> room(if (usesAccent) RoomPigment.strongest(isLightCard, toOklch(accent) to 1f) else body) }
  }

  private inline fun blend(amount: Float, room: (Boolean) -> CardAtmosphere): CardAtmosphere = when {
    amount <= 0f -> room(false)
    amount >= 1f -> room(true)
    else -> lerp(room(false), room(true), amount)
  }

  private fun lerp(a: CardAtmosphere, b: CardAtmosphere, t: Float) = CardAtmosphere(
    isLight = a.isLight,
    stageTop = lerp(a.stageTop, b.stageTop, t),
    stageBottom = lerp(a.stageBottom, b.stageBottom, t),
    stageGlow = lerp(a.stageGlow, b.stageGlow, t),
    dockSurface = lerp(a.dockSurface, b.dockSurface, t),
    tonalContainer = lerp(a.tonalContainer, b.tonalContainer, t),
    onTonalContainer = lerp(a.onTonalContainer, b.onTonalContainer, t),
    activeContainer = lerp(a.activeContainer, b.activeContainer, t),
    onActiveContainer = lerp(a.onActiveContainer, b.onActiveContainer, t),
    onStage = lerp(a.onStage, b.onStage, t),
    onStageMuted = lerp(a.onStageMuted, b.onStageMuted, t),
    twoTone = a.twoTone + (b.twoTone - a.twoTone) * t,
    stageStart = lerp(a.stageStart, b.stageStart, t),
    stageEnd = lerp(a.stageEnd, b.stageEnd, t),
    dockStart = lerp(a.dockStart, b.dockStart, t),
    dockEnd = lerp(a.dockEnd, b.dockEnd, t),
    tonalStart = lerp(a.tonalStart, b.tonalStart, t),
    tonalEnd = lerp(a.tonalEnd, b.tonalEnd, t),
  )

  private fun deriveRoom(body: RoomPigment, c0: Color, c1: Color, accent: Color, highlight: Color, isLightCard: Boolean, nacre: Float, isPearly: Boolean): CardAtmosphere {
    val glow = RoomPigment.strongest(isLightCard, toOklch(accent) to 1f, toOklch(c1) to 0.8f, toOklch(c0) to 0.6f)
    // On a two-tone card the accent stays out of the room, or a red corner turns a navy card's room brown.
    val calmHue = lerp(c1, accent, 0.35f * body.kinship(toOklch(accent)))

    return if (isLightCard) {
      val stageTopL = toOklch(lerp(c0, Color(0xFFF6F3ED), 0.18f)).l.coerceIn(0.925f, 0.955f)
      val left = RoomPigment.strongest(true, toOklch(c0) to 1f)
      val right = RoomPigment.strongest(true, toOklch(accent) to 1f)
      val twoTone = left.contrastWith(right)
      // Two-tone cards take the hue halfway round the color wheel, so sky and rose meet in lavender and never in gray.
      val middle = body.toward(left.toward(right, 0.5f), twoTone)

      // The pearl room skips the peach the card also shows: it is opposite aqua, and the two would meet in gray.
      fun pearl(own: RoomPigment, hue: Float, vividness: Float) = if (isPearly) RoomPigment(hue, vividness * nacre, own.richness) else own
      val room = pearl(middle, hue = 278f, vividness = 0.42f)
      val sky = pearl(middle, hue = 212f, vividness = 0.95f)
      val pill = pearl(middle, hue = 268f, vividness = 0.50f)

      fun floor(own: RoomPigment) = pearl(own.toward(middle, twoTone), hue = 322f, vividness = 0.62f)
        .floor(0.880f + 0.010f * nacre + 0.028f * twoTone, 0.008f, 0.036f + 0.012f * twoTone)
      // Pale orange under a cool room dims to beige, so the floor takes the card's middle color there.
      val beige = glow.warmth * ((0.45f - body.kinship(toOklch(accent))) / 0.15f).coerceIn(0f, 1f)

      val dock = room.dock(0.950f, 0.005f, 0.027f)
      val tonal = room.pale(0.850f - 0.008f * room.richness, 0.010f, 0.058f)

      val plain = CardAtmosphere(
        isLight = true,
        stageTop = sky.paleTint(stageTopL, 0.005f, 0.017f + 0.016f * twoTone),
        // The room stays quieter than the card however vivid the card is. Only the buttons follow it up.
        stageBottom = lerp(floor(glow), floor(RoomPigment.strongest(true, toOklch(c1) to 1f)), beige),
        stageGlow = lerp(accent, Color(0xFFF3EFE8), 0.45f),
        // The dock parts from the room by lightness, not by losing its color: beside a vivid card a faint tint reads as white.
        dockSurface = dock,
        tonalContainer = tonal,
        onTonalContainer = room.deep(0.270f, 0.012f, 0.040f),
        // Darkening a pale accent turns it into a different color, so the pill deepens the body instead.
        activeContainer = pill.deepAccent(0.335f, 0.014f, 0.075f),
        onActiveContainer = room.pale(0.975f, 0.006f, 0f),
        onStage = room.deep(0.240f, 0.012f, 0.030f),
        onStageMuted = room.deep(0.470f, 0.012f, 0.038f),
      )
      if (twoTone <= 0f) return plain

      val start = body.toward(left, twoTone)
      val end = body.toward(right, twoTone)
      plain.copy(
        twoTone = twoTone,
        stageStart = start.sideStage(),
        stageEnd = end.sideStage(),
        dockStart = lerp(dock, start.sideDock(), twoTone),
        dockEnd = lerp(dock, end.sideDock(), twoTone),
        tonalStart = lerp(tonal, start.sideTonal(), twoTone),
        tonalEnd = lerp(tonal, end.sideTonal(), twoTone),
      )
    } else {
      val deepInk = Color(0xFF0A0C12)
      // A highlight of a clearly different color, like the pink glow on a violet card, pulls the pill halfway toward itself.
      val glint = RoomPigment.strongest(false, toOklch(highlight) to 1f)
      val spark = glow.toward(glint, 0.5f * (1f - glow.kinship(toOklch(highlight))) * glint.vividness)
      val dockL = toOklch(lerp(calmHue, Color(0xFF12151C), 0.78f)).l.coerceIn(0.235f, 0.250f)

      CardAtmosphere(
        isLight = false,
        stageTop = lerp(calmHue, deepInk, 0.74f),
        stageBottom = lerp(c0, deepInk, 0.88f),
        stageGlow = lerp(accent, calmHue, 0.35f),
        dockSurface = body.deep(dockL, 0.008f, 0.024f + 0.018f * body.surplus),
        tonalContainer = body.deep(0.350f, 0.012f, 0.048f + 0.030f * body.surplus),
        onTonalContainer = body.pale(0.935f, 0.006f, 0.016f),
        activeContainer = spark.pale(0.865f, 0.010f, 0.058f),
        onActiveContainer = spark.deep(0.215f, 0.012f, 0.030f),
        onStage = body.pale(0.975f, 0.004f, 0f),
        onStageMuted = body.pale(0.765f, 0.010f, 0.026f),
      )
    }
  }

  // One hue of the card, spent on room colors at chosen lightnesses. Vividness is 0 for a neutral card and 1 for a rich one,
  // and richness keeps rising from there so a saturated card gets a more colorful room than a pastel one.
  private class RoomPigment(private val hue: Float, val vividness: Float, val richness: Float, val surplus: Float = 0f) {
    // Yellow reads as khaki once it is dimmed, so it leans toward honey.
    private val yellow = (if (hue <= 100f) 1f - (100f - hue) / 35f else 1f - (hue - 100f) / 15f).coerceIn(0f, 1f) * vividness

    // Pale yellows have too little color for that lean to reach them, yet turn khaki just the same.
    private val cream = (minOf(hue - 86f, 116f - hue) / 7f).coerceIn(0f, 1f) * (vividness / 0.25f).coerceIn(0f, 1f) * (1f - richness)
    private val honeyTurn = maxOf(12f * yellow, 14f * cream)
    private val orange = (1f - abs(hue - 72f) / 38f).coerceIn(0f, 1f) * richness

    // Yellow and orange also look dirty when they are both dim and muted, so their mid tones stay lighter and cleaner.
    private val sunny = (1f - (abs(hue - 78f) - 22f) / 14f).coerceIn(0f, 1f) * richness

    fun pale(lightness: Float, baseChroma: Float, extraChroma: Float): Color =
      tone(lightness, (baseChroma + extraChroma * vividness) * (1f + 0.18f * richness + 0.27f * sunny), hue - honeyTurn)

    fun dock(lightness: Float, baseChroma: Float, extraChroma: Float): Color =
      tone(lightness - 0.012f * richness, (baseChroma + extraChroma * vividness) * (1f + 0.50f * richness), hue - honeyTurn)

    fun floor(lightness: Float, baseChroma: Float, extraChroma: Float): Color =
      tone(lightness - 0.014f * richness + 0.026f * sunny + 0.018f * cream, (baseChroma + extraChroma * vividness) * (1f + 0.30f * richness + 0.30f * sunny), hue - honeyTurn)

    // 1 from orange through yellow, fading out toward red and green.
    val warmth: Float get() = (minOf(hue - 15f, 110f - hue) / 10f).coerceIn(0f, 1f)

    // Leaves richness out, for surfaces that should only hint at the card.
    fun paleTint(lightness: Float, baseChroma: Float, extraChroma: Float): Color =
      tone(lightness, baseChroma + extraChroma * vividness, hue - honeyTurn)

    // The two ends of a two-tone room. Peach and lemon turn beige and khaki at the lightness that suits blue or pink, so the
    // whole warm side sits lighter and carries more color.
    private val sunlit = (1f - (abs(hue - 78f) - 34f) / 12f).coerceIn(0f, 1f)

    fun sideStage(): Color = tone(0.900f + 0.038f * sunlit, (0.010f + 0.044f * vividness) * (1f + 0.45f * sunlit), hue)

    fun sideDock(): Color = tone(0.946f + 0.022f * sunlit, (0.007f + 0.030f * vividness) * (1f + 0.25f * sunlit), hue)

    fun sideTonal(): Color = tone(0.850f - 0.008f * richness + 0.026f * sunlit, (0.010f + 0.050f * vividness) * (1f + 0.70f * sunlit), hue)

    // 0 for one color family, 1 once the two are clearly different colors and both strong enough to notice.
    fun contrastWith(other: RoomPigment): Float {
      val apart = abs((other.hue - hue + 540f) % 360f - 180f)
      return ((apart - 40f) / 12f).coerceIn(0f, 1f) * ((minOf(vividness, other.vividness) - 0.25f) / 0.20f).coerceIn(0f, 1f)
    }

    // Travels along the color wheel rather than through its gray center.
    fun toward(other: RoomPigment, amount: Float): RoomPigment {
      val turn = (other.hue - hue + 540f) % 360f - 180f
      fun mix(a: Float, b: Float) = a + (b - a) * amount
      return RoomPigment((hue + turn * amount + 360f) % 360f, mix(vividness, other.vividness), mix(richness, other.richness))
    }

    // Deep yellow turns to mud and deep red turns to brown, so dark tones warm the first and cool the second.
    fun deep(lightness: Float, baseChroma: Float, extraChroma: Float): Color {
      val mud = (1f - abs(hue - 100f) / 45f).coerceIn(0f, 1f) * (1f - yellow)
      val rust = (1f - abs(hue - 22f) / 16f).coerceIn(0f, 1f)
      return tone(lightness, (baseChroma + extraChroma * vividness) * (1f - 0.5f * mud), hue - 14f * rust - 32f * yellow)
    }

    // Orange needs a little more light than other hues to read as burnt orange instead of plain brown.
    fun deepAccent(lightness: Float, baseChroma: Float, extraChroma: Float): Color =
      RoomPigment(hue - 10f * orange, vividness, richness).deep(lightness + 0.035f * orange, baseChroma, extraChroma * (1f + 0.5f * orange))

    fun kinship(other: Oklch): Float {
      val apart = abs((other.h - hue + 540f) % 360f - 180f)
      return 1f - ((apart - 40f) / 50f).coerceIn(0f, 1f)
    }

    private fun tone(lightness: Float, chroma: Float, hueDeg: Float): Color {
      val hue = (hueDeg + 360f) % 360f
      return Color(CardColorRecipe.oklchToPackedArgb(lightness, minOf(chroma, CardColorRecipe.maxChromaInSrgb(lightness, hue)), hue))
    }

    companion object {
      private const val NEUTRAL_CHROMA = 0.002f

      // The body colors most of the card, so the accent only takes over the room when the body is too gray to have a hue and
      // the accent is clearly the more colorful of the two.
      fun accentPull(c0: Oklch, c1: Oklch, accent: Oklch): Float {
        val grayness = ((0.032f - max(c0.c, c1.c)) / 0.012f).coerceIn(0f, 1f)
        val lead = 0.55f * accent.c / max(max(c1.c, c0.c * 0.7f), 1e-4f)
        return grayness * ((lead - 0.88f) / 0.12f).coerceIn(0f, 1f)
      }

      fun strongest(isLightCard: Boolean, vararg weighted: Pair<Oklch, Float>): RoomPigment {
        val source = weighted.maxBy { (color, weight) -> color.c * weight }.first
        val hue = if (source.c >= NEUTRAL_CHROMA) source.h else if (isLightCard) 75f else 265f
        return RoomPigment(
          hue = hue,
          vividness = ((source.c - 0.012f) / 0.098f).coerceIn(0f, 1f),
          richness = ((source.c - 0.110f) / 0.040f).coerceIn(0f, 1f),
          // Dark rooms can hold more color than light ones, so they keep following the card up to its most vivid.
          surplus = ((source.c - 0.095f) / 0.105f).coerceIn(0f, 1f),
        )
      }
    }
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
