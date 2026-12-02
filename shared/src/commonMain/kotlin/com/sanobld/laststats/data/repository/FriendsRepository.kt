package com.sanobld.laststats.data.repository

import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.SettingsStore
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.domain.AchievementsExtras
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** One person in the friends block of the dashboard. */
data class FriendEntry(
    val username: String,
    val realName: String = "",
    val avatarUrl: String = "",
    val isOnline: Boolean = false,
    val nowPlayingTrack: String = "",
    val nowPlayingArtist: String = "",
    val lastTrack: String = "",
    val lastArtist: String = "",
    val playCount: Long = 0,
)

/** Friends, starred friends and starred profiles from the search. */
object FriendsRepository {
    private const val FRIEND_LIMIT = 50

    private val settings: SettingsStore get() = AppContainer.instance.settings

    fun favFriends(): Set<String> = settings.get(Prefs.favFriends).toSet()

    fun favProfiles(): Set<String> = settings.get(Prefs.favProfiles).toSet()

    fun isFavorite(name: String): Boolean = favFriends().contains(name) || favProfiles().contains(name)

    /** Online and starred first, then online, then starred, then A to Z. */
    fun sort(list: List<FriendEntry>, favFriends: Set<String>, favProfiles: Set<String>): List<FriendEntry> {
        fun score(f: FriendEntry): Int {
            val fav = favFriends.contains(f.username) || favProfiles.contains(f.username)
            return (if (f.isOnline) 2 else 0) + (if (fav) 1 else 0)
        }
        return list.sortedWith(
            compareByDescending<FriendEntry> { score(it) }.thenBy { it.username.lowercase() },
        )
    }

    /** Stars or unstars a friend. Unstarring also removes the profile star. */
    fun setFavorite(name: String, on: Boolean) {
        val friends = favFriends().toMutableSet()
        val profiles = favProfiles().toMutableSet()
        if (on) {
            friends.add(name)
        } else {
            friends.remove(name)
            profiles.remove(name)
        }
        settings.put(Prefs.favFriends, friends.toList())
        settings.put(Prefs.favProfiles, profiles.toList())
    }

    /** Stars or unstars a profile found in the search. These count as friends for the Social achievements. */
    fun setProfileFavorite(name: String, on: Boolean) {
        val profiles = favProfiles().toMutableSet()
        if (on) profiles.add(name) else profiles.remove(name)
        settings.put(Prefs.favProfiles, profiles.toList())
    }

    /** Counts one finished comparison for the Comparisons achievements. */
    fun recordComparison() = AchievementsExtras.recordComparison()

    private suspend fun entryFor(
        service: LastFmService,
        username: String,
        realName: String,
        avatar: String,
        playCount: Long,
    ): FriendEntry {
        var online = false
        var npTrack = ""
        var npArtist = ""
        var lastTrack = ""
        var lastArtist = ""
        try {
            val t = service.getRecentTracks(limit = 1, user = username).tracks.firstOrNull()
            if (t != null) {
                if (t.nowPlaying) {
                    online = true
                    npTrack = t.name
                    npArtist = t.artist
                } else {
                    lastTrack = t.name
                    lastArtist = t.artist
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // No recent track: the friend is shown without one.
        }
        return FriendEntry(username, realName, avatar, online, npTrack, npArtist, lastTrack, lastArtist, playCount)
    }

    /**
     * Friends of the account plus the starred profiles that are not friends, sorted for display.
     * Throws when the friends list cannot be read.
     */
    suspend fun load(service: LastFmService): List<FriendEntry> {
        val me = service.username.trim().lowercase()
        val raw = service.getFriends(limit = FRIEND_LIMIT, withRecentTrack = false)
            .filter { it.name.trim().lowercase() != me }
        val entries = ArrayList<FriendEntry>()
        entries.addAll(
            coroutineScope {
                raw.map { f ->
                    async { entryFor(service, f.name, f.realName, f.image.best, f.playCount) }
                }.awaitAll()
            },
        )
        val existing = entries.mapTo(HashSet()) { it.username.lowercase() }
        for (fav in favProfiles()) {
            if (existing.contains(fav.lowercase())) continue
            try {
                val info = service.getUserInfo(user = fav) ?: continue
                val name = info.name.ifEmpty { fav }
                entries.add(entryFor(service, name, info.realName, info.image.best, 0L))
                existing.add(name.lowercase())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // A profile that cannot be read is left out this time.
            }
        }
        return sort(entries, favFriends(), favProfiles())
    }
}
