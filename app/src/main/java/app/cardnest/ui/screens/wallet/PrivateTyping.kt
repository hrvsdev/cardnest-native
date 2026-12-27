package app.cardnest.ui.screens.wallet

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest

/** Asks the keyboard not to learn from what is typed into the fields of [content], as it can be part of a card. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PrivateTyping(content: @Composable () -> Unit) {
  InterceptPlatformTextInput({ request, next ->
    next.startInputMethod(object : PlatformTextInputMethodRequest {
      override fun createInputConnection(outAttributes: EditorInfo): InputConnection {
        val connection = request.createInputConnection(outAttributes)
        outAttributes.imeOptions = outAttributes.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        return connection
      }
    })
  }, content)
}
