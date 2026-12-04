package com.sanobld.laststats.core

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.sanobld.laststats.AndroidPlatform

private class ExoPreviewPlayer : PreviewPlayer {
    private var exo: ExoPlayer? = null
    private var hasFailed = false
    private var hasEnded = false

    override fun load(url: String) {
        runCatching { exo?.release() }
        exo = null
        hasFailed = false
        hasEnded = false
        // Always on the main looper: a player touched from two threads crashed the app
        val player = runCatching { build(url) }.getOrNull()
        if (player == null) hasFailed = true
        exo = player
    }

    private fun build(url: String): ExoPlayer {
        val player = ExoPlayer.Builder(AndroidPlatform.app)
            .setLooper(android.os.Looper.getMainLooper())
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            .build()
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) hasEnded = true
            }

            override fun onPlayerError(error: PlaybackException) {
                hasFailed = true
            }
        })
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.volume = vol
        player.playWhenReady = true
        return player
    }

    override fun pause() {
        runCatching { exo?.playWhenReady = false }
    }

    private var vol = 1f

    override fun setVolume(v: Float) {
        vol = v.coerceIn(0f, 1f)
        runCatching { exo?.volume = vol }
    }

    override fun resume() {
        runCatching { exo?.playWhenReady = true }
    }

    override val positionMs: Long get() = runCatching { exo?.currentPosition }.getOrNull() ?: 0L
    override val durationMs: Long get() = runCatching { exo?.duration }.getOrNull()?.takeIf { it > 0 } ?: 0L
    override val isPlaying: Boolean get() = runCatching { exo?.isPlaying }.getOrNull() ?: false
    override val ended: Boolean get() = hasEnded
    override val failed: Boolean get() = hasFailed

    override fun release() {
        runCatching { exo?.release() }
        exo = null
    }
}

actual fun createPreviewPlayer(): PreviewPlayer = ExoPreviewPlayer()
