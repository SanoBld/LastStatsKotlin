package com.sanobld.laststats.core

import android.net.Uri
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.sanobld.laststats.AndroidPlatform
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private const val PREPARE_TIMEOUT_MS = 12_000L

/** ExoPlayer drawn on a TextureView, so it can fade, clip and move like any other layer. */
@OptIn(UnstableApi::class)
private class ExoMotionPlayer : MotionPlayer {
    private var exo by mutableStateOf<ExoPlayer?>(null)
    private var failed = false
    private var released = false

    override val supported: Boolean = true

    override suspend fun prepare(source: String, headers: Map<String, String>, looping: Boolean): Boolean =
        withContext(Dispatchers.Main) {
            if (released) return@withContext false
            exo?.release()
            exo = null
            failed = false
            val ready = CompletableDeferred<Boolean>()
            try {
                val app = AndroidPlatform.app
                val http = DefaultHttpDataSource.Factory()
                    .setAllowCrossProtocolRedirects(true)
                    .setDefaultRequestProperties(headers)
                headers["User-Agent"]?.let { http.setUserAgent(it) }
                val player = ExoPlayer.Builder(app)
                    .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(app, http)))
                    .build()
                // No audio focus is requested: the music and the 30 s preview are never interrupted
                player.volume = 0f
                player.repeatMode = if (looping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) ready.complete(true)
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        failed = true
                        ready.complete(false)
                    }
                })
                val uri = if (source.startsWith("/")) Uri.fromFile(File(source)) else Uri.parse(source)
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                exo = player
                val ok = withTimeoutOrNull(PREPARE_TIMEOUT_MS) { ready.await() } ?: false
                if (!ok) {
                    player.release()
                    exo = null
                }
                ok
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                exo?.release()
                exo = null
                false
            }
        }

    override fun play() {
        exo?.play()
    }

    override fun pause() {
        exo?.pause()
    }

    override fun seekTo(ms: Long) {
        exo?.seekTo(ms)
    }

    override val positionMs: Long get() = exo?.currentPosition ?: 0L
    override val durationMs: Long
        get() {
            val d = exo?.duration ?: C.TIME_UNSET
            return if (d == C.TIME_UNSET) 0L else d
        }
    override val isPlaying: Boolean get() = exo?.isPlaying ?: false
    override val hasError: Boolean get() = failed
    override val videoWidth: Int get() = exo?.videoSize?.width ?: 0
    override val videoHeight: Int get() = exo?.videoSize?.height ?: 0

    @Composable
    override fun Surface(modifier: Modifier) {
        val player = exo ?: return
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).also {
                    it.isClickable = false
                    player.setVideoTextureView(it)
                }
            },
            update = { player.setVideoTextureView(it) },
            modifier = modifier,
        )
    }

    override fun release() {
        released = true
        try {
            exo?.release()
        } catch (_: Exception) {
        }
        exo = null
    }
}

actual fun createMotionPlayer(): MotionPlayer = ExoMotionPlayer()
