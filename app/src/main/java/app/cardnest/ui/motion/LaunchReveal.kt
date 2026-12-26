package app.cardnest.ui.motion

import androidx.compose.runtime.compositionLocalOf

// How far the first screen has arrived from under the splash: 0 hidden, 1 in place.
internal val LocalLaunchReveal = compositionLocalOf<() -> Float> { { 1f } }
