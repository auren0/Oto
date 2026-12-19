package com.metrolist.android.playback

import com.metrolist.shared.settings.Settings

private const val AUDIBLE_VOLUME = 0.01f

fun PlayerConnection.toggleMute() {
    val current = volume.value
    if (current > AUDIBLE_VOLUME) {
        Settings.shared.previousVolume = current
        setVolume(0f)
    } else {
        setVolume(Settings.shared.previousVolume.takeIf { it > AUDIBLE_VOLUME } ?: 1f)
    }
}
