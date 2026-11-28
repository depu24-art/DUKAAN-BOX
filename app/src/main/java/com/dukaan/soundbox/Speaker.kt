package com.dukaan.soundbox

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Phone ke text-to-speech engine ka chhota wrapper. */
class Speaker(context: Context, private val onReady: (Boolean) -> Unit = {}) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: (() -> Unit)? = null

    var hindiOk = false
        private set

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val t = tts
            if (status == TextToSpeech.SUCCESS && t != null) {
                val r = t.setLanguage(Locale("hi", "IN"))
                hindiOk = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                if (!hindiOk) t.setLanguage(Locale.ENGLISH)
                t.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                ready = true
            }
            onReady(hindiOk)
            pending?.invoke()
            pending = null
        }
    }

    fun speak(hindi: String, english: String, volume: Float, rate: Float, times: Int) {
        val go: () -> Unit = {
            val t = tts
            if (t != null) {
                val text = if (hindiOk) hindi else english
                t.setSpeechRate(rate)
                val params = Bundle()
                params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
                for (i in 0 until times) {
                    val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                    t.speak(text, mode, params, "pay-$i")
                }
            }
        }
        if (ready) go() else pending = go
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
