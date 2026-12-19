package com.metrolist.shared.recommendations

import com.metrolist.shared.api.YouTubeRepository
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds

private const val MAX_ROUNDS = 100
private const val MAX_STALE_READS = 5
private const val REMOVAL_BATCH = 50

/**
 * Removes the watch history that the account returns, in batches, until it reads back empty.
 * Cancelling keeps what was already removed. Throws when the history cannot be emptied.
 */
suspend fun deleteAccountWatchHistory(
    repository: YouTubeRepository,
    onRemoved: (Int) -> Unit,
) {
    fun currentAccount(): List<String?> {
        val session = repository.sessionSnapshot()
        return listOf(session.cookie, session.dataSyncId, session.authUser)
    }

    val account = currentAccount()

    // Removal silently does nothing while sync is off, and another account must never be erased.
    suspend fun ensureSameAccount() {
        currentCoroutineContext().ensureActive()
        check(repository.isHistorySyncEnabled()) { "History sync is off" }
        check(currentAccount() == account) { "Account changed" }
    }

    val sent = mutableSetOf<String>()
    var staleReads = 0
    repeat(MAX_ROUNDS) {
        ensureSameAccount()
        val history = repository.getHistoryResult()
        if (history.entries.isEmpty()) {
            check(history.complete) { "Could not load account history" }
            return
        }
        val pending =
            history.entries
                .mapNotNull { it.feedbackToken?.takeIf(String::isNotBlank) }
                .distinct()
                .filterNot { it in sent }
        if (pending.isEmpty()) {
            check(++staleReads < MAX_STALE_READS) { "History removal made no progress" }
        } else {
            staleReads = 0
            pending.chunked(REMOVAL_BATCH).forEach { batch ->
                ensureSameAccount()
                repository.removeHistoryItems(batch)
                sent += batch
                onRemoved(sent.size)
            }
        }
        delay(1.seconds)
    }
    error("History exceeds the removal limit")
}

/** The searches the account currently offers, or null when they cannot be loaded. */
suspend fun loadAccountSearches(repository: YouTubeRepository): List<String>? =
    try {
        repository.getSearchHistory()?.map { it.query }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

/** Account searches that a local reset keeps off this device until they are searched again. */
internal object HiddenAccountSearches {
    fun all(): Set<String> {
        val saved = Settings.shared.resetHiddenSearchesJson
        if (saved.isBlank()) return emptySet()
        return runCatching { Json.decodeFromString<Set<String>>(saved) }.getOrDefault(emptySet())
    }

    fun hide(queries: Collection<String>) {
        if (queries.isNotEmpty()) save(all() + queries.map(String::lowercase))
    }

    fun reveal(query: String) {
        val hidden = all()
        if (query.lowercase() in hidden) save(hidden - query.lowercase())
    }

    private fun save(queries: Set<String>) {
        Settings.shared.resetHiddenSearchesJson = Json.encodeToString(queries)
    }
}
