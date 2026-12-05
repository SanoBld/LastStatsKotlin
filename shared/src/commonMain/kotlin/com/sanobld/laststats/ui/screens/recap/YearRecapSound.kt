package com.sanobld.laststats.ui.screens.recap

import com.sanobld.laststats.core.PreviewPlayer
import com.sanobld.laststats.core.appDataDirectory
import com.sanobld.laststats.core.createPreviewPlayer
import com.sanobld.laststats.data.local.StorageIo
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Small "pop" played when a card pack is opened. Made in code (no sound file to ship): a short
 * paper tear (filtered noise) then a soft pop (falling tone), written once as a WAV file.
 */
internal object YrSound {
    private var player: PreviewPlayer? = null
    private var file: String? = null

    private fun wav(): ByteArray {
        val rate = 44100
        val n = (rate * 0.32).toInt()
        val pcm = ShortArray(n)
        val rnd = Random(7)
        var lp = 0.0
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            // Tear: noise that fades over 0.18 s, smoothed so it sounds like paper
            val noise = rnd.nextDouble() * 2 - 1
            lp += (noise - lp) * 0.35
            val tear = lp * exp(-t / 0.06) * (if (t < 0.18) 1.0 else 0.0) * 0.55
            // Pop: a tone falling from 900 Hz to 220 Hz, starting a bit later
            val tp = t - 0.07
            var pop = 0.0
            if (tp > 0) {
                val f = 220 + 680 * exp(-tp / 0.04)
                phase += 2 * PI * f / rate
                pop = sin(phase) * exp(-tp / 0.07) * 0.6
            }
            val v = (tear + pop).coerceIn(-1.0, 1.0)
            pcm[i] = (v * 30000).toInt().toShort()
        }
        val data = n * 2
        val out = ByteArray(44 + data)
        fun w32(o: Int, v: Int) { for (k in 0..3) out[o + k] = (v shr (8 * k)).toByte() }
        fun w16(o: Int, v: Int) { for (k in 0..1) out[o + k] = (v shr (8 * k)).toByte() }
        "RIFF".encodeToByteArray().copyInto(out, 0)
        w32(4, 36 + data)
        "WAVEfmt ".encodeToByteArray().copyInto(out, 8)
        w32(16, 16); w16(20, 1); w16(22, 1); w32(24, rate); w32(28, rate * 2); w16(32, 2); w16(34, 16)
        "data".encodeToByteArray().copyInto(out, 36)
        w32(40, data)
        for (i in 0 until n) w16(44 + i * 2, pcm[i].toInt())
        return out
    }

    /** Plays the pack sound. Silent where the platform cannot play a WAV file. */
    fun packOpen() {
        try {
            val path = file ?: run {
                val p = StorageIo.path(appDataDirectory(), "sounds", "pack_open.wav")
                if (!StorageIo.fs.exists(p)) StorageIo.writeAtomic(p, wav())
                p.toString().also { file = it }
            }
            val pl = player ?: createPreviewPlayer().also { player = it }
            pl.setVolume(0.8f)
            pl.load("file://$path")
        } catch (_: Exception) {
        }
    }
}
