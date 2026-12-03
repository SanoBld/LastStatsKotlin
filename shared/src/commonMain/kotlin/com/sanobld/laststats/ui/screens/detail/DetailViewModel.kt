package com.sanobld.laststats.ui.screens.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.LocaleManager
import com.sanobld.laststats.core.sanitizeName
import com.sanobld.laststats.data.model.Album
import com.sanobld.laststats.data.model.Period
import com.sanobld.laststats.data.model.Track
import com.sanobld.laststats.data.remote.ArtistTracksService
import com.sanobld.laststats.data.remote.LastFmService
import com.sanobld.laststats.data.remote.LyricsService
import com.sanobld.laststats.data.remote.MotionArtworkService
import com.sanobld.laststats.data.remote.MotionPrefs
import com.sanobld.laststats.data.remote.ReleasedTrack
import com.sanobld.laststats.data.remote.TranslationService
import com.sanobld.laststats.data.remote.WikiBioService
import com.sanobld.laststats.data.repository.FavoritesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val htmlTag = Regex("<[^>]*>")
private val spaces = Regex("[ \\t]+")

/** Plain text of a Last.fm bio: no links, no tags, no "Read more" tail. */
fun cleanBio(raw: String): String {
    if (raw.isBlank()) return ""
    val cut = raw.substringBefore("<a href")
    return sanitizeName(htmlTag.replace(cut, "")).replace(spaces, " ").trim()
}

