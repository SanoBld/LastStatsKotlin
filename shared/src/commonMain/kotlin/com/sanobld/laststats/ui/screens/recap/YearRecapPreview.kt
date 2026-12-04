package com.sanobld.laststats.ui.screens.recap

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sanobld.laststats.core.PreviewPlayer
import com.sanobld.laststats.core.asItems
import com.sanobld.laststats.core.createPreviewPlayer
import com.sanobld.laststats.core.parseJson
import com.sanobld.laststats.core.path
import com.sanobld.laststats.core.text
import com.sanobld.laststats.data.remote.ApiHttp
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement

/**
 * Plays the 30 second Deezer preview of the song of the slide that is shown.
 * Use it from the main thread. Call [poll] a few times a second to refresh [progress] and [playing].
 */
internal class YrPreview {
    /** Title of the song that is ready or playing. Empty when there is nothing to play. */
    var title by mutableStateOf("")
        private set
    var playing by mutableStateOf(false)

    /** Cover of the song that plays ("" when unknown), shown in the spinning disc. */
    var cover by mutableStateOf("")
        private set
    var progress by mutableStateOf(0f)
        private set

    private var player: PreviewPlayer? = null
    private val cache = HashMap<String, PvRes?>()
    private var token = 0
    private var userPaused = false
    private var started = false
    private var pendingUrl: String? = null
    private var lastUrl: String? = null
    private var current: PvReq? = null

    /** Stops what plays and clears the title. */
    fun stop() {
        token++
        current = null
        title = ""
        cover = ""
        progress = 0f
        playing = false
        started = false
        pendingUrl = null
        try {
            player?.pause()
        } catch (_: Exception) {
            // The player was already stopped.
        }
    }

    /** Stops the current song and plays the one of [req] (nothing when [req] is null or has no preview). */
    suspend fun playFor(req: PvReq?) {
        // The next slide plays the same song: let it run instead of restarting it
        if (req != null && req == current && started) return
        stop()
        current = req
        if (req == null) return
        val tok = token
        val res = lookup(req) ?: return
        if (tok != token) return
        title = res.title
        cover = res.cover
        if (userPaused) {
            pendingUrl = res.url
            return
        }
        startUrl(res.url)
    }

    private fun startUrl(url: String) {
        val p = player ?: createPreviewPlayer().also { player = it }
        lastUrl = url
        p.load(url)
        started = true
        playing = true
    }

    fun toggle() {
        val p = player
        if (playing) {
            userPaused = true
            p?.pause()
            playing = false
            return
        }
        userPaused = false
        val pending = pendingUrl
        val last = lastUrl
        when {
            pending != null -> {
                pendingUrl = null
                startUrl(pending)
            }
            p != null && p.ended && last != null -> startUrl(last)
            p != null -> {
                p.resume()
                playing = true
            }
        }
    }

    fun poll() {
        val p = player ?: return
        if (!started) return
        val d = p.durationMs
        progress = if (d > 0) (p.positionMs.toFloat() / d).coerceIn(0f, 1f) else 0f
        playing = !userPaused && !p.ended && !p.failed
    }

    fun release() {
        token++
        try {
            player?.release()
        } catch (_: Exception) {
            // Nothing more to free.
        }
        player = null
    }

    private fun same(a: String, b: String) = a.trim().equals(b.trim(), ignoreCase = true)

    private suspend fun get(host: String, path: String, query: Map<String, String>): JsonElement? {
        val res = ApiHttp.get(ApiHttp.url(host, path, query), timeoutMs = 6_000)
        return if (res.status == 200) parseJson(res.text) else null
    }

    private fun pick(list: List<JsonElement>, artist: String? = null): PvRes? {
        for (t in list) {
            val preview = t.path("preview").text()
            if (preview.isEmpty()) continue
            val an = t.path("artist", "name").text()
            if (artist.isNullOrEmpty() || same(an, artist)) {
                return PvRes(preview, "${t.path("title").text()} — $an", t.path("album", "cover_medium").text())
            }
        }
        return null
    }

    private suspend fun lookup(q: PvReq): PvRes? {
        val key = "${q.type}|${q.artist}|${q.name}"
        if (cache.containsKey(key)) return cache[key]
        var res: PvRes? = null
        try {
            when (q.type) {
                "tracks" -> {
                    res = pick(
                        get("api.deezer.com", "/search", mapOf("q" to "artist:\"${q.artist}\" track:\"${q.name}\"", "limit" to "5"))
                            .path("data").asItems(),
                        q.artist,
                    )
                    if (res == null) {
                        res = pick(
                            get("api.deezer.com", "/search", mapOf("q" to "${q.artist} ${q.name}", "limit" to "8"))
                                .path("data").asItems(),
                            q.artist,
                        )
                    }
                }
                "artists" -> {
                    val arts = get("api.deezer.com", "/search/artist", mapOf("q" to q.name, "limit" to "5")).path("data").asItems()
                    val a = arts.firstOrNull { same(it.path("name").text(), q.name) }
                    if (a != null) {
                        res = pick(
                            get("api.deezer.com", "/artist/${a.path("id").text()}/top", mapOf("limit" to "10")).path("data").asItems(),
                        )
                    }
                }
                else -> {
                    val als = get("api.deezer.com", "/search/album", mapOf("q" to "${q.artist} ${q.name}", "limit" to "3")).path("data").asItems()
                    val a = als.firstOrNull { same(it.path("artist", "name").text(), q.artist) }
                    if (a != null) {
                        val tracks = get("api.deezer.com", "/album/${a.path("id").text()}/tracks", mapOf("limit" to "10")).path("data").asItems()
                        for (t in tracks) {
                            val u = t.path("preview").text()
                            if (u.isNotEmpty()) {
                                res = PvRes(u, "${t.path("title").text()} — ${q.artist}", a.path("cover_medium").text())
                                break
                            }
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // No preview for this slide.
        }
        cache[key] = res
        return res
    }
}
