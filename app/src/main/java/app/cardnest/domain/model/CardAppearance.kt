package app.cardnest.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class CardShader {
  MESH,
  SILK,
  ORBS,
  FLUID,
  METALLIC,
}

@Serializable
enum class CardFinish {
  ANODIZED_GRAIN,
  SATIN_MATTE,
  BRUSHED_METAL,
  FLUTED_GLASS,
  LIQUID_GLASS,
  FROSTED_PEARL,
  MICRO_WEAVE,
}

@Serializable
sealed interface CardAppearance {
  @Serializable
  @SerialName("preset")
  data class Preset(
    val presetId: String,
  ) : CardAppearance

  @Serializable
  @SerialName("custom")
  data class Custom(
    val shader: CardShader,
    val finish: CardFinish,
    val colors: List<Long>,
    val seed: Float = 0f,
    val grain: Float = 0.25f,
  ) : CardAppearance
}
