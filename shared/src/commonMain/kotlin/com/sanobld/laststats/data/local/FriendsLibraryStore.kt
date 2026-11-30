package com.sanobld.laststats.data.local

import com.sanobld.laststats.core.AppJson
import com.sanobld.laststats.core.appDataDirectory
import com.sanobld.laststats.data.model.Album
import com.sanobld.laststats.data.model.Artist
import com.sanobld.laststats.data.model.FriendLibrary
import com.sanobld.laststats.data.model.LibraryItem
import com.sanobld.laststats.data.model.Period
import com.sanobld.laststats.data.model.Track
import com.sanobld.laststats.data.remote.LastFmService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable

/**
 * Friends' libraries, saved as top lists with play counts (not raw scrobbles). The taste comparison needs only that,
 * and it avoids downloading the whole history of every friend.
 *
 * First run: every known friend is synced. Later: only friends older than the chosen interval (24 h by default).
 * One friend at a time, with short pauses. It is a low priority job and never blocks the screen.
 */
class FriendsLibraryStore(private val settings: SettingsStore) {
    @Serializable
    private class FriendFile(val user: String, val lib: FriendLibrary)

    private val dir by lazy { StorageIo.path(appDataDirectory(), "friendlib") }
    private val lock = Mutex()
    private var loaded = false

    private val _libraries = MutableStateFlow<Map<String, FriendLibrary>>(emptyMap())
    private val _syncing = MutableStateFlow<Set<String>>(emptySet())

    /** Libraries by lower-case username. */
    val libraries: StateFlow<Map<String, FriendLibrary>> = _libraries

    /** Usernames being synced now. The screen can show a small loading state. */
    val syncing: StateFlow<Set<String>> = _syncing

    private fun nowSec(): Long = Clock.System.now().epochSeconds

    private fun fileOf(user: String) =
        dir / ("friendlib_" + user.lowercase().replace(Regex("[^a-z0-9_.-]"), "_") + ".json")

    suspend fun init() {
        if (loaded) return
        lock.withLock {
            if (loaded) return
            withContext(Dispatchers.IO) {
                StorageIo.ensureDir(dir)
                val found = HashMap<String, FriendLibrary>()
                for (f in StorageIo.list(dir)) {
                    if (!f.name.startsWith("friendlib_") || !f.name.endsWith(".json")) continue
                    val raw = StorageIo.readText(f) ?: continue
                    try {
                        val file = AppJson.decodeFromString(FriendFile.serializer(), raw)
                        found[file.user.lowercase()] = file.lib
                    } catch (_: Exception) {
                        StorageIo.delete(f)
                    }
                }
                _libraries.value = found
            }
            loaded = true
        }
    }

    // ── Reads ────────────────────────────────────────────────────────────────

    fun get(username: String): FriendLibrary? = _libraries.value[username.lowercase()]

    fun hasData(username: String): Boolean = _libraries.value.containsKey(username.lowercase())

    fun isSyncing(username: String): Boolean = _syncing.value.contains(username.lowercase())

    var syncIntervalHours: Int
        get() = settings.get(Prefs.friendsSyncIntervalHours)
        set(value) = settings.put(Prefs.friendsSyncIntervalHours, value.coerceAtLeast(1))

    fun needsSync(username: String): Boolean {
        val lib = get(username) ?: return true
        val ageHours = (nowSec() - lib.lastSync) / 3600.0
        return ageHours > syncIntervalHours
    }

    // ── Writes ───────────────────────────────────────────────────────────────

    private suspend fun save(username: String, lib: FriendLibrary) {
        val key = username.lowercase()
        _libraries.update { it + (key to lib) }
        val text = AppJson.encodeToString(FriendFile.serializer(), FriendFile(username, lib))
        withContext(Dispatchers.IO) { StorageIo.writeText(fileOf(username), text) }
    }

    /** Asks for pages until Last.fm gives a partial page, which means the list is complete. */
    private suspend fun <T> fetchAll(call: suspend (Int) -> List<T>): List<T> {
        val out = ArrayList<T>()
        var page = 1
        while (true) {
            val items = call(page)
            out.addAll(items)
            if (items.size < PAGE_LIMIT || page > MAX_PAGES) break
            page++
            delay(PAGE_DELAY_MS)
        }
        return out
    }

    /** Full sync of one friend. It always replaces the saved library. */
    suspend fun syncFriend(username: String, service: LastFmService) {
        init()
        val key = username.lowercase()
        if (key in _syncing.value) return
        _syncing.update { it + key }
        try {
            val artists = fetchAll { p -> service.getTopArtists(Period.Overall, PAGE_LIMIT, p, username) }
            val albums = fetchAll { p -> service.getTopAlbums(Period.Overall, PAGE_LIMIT, p, username) }
            val tracks = fetchAll { p -> service.getTopTracks(Period.Overall, PAGE_LIMIT, p, username) }
            save(
                username,
                FriendLibrary(
                    artists = artists.map { toItem(it) },
                    albums = albums.map { toItem(it) },
                    tracks = tracks.map { toItem(it) },
                    lastSync = nowSec(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Network problem. The next scheduled sync tries again.
        } finally {
            _syncing.update { it - key }
        }
    }

    private fun toItem(a: Artist) = LibraryItem(name = a.name, artist = "", playCount = a.playCount, image = a.image.real)

    private fun toItem(a: Album) = LibraryItem(name = a.name, artist = a.artist, playCount = a.playCount, image = a.image.real)

    private fun toItem(t: Track) = LibraryItem(name = t.name, artist = t.artist, playCount = t.playCount, image = t.image.real)

    /** Syncs [username] only when it is old or missing. Used when a friend's profile opens. */
    suspend fun syncFriendIfStale(username: String, service: LastFmService) {
        init()
        if (needsSync(username)) syncFriend(username, service)
    }

    /** Syncs every old friend, one at a time. Called at launch. It does nothing when all are fresh. */
    suspend fun syncAllStale(usernames: List<String>, service: LastFmService) {
        init()
        for (u in usernames) {
            if (!needsSync(u)) continue
            syncFriend(u, service)
            delay(FRIEND_DELAY_MS)
        }
    }

    suspend fun clear(username: String) {
        init()
        _libraries.update { it - username.lowercase() }
        withContext(Dispatchers.IO) { StorageIo.delete(fileOf(username)) }
    }

    suspend fun clearAll() {
        init()
        _libraries.value = emptyMap()
        withContext(Dispatchers.IO) { StorageIo.clearDir(dir) }
    }

    /** Size on disk, for the storage screen. */
    suspend fun diskBytes(): Long = withContext(Dispatchers.IO) { StorageIo.totalSize(dir) }

    private companion object {
        const val PAGE_LIMIT = 1000
        const val MAX_PAGES = 50
        const val PAGE_DELAY_MS = 250L
        const val FRIEND_DELAY_MS = 600L
    }
}