/** The state of one detail page (artist, album or track). Every field is read by Compose. */
class DetailModel(
    val type: String,
    val startName: String,
    val startArtist: String,
    val service: LastFmService,
    private val scope: CoroutineScope,
) {
    val name: String get() = startName
    val artist: String get() = if (type == "artists") startName else startArtist

    var loadingInfo by mutableStateOf(true)
    var infoImage by mutableStateOf("")
    var bio by mutableStateOf("")
    var bioFromWiki by mutableStateOf(false)
    var wikiUrl by mutableStateOf("")
    var tags by mutableStateOf<List<String>>(emptyList())
    var globalPlays by mutableStateOf(0L)
    var globalListeners by mutableStateOf(0L)
    var album by mutableStateOf("")
    var released by mutableStateOf("")
    var durationSeconds by mutableStateOf(0L)

    var period by mutableStateOf(Period.Overall)
    var loadingUser by mutableStateOf(true)
    var userPlays by mutableStateOf(0)
    var userRank by mutableStateOf(-1)
    private var infoUserPlays = 0

    var topTracks by mutableStateOf<List<Track>>(emptyList())
    var recentSongs by mutableStateOf<List<ReleasedTrack>>(emptyList())
    var topAlbums by mutableStateOf<List<Album>>(emptyList())
    var tracklist by mutableStateOf<List<Track>>(emptyList())

    var lyrics by mutableStateOf("")
    var loadingLyrics by mutableStateOf(false)
    var lyricsLoaded by mutableStateOf(false)

    var translated by mutableStateOf("")
    var showTranslated by mutableStateOf(false)
    var translating by mutableStateOf(false)
    var translatedLang by mutableStateOf("")

    var motionUrl by mutableStateOf<String?>(null)
    var motionChecked by mutableStateOf(false)
    var showMotion by mutableStateOf(true)

    var loveBusy by mutableStateOf(false)

    private var userJob: Job? = null

    fun start() {
        scope.launch { loadInfo() }
        scope.launch { loadUser() }
        scope.launch { loadMotion() }
        if (type == "artists") {
            scope.launch { topTracks = service.getArtistTopTracks(name, 10) }
            scope.launch { topAlbums = service.getArtistTopAlbums(name, 12) }
            scope.launch { recentSongs = ArtistTracksService.recent(name, 10) }
        }
        if (type == "tracks") {
            scope.launch { loadLyrics() }
        }
    }

    private suspend fun loadInfo() {
        try {
            when (type) {
                "artists" -> {
                    val a = service.getArtistInfo(name)
                    if (a != null) {
                        bio = cleanBio(a.bio)
                        tags = a.tags
                        globalPlays = a.playCount
                        globalListeners = a.listeners
                        infoImage = a.image.real
                    }
                    if (tags.isEmpty()) tags = service.getArtistTopTags(name).take(6).map { it.name }
                }
                "albums" -> {
                    val a = service.getAlbumInfo(name, startArtist)
                    if (a != null) {
                        bio = cleanBio(a.bio)
                        tags = a.tags
                        globalPlays = a.playCount
                        globalListeners = a.listeners
                        infoImage = a.image.real
                        tracklist = a.tracks
                        released = a.published.substringBefore(',').trim()
                        infoUserPlays = a.userPlayCount.toInt()
                        durationSeconds = a.tracks.sumOf { it.durationSeconds }
                    }
                }
                else -> {
                    val t = service.getTrackInfo(name, startArtist)
                    if (t != null) {
                        bio = cleanBio(t.bio)
                        tags = t.tags
                        globalPlays = t.playCount
                        globalListeners = t.listeners
                        infoImage = t.image.real
                        album = t.album
                        released = t.published.substringBefore(',').trim()
                        durationSeconds = t.durationSeconds
                        infoUserPlays = t.userPlayCount.toInt()
                        if (t.loved) AppContainer.instance.state.addLoved(startArtist, name)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Missing details stay empty; the page shows what it has.
        }
        if (bio.isEmpty()) {
            try {
                val w = WikiBioService.find(type, name, startArtist, LocaleManager.code.value)
                if (w != null && w.text.isNotBlank()) {
                    bio = w.text
                    wikiUrl = w.url
                    bioFromWiki = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // No wiki text: the bio card stays hidden.
            }
        }
        loadingInfo = false
        if (!loadingUser && userPlays == 0 && infoUserPlays > 0 && period == Period.Overall) userPlays = infoUserPlays
    }

    private suspend fun loadUser() {
        loadingUser = true
        val p = period
        var stats = try {
            service.getUserItemStats(type, name, startArtist, p)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (stats != null && stats.plays == 0 && p == Period.Overall && infoUserPlays > 0) {
            stats = com.sanobld.laststats.data.remote.ItemStats(stats.rank, infoUserPlays)
        }
        userPlays = stats?.plays ?: 0
        userRank = stats?.rank ?: -1
        loadingUser = false
    }

    fun changePeriod(p: Period) {
        if (p == period) return
        period = p
        userJob?.cancel()
        userJob = scope.launch { loadUser() }
    }

    private suspend fun loadMotion() {
        try {
            val prefs = MotionPrefs.load()
            val master = AppContainer.instance.settings.get(com.sanobld.laststats.data.local.Prefs.motionArtwork)
            val allowed = master && when (type) {
                "artists" -> prefs.artists
                "albums" -> prefs.albums
                else -> prefs.tracks
            }
            if (allowed) {
                motionUrl = when (type) {
                    "artists" -> MotionArtworkService.findArtist(name)
                    "albums" -> MotionArtworkService.find(startArtist, album = name)
                    else -> MotionArtworkService.find(startArtist, album = album, track = name)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            motionUrl = null
        }
        motionChecked = true
    }

    suspend fun loadLyrics() {
        loadingLyrics = true
        lyrics = try {
            LyricsService.getLyrics(startArtist, name)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ""
        }
        loadingLyrics = false
        lyricsLoaded = true
    }

    fun toggleTranslate() {
        if (showTranslated) {
            showTranslated = false
            return
        }
        translateTo(LocaleManager.code.value)
    }

    fun translateTo(lang: String) {
        if (bio.isEmpty() || translating) return
        if (translatedLang == lang && translated.isNotEmpty()) {
            showTranslated = true
            return
        }
        scope.launch {
            translating = true
            val r = TranslationService.translate(bio, lang)
            if (r.isNotEmpty()) {
                translated = r
                translatedLang = lang
                showTranslated = true
            }
            translating = false
        }
    }

    /** Loves or unloves the track. Returns false when Last.fm refused it. */
    fun toggleLove(currentlyLoved: Boolean, done: (Boolean) -> Unit) {
        if (loveBusy) return
        loveBusy = true
        scope.launch {
            val ok = FavoritesRepository.setLoved(service, startArtist, name, !currentlyLoved)
            loveBusy = false
            done(ok)
        }
    }
}
