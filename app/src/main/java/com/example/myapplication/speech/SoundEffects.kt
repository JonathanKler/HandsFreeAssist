package com.example.myapplication.speech

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Sound effect utility for playing a pleasant "ding" sound on slide keyword triggers.
 */
object SoundEffects {
    private var toneGenerator: ToneGenerator? = null

    private fun getGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            try {
                toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return toneGenerator
    }

    /**
     * Plays a crisp, pleasant high "ding" confirmation sound when a slide transition is triggered.
     */
    fun playDingSound() {
        try {
            getGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
            toneGenerator = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
