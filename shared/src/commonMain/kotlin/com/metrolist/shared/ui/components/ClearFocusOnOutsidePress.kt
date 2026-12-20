package com.metrolist.shared.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusTargetModifierNode
import androidx.compose.ui.focus.Focusability
import androidx.compose.ui.focus.getFocusedRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession

/**
 * Drops focus after a tap or click that did not land in the focused text field, so fields lose their cursor and
 * keyboard and clicked buttons do not stay highlighted. Events are only observed, never consumed, and keyboard
 * navigation produces no pointer events, so its focus highlight stays.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearFocusOnOutsidePress(
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val currentOnClear = rememberUpdatedState(onClear)
    val textInput = remember { TextInputSessions() }
    val clear =
        remember(focusManager, keyboard) {
            {
                currentOnClear.value?.invoke() ?: focusManager.clearFocus()
                keyboard?.hide()
                Unit
            }
        }
    InterceptPlatformTextInput(interceptor = textInput) {
        Box(modifier.then(OutsidePressElement(textInput, clear)), content = content)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
private class TextInputSessions : PlatformTextInputInterceptor {
    private var count = 0
    val active: Boolean get() = count > 0

    override suspend fun interceptStartInputMethod(
        request: PlatformTextInputMethodRequest,
        nextHandler: PlatformTextInputSession,
    ): Nothing {
        count++
        try {
            nextHandler.startInputMethod(request)
        } finally {
            count--
        }
    }
}

private data class OutsidePressElement(
    val textInput: TextInputSessions,
    val clear: () -> Unit,
) : ModifierNodeElement<OutsidePressNode>() {
    override fun create() = OutsidePressNode(textInput, clear)

    override fun update(node: OutsidePressNode) {
        node.textInput = textInput
        node.clear = clear
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "clearFocusOnOutsidePress"
    }
}

private class OutsidePressNode(
    var textInput: TextInputSessions,
    var clear: () -> Unit,
) : DelegatingNode() {
    // Never focused itself; it only reports where the focused descendant is.
    private val focusTarget = delegate(FocusTargetModifierNode(focusability = Focusability.Never))

    init {
        delegate(
            SuspendingPointerInputModifierNode {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val focusedBefore = focusedRect()
                    var moved = false
                    var clearedEarly = false
                    do {
                        val change =
                            awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                                ?: return@awaitEachGesture
                        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                        // Release is handled before the pressed element sees it, so nothing it does can keep the
                        // field focused, and a click that opens a field still focuses it afterwards.
                        if (!change.pressed && !moved && focusedBefore != null && !focusedBefore.contains(down.position) &&
                            focusedRect() == focusedBefore
                        ) {
                            clear()
                            clearedEarly = true
                        }
                    } while (change.pressed)
                    // The final pass runs after the pressed element has handled the release, which may have focused it.
                    awaitPointerEvent(PointerEventPass.Final)
                    val focused = focusedRect() ?: return@awaitEachGesture
                    if (moved) return@awaitEachGesture
                    val keep =
                        if (focused.contains(down.position)) {
                            textInput.active
                        } else {
                            // The press moved focus elsewhere on purpose, for example to open a search field.
                            focused != focusedBefore || clearedEarly
                        }
                    if (!keep) clear()
                }
            },
        )
    }

    private fun focusedRect(): Rect? = if (focusTarget.focusState.hasFocus) focusTarget.getFocusedRect() else null
}
