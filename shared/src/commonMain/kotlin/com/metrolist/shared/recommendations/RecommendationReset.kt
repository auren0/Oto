package com.metrolist.shared.recommendations

import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.withDatabaseTransaction
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/** Erases the local data that personalizes recommendations. Likes, playlists, library and downloads stay. */
object RecommendationReset {
    private val resetCount = MutableStateFlow(0)

    /** Changes after every reset, so that in-memory recommendation state can be dropped. */
    val generation: StateFlow<Int> = resetCount.asStateFlow()

    suspend fun reset(
        database: MusicDatabase,
        skipOlderAccountHistory: Boolean,
    ) {
        val previousCutoff = Settings.shared.accountHistoryCutoffMs
        // Set first so that an account history sync already running cannot bring erased plays back.
        Settings.shared.accountHistoryCutoffMs = if (skipOlderAccountHistory) Clock.System.now().toEpochMilliseconds() else 0L
        try {
            database.clearRecommendationData()
        } catch (error: Throwable) {
            Settings.shared.accountHistoryCutoffMs = previousCutoff
            throw error
        }
        Settings.shared.lastHomePageJson = ""
        resetCount.update { it + 1 }
    }
}

internal suspend fun MusicDatabase.clearRecommendationData() {
    withDatabaseTransaction {
        dao().deleteAllHistorySnapshots()
        dao().deleteAllEvents()
        dao().deleteAllRelatedSongs()
        dao().resetAllPlayTimes()
        speedDialDao().deleteAll()
    }
}
