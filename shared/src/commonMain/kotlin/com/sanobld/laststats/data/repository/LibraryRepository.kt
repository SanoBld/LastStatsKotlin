package com.sanobld.laststats.data.repository

import com.sanobld.laststats.data.model.Album
import com.sanobld.laststats.data.model.Artist
import com.sanobld.laststats.data.model.Period
import com.sanobld.laststats.data.model.Track
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.domain.LibraryMerge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock

/**
 * Top lists of a user with the merge and split options applied.
 * With both options off the lists come straight from the service.
 * With one on, up to 3 raw pages (600 entries) are merged, kept for 3 minutes and sliced like a plain page.
 */
object LibraryRepository {
    private const val TTL_MS = 180_000L
    private const val RAW_PAGE = 200
    private const val RAW_PAGES = 3
    private const val KNOWN_LIMIT = 500

    private class Hit<T>(val at: Long, val list: List<T>)

    private val lock = Mutex()
    private val artistHits = HashMap<String, Hit<Artist>>()
    private val albumHits = HashMap<String, Hit<Album>>()
    private val trackHits = HashMap<String, Hit<Track>>()

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private fun keyOf(s: LastFmService, user: String?, type: String, period: Period): String =
        "${(user ?: s.username).lowercase()}|$type|${period.apiValue}|${LibraryMerge.mergeOn}|${LibraryMerge.splitOn}"

    /** Drops every merged list. Call after the account or the options changed. */
    suspend fun clearCache() {
        lock.withLock {
            artistHits.clear()
            albumHits.clear()
            trackHits.clear()
        }
    }

    /**
     * Artist keys of a user, from the top 500 artists. They help the merge and split rules to tell a band name
     * with an "&" from a collaboration. Remembered per user. Empty set when the request fails.
     */
    suspend fun ensureKnown(s: LastFmService, user: String? = null): Set<String> {
        val u = user ?: s.username
        if (LibraryMerge.hasKnown(u)) return LibraryMerge.knownSync(u)
        return try {
            val raw = s.getTopArtists(Period.Overall, KNOWN_LIMIT, 1, user)
            LibraryMerge.rememberKnown(u, raw.map { it.name })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun <T> slice(list: List<T>, limit: Int, page: Int): List<T> {
        val from = (page - 1).coerceAtLeast(0) * limit
        if (from >= list.size) return emptyList()
        return list.subList(from, (from + limit).coerceAtMost(list.size))
    }

    private suspend fun <T> raw(call: suspend (Int) -> List<T>): List<T> {
        val all = ArrayList<T>()
        for (p in 1..RAW_PAGES) {
            val chunk = call(p)
            all.addAll(chunk)
            if (chunk.size < RAW_PAGE) break
        }
        return all
    }

    private suspend fun <T> cached(
        hits: HashMap<String, Hit<T>>,
        key: String,
        build: suspend () -> List<T>,
    ): List<T> {
        val hit = lock.withLock { hits[key] }
        if (hit != null && now() - hit.at <= TTL_MS) return hit.list
        val fresh = build()
        lock.withLock { hits[key] = Hit(now(), fresh) }
        return fresh
    }

    suspend fun topArtists(s: LastFmService, period: Period, limit: Int, page: Int = 1, user: String? = null): List<Artist> {
        if (!LibraryMerge.active) return s.getTopArtists(period, limit, page, user)
        val list = cached(artistHits, keyOf(s, user, "artists", period)) {
            val known = ensureKnown(s, user)
            LibraryMerge.processArtists(raw { p -> s.getTopArtists(period, RAW_PAGE, p, user) }, known)
        }
        return slice(list, limit, page)
    }

    suspend fun topAlbums(s: LastFmService, period: Period, limit: Int, page: Int = 1, user: String? = null): List<Album> {
        if (!LibraryMerge.mergeOn) return s.getTopAlbums(period, limit, page, user)
        val list = cached(albumHits, keyOf(s, user, "albums", period)) {
            val known = ensureKnown(s, user)
            LibraryMerge.processAlbums(raw { p -> s.getTopAlbums(period, RAW_PAGE, p, user) }, known)
        }
        return slice(list, limit, page)
    }

    suspend fun topTracks(s: LastFmService, period: Period, limit: Int, page: Int = 1, user: String? = null): List<Track> {
        if (!LibraryMerge.mergeOn) return s.getTopTracks(period, limit, page, user)
        val list = cached(trackHits, keyOf(s, user, "tracks", period)) {
            val known = ensureKnown(s, user)
            LibraryMerge.processTracks(raw { p -> s.getTopTracks(period, RAW_PAGE, p, user) }, known)
        }
        return slice(list, limit, page)
    }
}
