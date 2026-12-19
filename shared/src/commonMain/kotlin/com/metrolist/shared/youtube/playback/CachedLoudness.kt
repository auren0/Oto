package com.metrolist.shared.youtube.playback

import com.metrolist.shared.db.entities.FormatEntity

// A source can omit loudness or the codec details a new row needs; neither should erase the loudness already known.
fun PlaybackResource.cachedFormatKeepingLoudness(
    fresh: FormatEntity?,
    previous: FormatEntity?,
): FormatEntity? =
    (fresh ?: previous)?.let {
        it.copy(
            loudnessDb = loudnessDb ?: previous?.loudnessDb,
            perceptualLoudnessDb = perceptualLoudnessDb ?: previous?.perceptualLoudnessDb,
        )
    }
