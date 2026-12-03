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
        exo?.release()
        hasFailed = false
        hasEnded = false
        val player = ExoPlayer.Builder(AndroidPlatform.app)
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
        player.playWhenReady = true
        exo = player
    }

    override fun pause() {
        exo?.playWhenReady = false
    }

    override fun resume() {
        exo?.playWhenReady = true
    }

    override val positionMs: Long get() = exo?.currentPosition ?: 0L
    override val durationMs: Long get() = exo?.duration?.takeIf { it > 0 } ?: 0L
    override val isPlaying: Boolean get() = exo?.isPlaying ?: false
    override val ended: Boolean get() = hasEnded
    override val failed: Boolean get() = hasFailed

    override fun release() {
        exo?.release()
        exo = null
    }
}

actual fun createPreviewPlayer(): PreviewPlayer = ExoPreviewPlayer()
