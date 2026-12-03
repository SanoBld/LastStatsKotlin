package com.sanobld.laststats.core

import java.io.BufferedInputStream
import java.net.URL
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import javazoom.jl.decoder.Bitstream
import javazoom.jl.decoder.Decoder
import javazoom.jl.decoder.SampleBuffer

/** Plays an MP3 preview with the JLayer decoder and the Java sound output. */
private class JLayerPreviewPlayer : PreviewPlayer {
    @Volatile private var stop = false

    @Volatile private var paused = false

    @Volatile private var line: SourceDataLine? = null

    @Volatile private var hasEnded = false

    @Volatile private var hasFailed = false

    @Volatile private var playing = false

    @Volatile private var thread: Thread? = null

    @Volatile private var lengthMs = 0L

    override fun load(url: String) {
        release()
        stop = false
        paused = false
        hasEnded = false
        hasFailed = false
        lengthMs = 0L
        val t = Thread({ run(url) }, "preview-player")
        t.isDaemon = true
        thread = t
        t.start()
    }

    private fun run(url: String) {
        var bits: Bitstream? = null
        try {
            bits = Bitstream(BufferedInputStream(URL(url).openStream()))
            val decoder = Decoder()
            var elapsedMs = 0f
            while (!stop) {
                val header = bits.readFrame() ?: break
                val out = decoder.decodeFrame(header, bits) as SampleBuffer
                var l = line
                if (l == null) {
                    val format = AudioFormat(decoder.outputFrequency.toFloat(), 16, decoder.outputChannels, true, false)
                    l = AudioSystem.getSourceDataLine(format)
                    l.open(format)
                    l.start()
                    line = l
                }
                val shorts = out.buffer
                val n = out.bufferLength
                val bytes = ByteArray(n * 2)
                for (i in 0 until n) {
                    bytes[i * 2] = (shorts[i].toInt() and 0xFF).toByte()
                    bytes[i * 2 + 1] = (shorts[i].toInt() shr 8).toByte()
                }
                playing = !paused
                l.write(bytes, 0, bytes.size)
                elapsedMs += header.ms_per_frame()
                lengthMs = elapsedMs.toLong()
                bits.closeFrame()
            }
            if (!stop) {
                line?.drain()
                hasEnded = true
            }
        } catch (_: Exception) {
            if (!stop) hasFailed = true
        } finally {
            playing = false
            try {
                bits?.close()
            } catch (_: Exception) {
            }
        }
    }

    override fun pause() {
        paused = true
        playing = false
        line?.stop()
    }

    override fun resume() {
        paused = false
        line?.start()
        playing = line != null
    }

    override val positionMs: Long get() = (line?.microsecondPosition ?: 0L) / 1000L

    /** Previews last about 30 seconds. The real length is only known once the stream has been read. */
    override val durationMs: Long get() = maxOf(lengthMs, 30_000L)
    override val isPlaying: Boolean get() = playing && !paused && !hasEnded
    override val ended: Boolean get() = hasEnded
    override val failed: Boolean get() = hasFailed

    override fun release() {
        stop = true
        val l = line
        line = null
        try {
            l?.stop()
            l?.close()
        } catch (_: Exception) {
        }
        thread?.interrupt()
        thread = null
        playing = false
    }
}

actual fun createPreviewPlayer(): PreviewPlayer = JLayerPreviewPlayer()
