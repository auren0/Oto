package com.metrolist.shared.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction

/** IME options of a single line field whose action key does what the dialog's confirm button does. */
val ConfirmKeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)

/** The matching action of a value based field. [enabled] is the enabled state of the confirm button. */
fun confirmKeyboardActions(
    enabled: Boolean,
    onConfirm: () -> Unit,
) = KeyboardActions(onDone = { if (enabled) onConfirm() })

/**
 * Runs [onConfirm] on Enter from a hardware keyboard while [enabled], like the confirm button of the dialog. A
 * [multiline] field keeps Enter for a new line and confirms on Ctrl or Cmd with Enter. Apply it to text fields, not to a
 * whole dialog, so Enter on a focused Cancel button still cancels.
 */
fun Modifier.onEnterConfirm(
    enabled: Boolean = true,
    multiline: Boolean = false,
    onConfirm: () -> Unit,
): Modifier =
    onPreviewKeyEvent { event ->
        val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
        if (!enter || (multiline && !event.isCtrlPressed && !event.isMetaPressed)) return@onPreviewKeyEvent false
        if (event.type == KeyEventType.KeyDown && enabled) onConfirm()
        true
    }

/**
 * Gives a confirm button the first focus of its dialog, so Enter presses it. Never use it on an action that deletes,
 * clears or signs out: there Enter must work only after the person moved the focus to the button.
 */
@Composable
fun Modifier.initialFocus(enabled: Boolean = true): Modifier {
    val requester = remember { FocusRequester() }
    // A disabled button cannot take focus, so a button that enables later gets it then.
    LaunchedEffect(enabled) { if (enabled) requester.requestFocus() }
    return focusRequester(requester)
}

/** Window key handler that closes a dialog window on Escape; dialog windows do not do it on their own. */
fun closeOnEscape(onClose: () -> Unit): (KeyEvent) -> Boolean =
    { event ->
        val escape = event.key == Key.Escape
        if (escape && event.type == KeyEventType.KeyDown) onClose()
        escape
    }
