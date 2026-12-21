package com.metrolist.shared.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** How long a reload has to last before the screen shows that it is loading. Shorter reloads swap the content silently. */
const val LOADING_INDICATOR_DELAY_MILLIS = 300L

/**
 * True once [active] has been true for [delayMillis] without a break, and false again as soon as it ends. Use it for
 * loading indicators, so a quick reload of the same screen does not flash a spinner or dim the content.
 */
@Composable
fun rememberDelayedFlag(
    active: Boolean,
    delayMillis: Long = LOADING_INDICATOR_DELAY_MILLIS,
): Boolean {
    var elapsed by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if (active) {
            delay(delayMillis)
            elapsed = true
        } else {
            elapsed = false
        }
    }
    return active && elapsed
}
