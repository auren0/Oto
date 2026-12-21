package com.metrolist.shared.db

/**
 * The artwork of the first track that has one, in each playlist's order, keyed by playlist id. A playlist without such
 * a track is left out.
 */
suspend fun MusicDatabase.firstTrackCovers(playlistIds: Collection<String>): Map<String, String> {
    if (playlistIds.isEmpty()) return emptyMap()
    return dao()
        .playlistPreviewThumbnails(playlistIds.distinct())
        .groupBy({ it.playlistId }, { it.thumbnailUrl })
        .mapValues { (_, covers) -> covers.first() }
}
