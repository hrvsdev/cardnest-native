package app.cardnest.ui.components

import androidx.compose.ui.graphics.Color

// Studio controls are composed in these stand-in colours, and roomControlColors swaps in the live ones while drawing.
// Passing the animated colours to each button instead recomposes every button on every frame of a room change.
internal object ControlInk {
  val TONAL = Color.Black
  val ON_TONAL = Color.Red
  val ACTIVE = Color.Green
  val ON_ACTIVE = Color.Blue
}
