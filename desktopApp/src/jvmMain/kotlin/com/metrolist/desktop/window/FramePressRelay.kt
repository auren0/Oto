package com.metrolist.desktop.window

import java.awt.Component
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Toolkit
import java.awt.event.InputEvent
import java.awt.event.MouseEvent
import javax.swing.SwingUtilities

/**
 * Windows takes presses on the title bar and resize border itself, so Compose never learns about them and open menus
 * and focused fields stay as they are. This repeats such a press as an ordinary click on [layer].
 */
internal fun relayFramePress(
    layer: Component,
    isInteractive: (x: Float, y: Float) -> Boolean,
) {
    val point = MouseInfo.getPointerInfo()?.location ?: return
    SwingUtilities.convertPointFromScreen(point, layer)
    val scale = layer.graphicsConfiguration?.defaultTransform ?: return
    // A click on a live control would activate it. Outside the window, popups still treat it as a click elsewhere.
    if (isInteractive((point.x * scale.scaleX).toFloat(), (point.y * scale.scaleY).toFloat())) {
        point.setLocation(Point(-1, -1))
    }
    val queue = Toolkit.getDefaultToolkit().systemEventQueue
    listOf(
        MouseEvent.MOUSE_PRESSED to InputEvent.BUTTON1_DOWN_MASK,
        MouseEvent.MOUSE_RELEASED to 0,
    ).forEach { (id, modifiers) ->
        queue.postEvent(
            MouseEvent(layer, id, System.currentTimeMillis(), modifiers, point.x, point.y, 1, false, MouseEvent.BUTTON1),
        )
    }
}
