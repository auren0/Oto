package com.metrolist.shared.ui.navigation

import com.metrolist.shared.api.isAlbumBrowseId
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

/**
 * Whether YouTube has an artist page for this credit. Imported, local and history credits carry
 * placeholder ids that only the database knows, and opening them can only fail.
 */
@OptIn(ExperimentalContracts::class)
fun String?.isBrowsableArtistId(): Boolean {
    contract { returns(true) implies (this@isBrowsableArtistId != null) }
    return !isNullOrBlank() &&
        !startsWith("LA") &&
        !startsWith("LH:") &&
        !startsWith("history-artist:") &&
        this != "unknown"
}

/** A podcast episode carries its show's id where a song carries its album's. */
@OptIn(ExperimentalContracts::class)
fun String?.isPodcastShowId(): Boolean {
    contract { returns(true) implies (this@isPodcastShowId != null) }
    return this != null && startsWith("MPSP")
}

fun String?.isBrowsableAlbumId(): Boolean = isAlbumBrowseId() || this?.startsWith("FEmusic_library_privately_owned_release") == true

/** Whether an album link leads anywhere: an album page, or the show of a podcast episode. */
@OptIn(ExperimentalContracts::class)
fun String?.isOpenableAlbumId(): Boolean {
    contract { returns(true) implies (this@isOpenableAlbumId != null) }
    return isBrowsableAlbumId() || isPodcastShowId()
}
