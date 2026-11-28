package app.cardnest.ui.components.card

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.cardnest.domain.model.CardAppearance
import app.cardnest.domain.model.CardFinish
import app.cardnest.domain.model.CardShader
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

data class CardPreset(
  val id: String,
  val name: String,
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

data class PaletteGroup(
  val name: String,
  val swatches: List<Long>,
)

object CardPresets {
  val paletteGroups: List<PaletteGroup> = listOf(
    PaletteGroup(
      name = "Neutrals & Metals",
      swatches = listOf(0xFF0B0D12, 0xFF1D222C, 0xFF505866, 0xFFCBD2DC, 0xFFD6C3A0, 0xFF8A623C),
    ),
    PaletteGroup(
      name = "Deep Bases",
      swatches = listOf(0xFF0F172A, 0xFF172554, 0xFF064E3B, 0xFF380B5E, 0xFF4A0A1E, 0xFF2B1A13),
    ),
    PaletteGroup(
      name = "Rich Mid-Tones",
      swatches = listOf(0xFF2454D6, 0xFF0D8A80, 0xFF109E75, 0xFF4A43D8, 0xFFC82838, 0xFFCC6E0C),
    ),
    PaletteGroup(
      name = "Luminous Highlights",
      swatches = listOf(0xFF3CB4EC, 0xFF68D9AF, 0xFF9F84F2, 0xFFF26E84, 0xFFF5B26E, 0xFFE5B84B),
    ),
  )

  val all: List<CardPreset> = listOf(
    CardPreset(
      id = "obsidian",
      name = "Obsidian Titanium",
      shader = CardShader.METALLIC,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0B0D14, 0xFF242B3A, 0xFF7B8AA6),
      seed = 0.14f,
      grain = 0.28f,
    ),
    CardPreset(
      id = "champagne",
      name = "Brushed Champagne",
      shader = CardShader.METALLIC,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFFCBB492, 0xFF947750, 0xFFFFF4E0),
      seed = 0.37f,
      grain = 0.24f,
    ),
    CardPreset(
      id = "sandstone",
      name = "Sandstone Matte",
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFFE7DDD0, 0xFFC0AC91, 0xFFFAF5EC),
      seed = 0.41f,
      grain = 0.22f,
    ),
    CardPreset(
      id = "aurora_silk",
      name = "Aurora Silk",
      shader = CardShader.SILK,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0F172A, 0xFF064E3B, 0xFF109E75, 0xFF68D9AF),
      seed = 1.4f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "sapphire_wave",
      name = "Sapphire Wave",
      shader = CardShader.SILK,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0F172A, 0xFF172554, 0xFF2454D6, 0xFF3CB4EC),
      seed = 4.5f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "ember_mesh",
      name = "Ember Mesh",
      shader = CardShader.MESH,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF120B0E, 0xFF541024, 0xFFC83440, 0xFFF2AA70),
      seed = 0.27f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "ocean_depths",
      name = "Ocean Depths",
      shader = CardShader.FLUID,
      finish = CardFinish.ANODIZED_GRAIN,
      colors = listOf(0xFF0F172A, 0xFF064E3B, 0xFF0D8A80, 0xFF3CB4EC),
      seed = 6.1f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "velvet_dusk",
      name = "Velvet Dusk",
      shader = CardShader.ORBS,
      finish = CardFinish.SATIN_MATTE,
      colors = listOf(0xFF0B0D12, 0xFF380B5E, 0xFF4A43D8, 0xFFF26E84),
      seed = 5.3f,
      grain = 0.20f,
    ),
    CardPreset(
      id = "glacier_frost",
      name = "Glacier Fluted",
      shader = CardShader.MESH,
      finish = CardFinish.FLUTED_GLASS,
      colors = listOf(0xFFDCE8F4, 0xFFA2BCD9, 0xFFF4F8FC),
      seed = 0.31f,
      grain = 0.14f,
    ),
    CardPreset(
      id = "sunset_fluted",
      name = "Amber Fluted",
      shader = CardShader.MESH,
      finish = CardFinish.FLUTED_GLASS,
      colors = listOf(0xFF2B1A13, 0xFF8A4B24, 0xFFCC6E0C, 0xFFF5B26E),
      seed = 0.74f,
      grain = 0.16f,
    ),
  )

  fun byId(id: String): CardPreset = all.firstOrNull { it.id == id } ?: all.first()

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

  // Arc-style circular OKLab orbital wheel sampler:
  // dx, dy in [-1..1] inside unit circle (center = neutral/metal, rim = curated jewel hue)
  // tone in [0..1] (0 = Obsidian dark, 0.5 = Jewel mid, 1 = Champagne/Sandstone light)
  fun sampleOrbitalWheel(dx: Float, dy: Float, tone: Float): Color {
    val radius = hypot(dx, dy).coerceIn(0f, 1f)
    val angle = atan2(dy.toDouble(), dx.toDouble())
    val t = tone.coerceIn(0f, 1f)

    val lightness = 0.22f + t * 0.68f - radius * 0.06f * (1f - t)
    val toneBell = sin((0.15f + t * 0.75f) * Math.PI).toFloat().coerceIn(0.18f, 1f)
    val chroma = (radius.pow(1.15f) * 0.135f * toneBell)

    val a = (chroma * cos(angle)).toFloat()
    val b = (chroma * sin(angle)).toFloat()
    return oklabToSrgbColor(lightness.coerceIn(0.14f, 0.94f), a, b)
  }

  fun oklabToSrgbColor(l: Float, a: Float, b: Float): Color {
    val l_ = l + 0.3963377774f * a + 0.2158037573f * b
    val m_ = l - 0.1055613458f * a - 0.0638541728f * b
    val s_ = l - 0.0894841775f * a - 1.2914855480f * b

    val l3 = l_ * l_ * l_
    val m3 = m_ * m_ * m_
    val s3 = s_ * s_ * s_

    val rLin = +4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3
    val gLin = -1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3
    val bLin = -0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3

    return Color(
      red = linearToSrgb(rLin).coerceIn(0f, 1f),
      green = linearToSrgb(gLin).coerceIn(0f, 1f),
      blue = linearToSrgb(bLin).coerceIn(0f, 1f),
      alpha = 1f,
    )
  }

  private fun buildSpec(shader: CardShader, finish: CardFinish, colors: List<Long>, seed: Float, grain: Float): CardSurfaceSpec {
    val safeColors = if (colors.isEmpty()) listOf(0xFF0B0D14, 0xFF242B3A, 0xFF7B8AA6) else colors
    val c0 = Color(safeColors[0])
    val c1 = Color(safeColors.getOrElse(1) { safeColors[0] })
    val c2 = Color(safeColors.getOrElse(2) { safeColors.getOrElse(1) { safeColors[0] } })
    val c3 = Color(safeColors.getOrElse(3) { safeColors.getOrElse(2) { safeColors.getOrElse(1) { safeColors[0] } } })
    val count = safeColors.size.coerceIn(1, 4)

    val avgLuminance = (relativeLuminance(c0) * 0.45f) + (relativeLuminance(c1) * 0.35f) + (relativeLuminance(c2) * 0.20f)
    val useDarkInk = avgLuminance > 0.42f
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
      val tonalContainer = lerp(c1, crispWhite, 0.64f).copy(alpha = 0.78f)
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
      val tonalContainer = lerp(calmHue, crispWhite, 0.14f).copy(alpha = 0.24f)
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

  private fun linearToSrgb(channel: Float): Float {
    val c = channel.coerceAtLeast(0f)
    return if (c <= 0.0031308f) {
      c * 12.92f
    } else {
      (1.055f * c.toDouble().pow(1.0 / 2.4) - 0.055).toFloat()
    }
  }
}
