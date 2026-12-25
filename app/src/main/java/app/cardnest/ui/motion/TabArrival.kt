package app.cardnest.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * True for the first pass after a tab opens. A tab catches up with changes made while it was hidden, and those should already be
 * in place as it slides in, not play as an animation.
 */
class TabArrival(var isArriving: Boolean = true)

@Composable
fun rememberTabArrival(isActive: Boolean): TabArrival = remember(isActive) { TabArrival() }
