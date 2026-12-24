package app.cardnest.ui.components.card

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import kotlin.math.abs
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
  // Ordered as one continuous hue and lightness journey (single light-to-dark crossing after Brushed Champagne).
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

    // METALS (8: 2 light, then 6 dark)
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
      id = "raw_titanium",
      name = "Raw Titanium",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF393E47, 0xFF666E7A, 0xFFB0B8C5),
      seed = 0.44f,
      grain = 0.26f,
    ),
    CardPreset(
      id = "copper_brushed",
      name = "Burnished Copper",
      collection = PresetCollection.METALS,
      shader = CardShader.METALLIC,
      finish = CardFinish.BRUSHED_METAL,
      colors = listOf(0xFF472014, 0xFF8F4A2F, 0xFFE3A27B),
      seed = 0.56f,
      grain = 0.22f,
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
      id = "smoked_quartz",
      name = "Smoked Quartz",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.HORIZON,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF25262B, 0xFF4D5059, 0xFF8F939E),
      seed = 1.92f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "cinder_pearl",
      name = "Cinder Pearl",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.ORBS,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFF23252C, 0xFF4B4F5C, 0xFF9399AB),
      seed = 3.15f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "warm_stone",
      name = "Warm Stone",
      collection = PresetCollection.NEUTRALS,
      shader = CardShader.ORBS,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF3C3833, 0xFF666057, 0xFFA8A093),
      seed = 1.45f,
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
      id = "lapis_sunburst",
      name = "Lapis Sunburst",
      collection = PresetCollection.BLUES,
      shader = CardShader.HORIZON,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF101E4A, 0xFF2347A6, 0xFF5383F0, 0xFF9EC2FF),
      seed = 2.7f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "cornflower_satin",
      name = "Cornflower Satin",
      collection = PresetCollection.BLUES,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF243861, 0xFF476BA3, 0xFF88B0E6),
      seed = 3.1f,
      grain = 0.18f,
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
      id = "cerulean_pearl",
      name = "Cerulean Pearl",
      collection = PresetCollection.BLUES,
      shader = CardShader.ORBS,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFF0F2647, 0xFF215A9E, 0xFF5CA3E6, 0xFFB3DBFF),
      seed = 4.1f,
      grain = 0.14f,
    ),

    // GREENS (8)
    CardPreset(
      id = "petrol_frosted",
      name = "Petrol Frost",
      collection = PresetCollection.GREENS,
      shader = CardShader.HORIZON,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF0D252C, 0xFF1B5361, 0xFF3D8F9E, 0xFF86CDD6),
      seed = 2.05f,
      grain = 0.14f,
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
      colors = listOf(0xFF07241A, 0xFF126348, 0xFF28A677, 0xFF78E0B6),
      seed = 3.85f,
      grain = 0.12f,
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
      id = "olive_satin",
      name = "Olive Satin",
      collection = PresetCollection.GREENS,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF282D1C, 0xFF545F3B, 0xFF96A472),
      seed = 0.68f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "cypress_frosted",
      name = "Cypress Frost",
      collection = PresetCollection.GREENS,
      shader = CardShader.HORIZON,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF142921, 0xFF2E5948, 0xFF6C9E88),
      seed = 2.75f,
      grain = 0.16f,
    ),

    // WARM (8)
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
      id = "coral_nacre",
      name = "Coral Nacre",
      collection = PresetCollection.WARM,
      shader = CardShader.ORBS,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFF33151C, 0xFF9C3E4F, 0xFFE3786B, 0xFFFAD2B4),
      seed = 3.2f,
      grain = 0.18f,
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
      id = "oxblood_weave",
      name = "Oxblood Weave",
      collection = PresetCollection.WARM,
      shader = CardShader.HORIZON,
      finish = CardFinish.MICRO_WEAVE,
      colors = listOf(0xFF210A0E, 0xFF571723, 0xFF992F42, 0xFFD66D7E),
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
      seed = 1.38f,
      grain = 0.22f,
    ),

    // PURPLES (8)
    CardPreset(
      id = "dusty_rose",
      name = "Dusty Rose",
      collection = PresetCollection.PURPLES,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF472934, 0xFF824F61, 0xFFC791A3),
      seed = 1.75f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "magenta_crystal",
      name = "Magenta Crystal",
      collection = PresetCollection.PURPLES,
      shader = CardShader.FLUID,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF26091E, 0xFF781856, 0xFFC9388C, 0xFFFA8CC6),
      seed = 4.65f,
      grain = 0.12f,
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
      colors = listOf(0xFF190E2E, 0xFF4C2485, 0xFF8B5CE0, 0xFFD9B2FA),
      seed = 2.8f,
      grain = 0.16f,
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
      id = "periwinkle_frosted",
      name = "Periwinkle Frost",
      collection = PresetCollection.PURPLES,
      shader = CardShader.ORBS,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF23234D, 0xFF4A4D9E, 0xFF8C92E3),
      seed = 2.95f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "wisteria_dusk",
      name = "Wisteria Dusk",
      collection = PresetCollection.PURPLES,
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF261D38, 0xFF59467A, 0xFFA18BC7),
      seed = 1.52f,
      grain = 0.18f,
    ),

    // MIXES (8: true multi-hue combinations)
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
      id = "petrol_rust",
      name = "Petrol & Rust",
      collection = PresetCollection.MIXES,
      shader = CardShader.HORIZON,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0D242B, 0xFF1B5261, 0xFFC4603B, 0xFFF0A475),
      seed = 1.85f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "navy_apricot",
      name = "Navy & Apricot",
      collection = PresetCollection.MIXES,
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF0E1730, 0xFF1E356B, 0xFFE07D54, 0xFFFAC496),
      seed = 4.15f,
      grain = 0.18f,
    ),
    CardPreset(
      id = "forest_blush",
      name = "Forest & Blush",
      collection = PresetCollection.MIXES,
      shader = CardShader.FLUID,
      finish = CardFinish.FROSTED_PEARL,
      colors = listOf(0xFF0B241C, 0xFF185442, 0xFFCC6E82, 0xFFF5B8C4),
      seed = 3.55f,
      grain = 0.16f,
    ),
    CardPreset(
      id = "aubergine_lime",
      name = "Aubergine & Lime",
      collection = PresetCollection.MIXES,
      shader = CardShader.HORIZON,
      finish = CardFinish.LIQUID_GLASS,
      colors = listOf(0xFF1E0E29, 0xFF54216B, 0xFF8EB83B, 0xFFCBE882),
      seed = 2.35f,
      grain = 0.14f,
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
      id = "teal_lilac",
      name = "Teal & Lilac",
      collection = PresetCollection.MIXES,
      shader = CardShader.FLUID,
      finish = CardFinish.FROSTED_GLASS,
      colors = listOf(0xFF0B2429, 0xFF185C66, 0xFF9D7CE8, 0xFFD5C2FA),
      seed = 5.45f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "cocoa_sky",
      name = "Cocoa & Sky",
      collection = PresetCollection.MIXES,
      shader = CardShader.ORBS,
      finish = CardFinish.SUNBURST,
      colors = listOf(0xFF241712, 0xFF593A2E, 0xFF4B9CD3, 0xFF9BD4F5),
      seed = 3.05f,
      grain = 0.16f,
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
      "petrol_rust",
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

  fun atmosphereForColors(colors: List<Color>): CardAtmosphere {
    val c0 = colors.getOrElse(0) { Color(0xFF0B0D14) }
    val c1 = colors.getOrElse(1) { c0 }
    val c2 = colors.getOrElse(2) { c1 }
    val c3 = colors.getOrElse(3) { c2 }
    val count = colors.size.coerceIn(1, 4)

    val useDarkInk = weightedLuminance(c0, c1, c2, c3, count) > DARK_INK_LUMINANCE_THRESHOLD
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
      atmosphere = deriveAtmosphere(c0, c1, anchorAccent, useDarkInk),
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
  private fun deriveAtmosphere(c0: Color, c1: Color, accent: Color, isLightCard: Boolean): CardAtmosphere {
    val calmHue = lerp(c1, accent, 0.35f)
    val body = RoomPigment.strongest(isLightCard, toOklch(c1) to 1f, toOklch(c0) to 0.7f, toOklch(accent) to 0.55f)
    val glow = RoomPigment.strongest(isLightCard, toOklch(accent) to 1f, toOklch(c1) to 0.8f, toOklch(c0) to 0.6f)

    return if (isLightCard) {
      val stageTopL = toOklch(lerp(c0, Color(0xFFF6F3ED), 0.18f)).l.coerceIn(0.925f, 0.955f)

      CardAtmosphere(
        stageTop = body.pale(stageTopL, 0.005f, 0.017f),
        stageBottom = body.pale(0.880f, 0.008f, 0.038f),
        stageGlow = lerp(accent, Color(0xFFF3EFE8), 0.45f),
        dockSurface = body.pale(0.957f, 0.004f, 0.012f),
        tonalContainer = body.pale(0.862f, 0.009f, 0.045f),
        onTonalContainer = body.deep(0.270f, 0.012f, 0.040f),
        activeContainer = glow.deep(0.335f, 0.014f, 0.075f),
        onActiveContainer = glow.pale(0.975f, 0.006f, 0f),
        onStage = body.deep(0.240f, 0.012f, 0.030f),
        onStageMuted = body.deep(0.470f, 0.012f, 0.038f),
      )
    } else {
      val deepInk = Color(0xFF0A0C12)
      val dockL = toOklch(lerp(calmHue, Color(0xFF12151C), 0.78f)).l.coerceIn(0.235f, 0.250f)

      CardAtmosphere(
        stageTop = lerp(calmHue, deepInk, 0.74f),
        stageBottom = lerp(c0, deepInk, 0.88f),
        stageGlow = lerp(accent, calmHue, 0.35f),
        dockSurface = body.deep(dockL, 0.008f, 0.024f),
        tonalContainer = body.deep(0.350f, 0.012f, 0.048f),
        onTonalContainer = body.pale(0.935f, 0.006f, 0.016f),
        activeContainer = glow.pale(0.865f, 0.010f, 0.058f),
        onActiveContainer = glow.deep(0.215f, 0.012f, 0.030f),
        onStage = body.pale(0.975f, 0.004f, 0f),
        onStageMuted = body.pale(0.765f, 0.010f, 0.026f),
      )
    }
  }

  // One hue of the card, spent on room colors at chosen lightnesses. Vividness is 0 for a neutral card and 1 for a rich one.
  private class RoomPigment(private val hue: Float, private val vividness: Float) {
    fun pale(lightness: Float, baseChroma: Float, extraChroma: Float): Color = tone(lightness, baseChroma + extraChroma * vividness, hue)

    // Deep yellow turns to mud and deep red turns to brown, so dark tones hold back the first and cool the second.
    fun deep(lightness: Float, baseChroma: Float, extraChroma: Float): Color {
      val mud = (1f - abs(hue - 100f) / 45f).coerceIn(0f, 1f)
      val rust = (1f - abs(hue - 22f) / 16f).coerceIn(0f, 1f)
      return tone(lightness, (baseChroma + extraChroma * vividness) * (1f - 0.5f * mud), hue - 14f * rust)
    }

    private fun tone(lightness: Float, chroma: Float, hueDeg: Float): Color {
      val hue = (hueDeg + 360f) % 360f
      return Color(CardColorRecipe.oklchToPackedArgb(lightness, minOf(chroma, CardColorRecipe.maxChromaInSrgb(lightness, hue)), hue))
    }

    companion object {
      private const val NEUTRAL_CHROMA = 0.008f

      fun strongest(isLightCard: Boolean, vararg weighted: Pair<Oklch, Float>): RoomPigment {
        val source = weighted.maxBy { (color, weight) -> color.c * weight }.first
        val hue = if (source.c >= NEUTRAL_CHROMA) source.h else if (isLightCard) 75f else 265f
        return RoomPigment(hue, vividness = ((source.c - 0.012f) / 0.098f).coerceIn(0f, 1f))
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
