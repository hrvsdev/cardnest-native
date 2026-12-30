package app.cardnest.ui.screens.wallet

import androidx.compose.ui.graphics.Color
import app.cardnest.ui.components.card.CardPresets
import org.junit.Assert.assertTrue
import org.junit.Test

class AddCardRoomTest {
  private fun ratio(a: Color, b: Color): Float {
    val first = CardPresets.relativeLuminance(a) + 0.05f
    val second = CardPresets.relativeLuminance(b) + 0.05f
    return maxOf(first, second) / minOf(first, second)
  }

  @Test
  fun dockStandsOutFromTheRoomOnEveryLook() {
    val problems = mutableListOf<String>()
    for (preset in CardPresets.all) for (isLight in listOf(true, false)) {
      val spec = CardPresets.fromPreset(preset)
      val room = addCardRoom(spec, isLight)
      fun check(minimum: Float, a: Color, b: Color, role: String) {
        if (ratio(a, b) < minimum) problems += "${preset.id} ${if (isLight) "light" else "dark"} $role ${ratio(a, b)}"
      }
      check(1.25f, room.dockSurface, behindDock(room, spec), "dock on room")
      check(1.25f, room.tonalContainer, room.dockSurface, "button on dock")
      check(7f, room.onTonalContainer, room.tonalContainer, "button text")
      check(7f, room.onStage, room.dockSurface, "values")
      check(4.5f, room.onStage.copy(alpha = QUIET).over(room.dockSurface), room.dockSurface, "labels")
      check(3.3f, room.onStage.copy(alpha = EXAMPLE).over(room.dockSurface), room.dockSurface, "examples")
      check(4.5f, room.onStage, room.tonalContainer, "chosen type's name")
      check(4.5f, room.onStageMuted, room.dockSurface, "muted text")
    }
    assertTrue(problems.joinToString("\n"), problems.isEmpty())
  }

  private fun Color.over(under: Color) = Color(red * alpha + under.red * (1f - alpha), green * alpha + under.green * (1f - alpha), blue * alpha + under.blue * (1f - alpha))
}
