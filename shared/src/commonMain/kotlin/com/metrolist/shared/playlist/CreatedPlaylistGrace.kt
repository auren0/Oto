package com.metrolist.shared.playlist

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * YouTube lists a new playlist in the account's library only after a delay. A sync inside that window must not read
 * the absence as a removal, which would take the playlist out of the Library right after it was created.
 */
internal object CreatedPlaylistGrace {
    private val window = 10.minutes
    private val created = MutableStateFlow<Map<Pair<String, String>, TimeMark>>(emptyMap())

    fun remember(
        accountKey: String,
        key: String,
    ) = created.update { it + ((accountKey to key) to TimeSource.Monotonic.markNow()) }

    fun awaitingListing(accountKey: String): List<String> =
        created.value
            .filter { (id, mark) -> id.first == accountKey && mark.elapsedNow() < window }
            .map { it.key.second }

    /** A listed playlist is confirmed, so a later absence is a real removal. */
    fun listed(
        accountKey: String,
        keys: Set<String>,
    ) = created.update { current -> current.filterKeys { it.first != accountKey || it.second !in keys } }
}
