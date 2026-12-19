package com.metrolist.shared.playback

import com.metrolist.shared.settings.Settings

const val MIN_VOLUME_LIMIT_PERCENT = 10
const val MAX_VOLUME_LIMIT_PERCENT = 100

/** Multiplier for the final player output; it caps the player without rewriting the saved player volume. */
fun volumeLimitGain(): Float =
    Settings.shared.volumeLimit.coerceIn(MIN_VOLUME_LIMIT_PERCENT, MAX_VOLUME_LIMIT_PERCENT) /
        MAX_VOLUME_LIMIT_PERCENT.toFloat()
