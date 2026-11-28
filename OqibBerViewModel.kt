package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentExtractor
import com.example.data.PreferencesRepository
import com.example.model.DocumentItem
import com.example.model.ReadingStatsCalculator
import com.example.model.ReadingUiState
import com.example.model.SceneTheme
import com.example.model.SpeechLanguage
import com.example.model.TimerMode
import com.example.tts.TtsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OqibBerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val extractor = DocumentExtractor(application)

    private val _uiState = MutableStateFlow(ReadingUiState())
    val uiState: StateFlow<ReadingUiState> = _uiState.asStateFlow()

    private var daysSecondsMap: MutableMap<String, Int> = mutableMapOf()
    private var utteranceGeneration: Long = 0L
    private var activeUtteranceId: String? = null

    private val ttsManager = TtsManager(
        context = application,
        onUtteranceFinished = { id ->
            viewModelScope.launch {
                handleUtteranceCompleted(id)
            }
        },
        onUtteranceError = { id ->
            viewModelScope.launch {
                if (id == activeUtteranceId) {
                    stopPlayback("Ovoz chiqarishda xatolik yuz berdi")
                }
            }
        },
    )

    init {
        viewModelScope.launch {
            val stored = prefsRepo.preferencesFlow.first()
            daysSecondsMap = stored.daysSeconds.toMutableMap()
            val lang = SpeechLanguage.fromCode(stored.languageCode)
            val lib = prefsRepo.loadLibrary()

            val activeDoc = lib.documents.find { it.id == lib.activeDocumentId } ?: lib.documents.firstOrNull()
            val safeIdx = if (activeDoc != null && activeDoc.sentences.isNotEmpty()) {
                lib.activeSentenceIndex.coerceIn(0, activeDoc.sentences.lastIndex)
            } else {
                0
            }

            _uiState.update { state ->
                state.copy(
                    userName = stored.userName,
                    goalMinutes = stored.goalMinutes,
                    readMinutes = stored.readMinutes,
                    restMinutes = stored.restMinutes,
                    scene = SceneTheme.fromIndex(stored.sceneIndex),
                    themePreference = stored.themePreference,
                    language = lang,
                    speechRate = stored.speechRate,
                    documents = lib.documents,
                    activeDocumentId = activeDoc?.id,
                    currentSentenceIndex = safeIdx,
                    statusMessage = if (activeDoc != null) {
                        "${activeDoc.sentences.size} ta gap topildi"
                    } else {
                        "Tayyor"
                    },
                    stats = ReadingStatsCalculator.compute(daysSecondsMap, stored.goalMinutes),
                )
            }
        }

        viewModelScope.launch {
            ttsManager.isReady.collect { ready ->
                if (ready) {
                    val currentLang = _uiState.value.language
                    val voices = ttsManager.getVoicesForLanguage(currentLang)
                    _uiState.update { state ->
                        state.copy(
                            ttsReady = true,
                            availableVoices = voices,
                            selectedVoiceName = state.selectedVoiceName
                                ?.takeIf { sel -> voices.any { it.name == sel } }
                                ?: voices.firstOrNull()?.name,
                        )
                    }
                }
            }
        }

        startTimerLoop()
    }

    private fun startTimerLoop() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value
                if (current.timerMode == TimerMode.READ) {
                    if (current.isPlaying) {
                        val today = ReadingStatsCalculator.todayKey()
                        val updatedToday = (daysSecondsMap[today] ?: 0) + 1
                        daysSecondsMap[today] = updatedToday
                        val newSession = current.sessionSeconds + 1
                        if (newSession % 10 == 0) {
                            prefsRepo.saveDaysSeconds(daysSecondsMap.toMap())
                        }
                        val newStats = ReadingStatsCalculator.compute(daysSecondsMap, current.goalMinutes, today)
                        val left = current.readMinutes * 60 - newSession
                        if (left <= 0) {
                            utteranceGeneration++
                            activeUtteranceId = null
                            ttsManager.stop()
                            prefsRepo.saveDaysSeconds(daysSecondsMap.toMap())
                            _uiState.update {
                                it.copy(
                                    isPlaying = false,
                                    timerMode = TimerMode.REST,
                                    sessionSeconds = newSession,
                                    restSecondsLeft = it.restMinutes * 60,
                                    statusMessage = "Dam oling. Ko’zingizni uzoqqa qarating",
                                    isRestStatus = true,
                                    stats = newStats,
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    sessionSeconds = newSession,
                                    stats = newStats,
                                )
                            }
                        }
                    }
                } else {
                    val nextRest = current.restSecondsLeft - 1
                    if (nextRest <= 0) {
                        _uiState.update {
                            it.copy(
                                timerMode = TimerMode.READ,
                                sessionSeconds = 0,
                                restSecondsLeft = 0,
                                isRestStatus = false,
                                statusMessage = "Dam olish tugadi. Davom etishingiz mumkin",
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                restSecondsLeft = nextRest,
                                isRestStatus = true,
                                statusMessage = "Dam oling. Ko’zingizni uzoqqa qarating",
                            )
                        }
                    }
                }
            }
        }
    }

    fun skipRest() {
        if (_uiState.value.timerMode != TimerMode.REST) return
        _uiState.update {
            it.copy(
                timerMode = TimerMode.READ,
                sessionSeconds = 0,
                restSecondsLeft = 0,
                isRestStatus = false,
                statusMessage = "Dam olish tugadi. Davom etishingiz mumkin",
            )
        }
    }

    fun importDocuments(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            stopPlayback("Fayllar o’qilmoqda…")
            _uiState.update { it.copy(isExtracting = true, statusMessage = "Fayllar o’qilmoqda…", isRestStatus = false) }

            val newDocs = _uiState.value.documents.toMutableList()
            var lastImported: DocumentItem? = null
            var lastError: String? = null

            for (uri in uris) {
                extractor.extractFromUri(uri)
                    .onSuccess { (name, text) ->
                        val sentences = DocumentExtractor.splitSentences(text)
                        if (sentences.isEmpty()) {
                            lastError = "$name: matn topilmadi"
                        } else {
                            val item = DocumentItem(name = name, text = text, sentences = sentences)
                            newDocs.add(item)
                            lastImported = item
                        }
                    }
                    .onFailure { err ->
                        lastError = err.message ?: "Faylni ochib bo’lmadi"
                    }
            }

            if (lastImported != null) {
                val target = lastImported!!
                prefsRepo.saveLibrary(newDocs, target.id, 0)
                _uiState.update {
                    it.copy(
                        isExtracting = false,
                        documents = newDocs,
                        activeDocumentId = target.id,
                        currentSentenceIndex = 0,
                        timerMode = TimerMode.READ,
                        sessionSeconds = 0,
                        isRestStatus = false,
                        statusMessage = if (lastError != null) {
                            "${target.sentences.size} ta gap topildi ($lastError)"
                        } else {
                            "${target.sentences.size} ta gap topildi"
                        },
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isExtracting = false,
                        statusMessage = lastError ?: "Fayl ochib bo’lmadi",
                    )
                }
            }
        }
    }

    fun openDocument(documentId: String) {
        val doc = _uiState.value.documents.find { it.id == documentId } ?: return
        stopPlayback("Tayyor")
        _uiState.update {
            it.copy(
                activeDocumentId = doc.id,
                currentSentenceIndex = 0,
                timerMode = TimerMode.READ,
                sessionSeconds = 0,
                isRestStatus = false,
                statusMessage = "${doc.sentences.size} ta gap topildi",
            )
        }
        viewModelScope.launch {
            prefsRepo.saveLibrary(_uiState.value.documents, doc.id, 0)
        }
    }

    fun removeDocument(documentId: String) {
        val state = _uiState.value
        val wasActive = state.activeDocumentId == documentId
        if (wasActive) stopPlayback("Tayyor")
        val remaining = state.documents.filterNot { it.id == documentId }
        val nextActive = if (wasActive) remaining.firstOrNull() else state.activeDocument
        val nextIndex = if (wasActive) 0 else state.currentSentenceIndex
        _uiState.update {
            it.copy(
                documents = remaining,
                activeDocumentId = nextActive?.id,
                currentSentenceIndex = nextIndex,
                statusMessage = nextActive?.let { d -> "${d.sentences.size} ta gap topildi" } ?: "Tayyor",
            )
        }
        viewModelScope.launch {
            prefsRepo.saveLibrary(remaining, nextActive?.id, nextIndex)
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.isPlaying) {
            stopPlayback("To’xtatildi")
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        val state = _uiState.value
        val sentences = state.activeSentences
        if (sentences.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Avval fayl yuklang", isRestStatus = false) }
            return
        }
        if (state.timerMode == TimerMode.REST) return

        val safeIndex = state.currentSentenceIndex.coerceIn(0, sentences.lastIndex)
        _uiState.update {
            it.copy(
                isPlaying = true,
                currentSentenceIndex = safeIndex,
                isRestStatus = false,
                statusMessage = "O’qilmoqda (${safeIndex + 1}/${sentences.size})",
            )
        }
        speakCurrentSentence()
    }

    fun stopPlayback(message: String = "To’xtatildi") {
        utteranceGeneration++
        activeUtteranceId = null
        ttsManager.stop()
        _uiState.update {
            it.copy(
                isPlaying = false,
                isRestStatus = false,
                statusMessage = message,
            )
        }
        viewModelScope.launch {
            prefsRepo.saveDaysSeconds(daysSecondsMap.toMap())
            prefsRepo.saveLibrary(
                _uiState.value.documents,
                _uiState.value.activeDocumentId,
                _uiState.value.currentSentenceIndex,
            )
        }
    }

    fun selectSentence(index: Int) {
        val sentences = _uiState.value.activeSentences
        if (sentences.isEmpty()) return
        val clamped = index.coerceIn(0, sentences.lastIndex)
        _uiState.update { it.copy(currentSentenceIndex = clamped) }
        if (_uiState.value.isPlaying) {
            speakCurrentSentence()
        } else {
            viewModelScope.launch {
                prefsRepo.saveLibrary(_uiState.value.documents, _uiState.value.activeDocumentId, clamped)
            }
        }
    }

    fun previousSentence() {
        val current = _uiState.value.currentSentenceIndex
        selectSentence((current - 1).coerceAtLeast(0))
    }

    fun nextSentence() {
        val sentences = _uiState.value.activeSentences
        if (sentences.isEmpty()) return
        val current = _uiState.value.currentSentenceIndex
        selectSentence((current + 1).coerceAtMost(sentences.lastIndex))
    }

    private fun speakCurrentSentence() {
        val state = _uiState.value
        if (!state.isPlaying || state.timerMode != TimerMode.READ) return
        val sentences = state.activeSentences
        val idx = state.currentSentenceIndex
        if (idx !in sentences.indices) {
            stopPlayback("Tugadi")
            return
        }

        if (!state.ttsReady) {
            _uiState.update { it.copy(statusMessage = "Ovoz tizimi tayyorlanmoqda…") }
            return
        }

        utteranceGeneration++
        val docId = state.activeDocumentId ?: "doc"
        val uttId = "utt_${docId}_${idx}_$utteranceGeneration"
        activeUtteranceId = uttId

        _uiState.update {
            it.copy(statusMessage = "O’qilmoqda (${idx + 1}/${sentences.size})", isRestStatus = false)
        }

        val started = ttsManager.speak(
            text = sentences[idx],
            language = state.language,
            voiceName = state.selectedVoiceName,
            rate = state.speechRate,
            utteranceId = uttId,
        )
        if (!started) {
            stopPlayback("Ovoz tizimini ishga tushirib bo’lmadi")
        }
    }

    private fun handleUtteranceCompleted(utteranceId: String) {
        if (utteranceId != activeUtteranceId) return
        val state = _uiState.value
        if (!state.isPlaying || state.timerMode != TimerMode.READ) return
        val sentences = state.activeSentences
        val nextIdx = state.currentSentenceIndex + 1
        if (nextIdx >= sentences.size) {
            _uiState.update { it.copy(currentSentenceIndex = (sentences.size - 1).coerceAtLeast(0)) }
            stopPlayback("Tugadi")
            return
        }
        _uiState.update { it.copy(currentSentenceIndex = nextIdx) }
        speakCurrentSentence()
    }

    fun setLanguage(language: SpeechLanguage) {
        val voices = ttsManager.getVoicesForLanguage(language)
        _uiState.update {
            it.copy(
                language = language,
                availableVoices = voices,
                selectedVoiceName = voices.firstOrNull()?.name,
            )
        }
        viewModelScope.launch { prefsRepo.updateLanguage(language.code) }
        if (_uiState.value.isPlaying) {
            speakCurrentSentence()
        }
    }

    fun setVoice(voiceName: String) {
        _uiState.update { it.copy(selectedVoiceName = voiceName) }
        if (_uiState.value.isPlaying) {
            speakCurrentSentence()
        }
    }

    fun setSpeechRate(rate: Float) {
        _uiState.update { it.copy(speechRate = rate) }
        viewModelScope.launch { prefsRepo.updateSpeechRate(rate) }
        if (_uiState.value.isPlaying) {
            speakCurrentSentence()
        }
    }

    fun setScene(scene: SceneTheme) {
        _uiState.update { it.copy(scene = scene) }
        viewModelScope.launch { prefsRepo.updateScene(scene.index) }
    }

    fun updateUserName(name: String) {
        val cleaned = name.trim().take(24).ifEmpty { "Mehmon" }
        _uiState.update { it.copy(userName = cleaned) }
        viewModelScope.launch { prefsRepo.updateUserName(cleaned) }
    }

    fun updateSettings(readMin: Int, restMin: Int, goalMin: Int, themePref: Int) {
        val safeRead = readMin.coerceIn(1, 120)
        val safeRest = restMin.coerceIn(1, 60)
        val safeGoal = goalMin.coerceIn(5, 600)
        val safeTheme = themePref.coerceIn(0, 2)
        _uiState.update {
            it.copy(
                readMinutes = safeRead,
                restMinutes = safeRest,
                goalMinutes = safeGoal,
                themePreference = safeTheme,
                stats = ReadingStatsCalculator.compute(daysSecondsMap, safeGoal),
            )
        }
        viewModelScope.launch {
            prefsRepo.updateTimerSettings(safeRead, safeRest, safeGoal, safeTheme)
        }
    }

    fun setCameraActive(active: Boolean, message: String? = null) {
        _uiState.update {
            it.copy(
                isCameraActive = active,
                cameraMessage = message ?: "Ko’z tekshirgich: kamera ko’rinishi. Charchoqni aniqlash keyingi versiyada qo’shiladi.",
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
    }
}
