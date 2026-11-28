package com.example.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.model.SpeechLanguage
import com.example.model.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class TtsManager(
    context: Context,
    private val onUtteranceFinished: (String) -> Unit,
    private val onUtteranceError: (String) -> Unit,
) {
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var allVoices: List<Voice> = emptyList()
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId != null) onUtteranceFinished(utteranceId)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId != null) onUtteranceError(utteranceId)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId != null) onUtteranceError(utteranceId)
                    }
                })
                refreshVoices()
                _isReady.value = true
            } else {
                _isReady.value = false
            }
        }
    }

    fun refreshVoices() {
        allVoices = runCatching { tts?.voices?.toList().orEmpty() }.getOrDefault(emptyList())
    }

    fun getVoicesForLanguage(language: SpeechLanguage): List<VoiceOption> {
        refreshVoices()
        val langPrefix = language.code.lowercase(Locale.US)
        return allVoices
            .filter { it.locale?.language?.lowercase(Locale.US)?.startsWith(langPrefix) == true }
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.name }))
            .map { voice ->
                val tag = voice.locale?.toLanguageTag().orEmpty()
                val label = buildVoiceLabel(voice)
                VoiceOption(name = voice.name, displayName = label, localeTag = tag)
            }
    }

    private fun buildVoiceLabel(voice: Voice): String {
        val localeName = voice.locale?.getDisplayName(Locale.getDefault())?.takeIf { it.isNotBlank() }
        val suffix = voice.name.substringAfterLast('-').take(12)
        return if (localeName != null) "$localeName ($suffix)" else voice.name
    }

    fun speak(
        text: String,
        language: SpeechLanguage,
        voiceName: String?,
        rate: Float,
        utteranceId: String,
    ): Boolean {
        val engine = tts ?: return false
        if (!_isReady.value) return false

        engine.setSpeechRate(rate.coerceIn(0.5f, 2.5f))
        val chosenVoice = voiceName?.let { name -> allVoices.find { it.name == name } }
        if (chosenVoice != null) {
            engine.voice = chosenVoice
        } else {
            val availability = engine.isLanguageAvailable(language.locale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = language.locale
            } else {
                // Still attempt setting locale so engine can fall back or speak best-effort
                engine.language = language.locale
            }
        }
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        return result == TextToSpeech.SUCCESS
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
