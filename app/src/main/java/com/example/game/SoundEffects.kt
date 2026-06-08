package com.example.game

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

object SoundEffects {
    private var toneGen: ToneGenerator? = null
    var isEnabled: Boolean = true

    init {
        try {
            // Priority interactive sounds stream
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
        } catch (e: Exception) {
            Log.e("SoundEffects", "Could not initialize ToneGenerator", e)
        }
    }

    fun playJump() {
        if (!isEnabled) return
        Thread {
            try {
                toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
            } catch (e: Exception) { /* Silent */ }
        }.start()
    }

    fun playCoin() {
        if (!isEnabled) return
        Thread {
            try {
                // High double chime
                toneGen?.startTone(ToneGenerator.TONE_DTMF_D, 60)
            } catch (e: Exception) { /* Silent */ }
        }.start()
    }

    fun playSlide() {
        if (!isEnabled) return
        Thread {
            try {
                toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 50)
            } catch (e: Exception) { /* Silent */ }
        }.start()
    }

    fun playCrash() {
        if (!isEnabled) return
        Thread {
            try {
                toneGen?.startTone(ToneGenerator.TONE_SUP_ERROR, 280)
            } catch (e: Exception) { /* Silent */ }
        }.start()
    }

    fun playClick() {
        if (!isEnabled) return
        Thread {
            try {
                toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 40)
            } catch (e: Exception) { /* Silent */ }
        }.start()
    }

    fun playUnlock() {
        if (!isEnabled) return
        Thread {
            try {
                toneGen?.startTone(ToneGenerator.TONE_CDMA_PIP, 150)
                Thread.sleep(80)
                toneGen?.startTone(ToneGenerator.TONE_CDMA_PIP, 150)
            } catch (e: Exception) { /* Silent */ }
        }.start()
    }
}
