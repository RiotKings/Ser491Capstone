package com.example.robotcapstone.navigation

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class SpeechManager(context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var generation = 0          // invalidates old callbacks after stop()
    private var pendingStart: (() -> Unit)? = null
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.US
                tts.setSpeechRate(0.95f)
                ready = true
                pendingStart?.invoke()
                pendingStart = null
            }
        }
    }

    /** Speaks paragraphs in order, then calls onFinished. */
    fun speak(
        paragraphs: List<String>,
        startAt: Int = 0,
        onParagraph: (Int) -> Unit,
        onFinished: () -> Unit
    ) {
        if (!ready) {
            pendingStart = { speak(paragraphs, startAt, onParagraph, onFinished) }
            return
        }
        val gen = ++generation
        tts.stop()

        if (startAt > paragraphs.lastIndex) {
            onFinished()
            return
        }

        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                val i = id?.removePrefix("p")?.toIntOrNull() ?: return
                main.post { if (gen == generation) onParagraph(i) }
            }

            override fun onDone(id: String?) {
                val i = id?.removePrefix("p")?.toIntOrNull() ?: return
                if (i == paragraphs.lastIndex) {
                    main.post { if (gen == generation) onFinished() }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {}
        })

        for (i in startAt..paragraphs.lastIndex) {
            tts.speak(paragraphs[i], TextToSpeech.QUEUE_ADD, null, "p$i")
        }
    }

    fun stop() {
        generation++
        pendingStart = null
        if (::tts.isInitialized) tts.stop()
    }

    fun shutdown() {
        stop()
        if (::tts.isInitialized) tts.shutdown()
    }
}