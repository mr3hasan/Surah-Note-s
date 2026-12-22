package com.example.data.pdf

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import java.io.Closeable
import kotlin.random.Random

/**
 * Low-latency offline SoundPool player for realistic book page-flip audio.
 * Applies subtle pitch/volume variation so repeated turns sound organic.
 */
class PageFlipSoundPlayer(context: Context) : Closeable {
    private val appContext = context.applicationContext
    private var forwardSoundId: Int = 0
    private var backwardSoundId: Int = 0
    private val loadedIds = mutableSetOf<Int>()
    private var released = false

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .also { pool ->
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    synchronized(loadedIds) {
                        loadedIds.add(sampleId)
                    }
                }
            }
            forwardSoundId = pool.load(appContext, R.raw.page_flip_forward, 1)
            backwardSoundId = pool.load(appContext, R.raw.page_flip_backward, 1)
        }

    fun playFlip(forward: Boolean = true) {
        if (released) return
        val soundId = if (forward) forwardSoundId else backwardSoundId
        val ready = synchronized(loadedIds) { soundId != 0 && soundId in loadedIds }
        if (!ready) return
        val rate = 0.96f + Random.nextFloat() * 0.08f
        val volume = 0.78f + Random.nextFloat() * 0.16f
        try {
            soundPool.play(soundId, volume, volume, 1, 0, rate)
        } catch (_: Exception) {
        }
    }

    override fun close() {
        if (released) return
        released = true
        try {
            soundPool.release()
        } catch (_: Exception) {
        }
    }
}
