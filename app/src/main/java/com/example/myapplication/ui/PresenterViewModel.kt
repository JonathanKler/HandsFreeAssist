package com.example.myapplication.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.Slide
import com.example.myapplication.speech.MicDevice
import com.example.myapplication.speech.SoundEffects
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ViewMode {
    SPEAKER_CONSOLE, // Speaker Backend with Live Slide, Up Next Preview, Voice Clicker & Keywords
    AUDIENCE_LIVE,   // Live Screen showing pure slide content as seen on projector
    TELEPROMPTER,    // Dedicated Teleprompter tab with full script pasting, blue word highlighting & auto-scroll
    SETUP,           // Deck manager, slide uploader & keywords editor
    SETTINGS         // Microphone selection, font size & presenter preferences
}

/**
 * UI State for the Presenter App.
 */
data class PresenterUiState(
    val slides: List<Slide> = Slide.getDefaultSampleSlides(),
    val currentSlideIndex: Int = 0,
    val viewMode: ViewMode = ViewMode.SPEAKER_CONSOLE,
    val isListening: Boolean = false,
    val audioRmsLevel: Float = 0f,
    val isAutoAdvanceEnabled: Boolean = false,
    val autoAdvanceIntervalSeconds: Int = 10,
    val isProjectorConnected: Boolean = false,
    val liveSpokenText: String = "",
    val spokenCharIndex: Int = 0,
    val fullScriptCharIndex: Int = 0,
    val lastTriggeredKeyword: String? = null,
    val speechError: String? = null,
    val fullScriptText: String = "Hello everyone, welcome to our presentation today. We are excited to introduce our new hands-free smart presenter app. Let's start with our vision statement.\n\nAs shown on this slide, our market strategy focuses on seamless voice recognition and smart automation for presenters.\n\nOur app completely replaces the traditional hardware slide clicker. By listening for up to 5 custom keywords, the presentation advances automatically.\n\nThank you all for your time and attention. We are now happy to open the floor for any questions from the audience.",
    val selectedMicId: Int = -1,
    val selectedMicLabel: String = "Phone Built-in Microphone",
    val availableMics: List<MicDevice> = listOf(
        MicDevice(-1, "Phone Built-in Microphone", "Built-in Mic", false)
    ),
    val teleprompterFontSizeSp: Int = 22
) {
    val currentSlide: Slide?
        get() = slides.getOrNull(currentSlideIndex)

    val nextSlidePreview: Slide?
        get() = slides.getOrNull(currentSlideIndex + 1)
}

class PresenterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PresenterUiState())
    val uiState: StateFlow<PresenterUiState> = _uiState.asStateFlow()

    private var lastTransitionTimestamp: Long = 0L
    private var autoAdvanceJob: Job? = null

    fun setViewMode(mode: ViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun updateFullScriptText(script: String) {
        _uiState.update { it.copy(fullScriptText = script, fullScriptCharIndex = 0) }
    }

    fun applyFullScriptToSlides() {
        val script = _uiState.value.fullScriptText
        if (script.isBlank()) return

        val paragraphs = script.split("\n\n").filter { it.isNotBlank() }
        if (paragraphs.isEmpty()) return

        _uiState.update { state ->
            val existingSlides = state.slides
            val updatedSlides = if (paragraphs.size <= existingSlides.size) {
                existingSlides.mapIndexed { idx, slide ->
                    if (idx < paragraphs.size) slide.copy(script = paragraphs[idx]) else slide
                }
            } else {
                paragraphs.mapIndexed { idx, paragraph ->
                    val existing = existingSlides.getOrNull(idx)
                    if (existing != null) {
                        existing.copy(script = paragraph)
                    } else {
                        Slide(
                            title = "Slide ${idx + 1}",
                            script = paragraph,
                            keywords = listOf("next", "slide")
                        )
                    }
                }
            }
            state.copy(slides = updatedSlides)
        }
    }

    fun onAudioRmsChanged(rmsdB: Float) {
        val normalized = ((rmsdB.coerceIn(-2f, 10f) + 2f) / 12f).coerceIn(0f, 1f)
        _uiState.update { it.copy(audioRmsLevel = normalized) }
    }

    fun updateAvailableMics(mics: List<MicDevice>) {
        if (mics.isEmpty()) return
        _uiState.update { state ->
            val currentSelectedStillExists = mics.any { it.id == state.selectedMicId }
            val selected = if (currentSelectedStillExists) {
                mics.first { it.id == state.selectedMicId }
            } else {
                mics.first()
            }
            state.copy(
                availableMics = mics,
                selectedMicId = selected.id,
                selectedMicLabel = selected.label
            )
        }
    }

    fun setSelectedMicrophone(mic: MicDevice) {
        _uiState.update { state ->
            state.copy(
                selectedMicId = mic.id,
                selectedMicLabel = mic.label,
                liveSpokenText = "Switched mic: ${mic.label}"
            )
        }
    }

    fun setTeleprompterFontSize(sizeSp: Int) {
        val clamped = sizeSp.coerceIn(14, 36)
        _uiState.update { it.copy(teleprompterFontSizeSp = clamped) }
    }

    fun nextSlide() {
        _uiState.update { state ->
            if (state.currentSlideIndex < state.slides.size - 1) {
                state.copy(
                    currentSlideIndex = state.currentSlideIndex + 1,
                    liveSpokenText = "",
                    spokenCharIndex = 0
                )
            } else state
        }
        resetAutoAdvanceTimerIfNeeded()
    }

    fun previousSlide() {
        _uiState.update { state ->
            if (state.currentSlideIndex > 0) {
                state.copy(
                    currentSlideIndex = state.currentSlideIndex - 1,
                    liveSpokenText = "",
                    spokenCharIndex = 0
                )
            } else state
        }
        resetAutoAdvanceTimerIfNeeded()
    }

    fun goToSlide(index: Int) {
        _uiState.update { state ->
            if (index in state.slides.indices) {
                state.copy(
                    currentSlideIndex = index,
                    liveSpokenText = "",
                    spokenCharIndex = 0
                )
            } else state
        }
        resetAutoAdvanceTimerIfNeeded()
    }

    fun toggleAutoAdvance() {
        _uiState.update { it.copy(isAutoAdvanceEnabled = !it.isAutoAdvanceEnabled) }
        if (_uiState.value.isAutoAdvanceEnabled) {
            startAutoAdvanceTimer()
        } else {
            autoAdvanceJob?.cancel()
        }
    }

    fun setAutoAdvanceInterval(seconds: Int) {
        val clamped = seconds.coerceIn(3, 120)
        _uiState.update { it.copy(autoAdvanceIntervalSeconds = clamped) }
        if (_uiState.value.isAutoAdvanceEnabled) {
            startAutoAdvanceTimer()
        }
    }

    private fun startAutoAdvanceTimer() {
        autoAdvanceJob?.cancel()
        autoAdvanceJob = viewModelScope.launch {
            while (isActive) {
                delay(_uiState.value.autoAdvanceIntervalSeconds * 1000L)
                val currentState = _uiState.value
                if (currentState.currentSlideIndex < currentState.slides.size - 1) {
                    SoundEffects.playDingSound()
                    _uiState.update { state ->
                        state.copy(
                            currentSlideIndex = state.currentSlideIndex + 1,
                            liveSpokenText = "Auto-advanced (${state.autoAdvanceIntervalSeconds}s timer)",
                            spokenCharIndex = 0
                        )
                    }
                } else {
                    _uiState.update { it.copy(isAutoAdvanceEnabled = false) }
                    break
                }
            }
        }
    }

    private fun resetAutoAdvanceTimerIfNeeded() {
        if (_uiState.value.isAutoAdvanceEnabled) {
            startAutoAdvanceTimer()
        }
    }

    fun setProjectorConnected(connected: Boolean) {
        _uiState.update { it.copy(isProjectorConnected = connected) }
    }

    fun setListeningState(isListening: Boolean) {
        _uiState.update { it.copy(isListening = isListening, audioRmsLevel = if (!isListening) 0f else it.audioRmsLevel) }
    }

    fun setSpeechError(error: String?) {
        _uiState.update { it.copy(speechError = error) }
    }

    fun clearSpeechError() {
        _uiState.update { it.copy(speechError = null) }
    }

    /**
     * Called whenever partial or final recognized speech is received from the microphone.
     * Evaluates whether any keywords were spoken and tracks reading progress through the script.
     */
    fun onSpokenTextReceived(text: String) {
        val now = System.currentTimeMillis()
        val cooldownMs = 1800L

        _uiState.update { it.copy(liveSpokenText = text) }

        val currentState = _uiState.value
        val activeSlide = currentState.currentSlide ?: return
        val slideScript = activeSlide.script
        val fullScript = currentState.fullScriptText
        val normalizedSpokenText = text.trim().lowercase()

        if (normalizedSpokenText.isEmpty()) return

        // 1. Follow along with active slide script: calculate spokenCharIndex
        if (slideScript.isNotBlank()) {
            val scriptTokens = Regex("\\w+").findAll(slideScript).map { match ->
                Triple(match.range.first, match.range.last, match.value.lowercase())
            }.toList()

            val spokenWords = normalizedSpokenText.replace(Regex("[^a-zA-Z0-9 ]"), "")
                .split("\\s+".toRegex())
                .filter { it.isNotEmpty() }

            if (spokenWords.isNotEmpty() && scriptTokens.isNotEmpty()) {
                val lastSpokenWord = spokenWords.last()
                val currentOffset = currentState.spokenCharIndex
                val matchedToken = scriptTokens.firstOrNull { (start, _, word) ->
                    start >= (currentOffset - 15).coerceAtLeast(0) && word == lastSpokenWord
                } ?: scriptTokens.firstOrNull { (_, _, word) -> word == lastSpokenWord }

                if (matchedToken != null) {
                    val newCharIndex = matchedToken.second + 1
                    if (newCharIndex > currentState.spokenCharIndex) {
                        _uiState.update { it.copy(spokenCharIndex = newCharIndex) }
                    }
                }
            }
        }

        // 2. Follow along with continuous full presentation script
        if (fullScript.isNotBlank()) {
            val fullScriptTokens = Regex("\\w+").findAll(fullScript).map { match ->
                Triple(match.range.first, match.range.last, match.value.lowercase())
            }.toList()

            val spokenWords = normalizedSpokenText.replace(Regex("[^a-zA-Z0-9 ]"), "")
                .split("\\s+".toRegex())
                .filter { it.isNotEmpty() }

            if (spokenWords.isNotEmpty() && fullScriptTokens.isNotEmpty()) {
                val lastSpokenWord = spokenWords.last()
                val currentFullOffset = currentState.fullScriptCharIndex
                val matchedToken = fullScriptTokens.firstOrNull { (start, _, word) ->
                    start >= (currentFullOffset - 25).coerceAtLeast(0) && word == lastSpokenWord
                } ?: fullScriptTokens.firstOrNull { (_, _, word) -> word == lastSpokenWord }

                if (matchedToken != null) {
                    val newFullIndex = matchedToken.second + 1
                    if (newFullIndex > currentState.fullScriptCharIndex) {
                        _uiState.update { it.copy(fullScriptCharIndex = newFullIndex) }
                    }
                }
            }
        }

        // 3. Cooldown check for slide transitions
        if (now - lastTransitionTimestamp < cooldownMs) {
            return
        }

        // 4. Match against active slide's trigger keywords
        val matchedKeyword = activeSlide.keywords.firstOrNull { keyword ->
            val normKeyword = keyword.trim().lowercase()
            normKeyword.isNotEmpty() && normalizedSpokenText.contains(normKeyword)
        }

        if (matchedKeyword != null) {
            lastTransitionTimestamp = now
            SoundEffects.playDingSound()
            _uiState.update { state ->
                val nextIndex = (state.currentSlideIndex + 1).coerceAtMost(state.slides.size - 1)
                state.copy(
                    currentSlideIndex = nextIndex,
                    lastTriggeredKeyword = matchedKeyword,
                    liveSpokenText = "Detected keyword: \"$matchedKeyword\"",
                    spokenCharIndex = 0
                )
            }
            resetAutoAdvanceTimerIfNeeded()
        }
    }

    fun addSlideImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newSlides = uris.mapIndexed { index, uri ->
            val slideNumber = _uiState.value.slides.size + index + 1
            Slide(
                title = "Slide $slideNumber",
                imageUri = uri,
                script = "Reading script for Slide $slideNumber...",
                keywords = listOf("next slide", "moving on")
            )
        }
        _uiState.update { state ->
            state.copy(slides = state.slides + newSlides)
        }
    }

    fun addBlankSlide() {
        _uiState.update { state ->
            val slideNumber = state.slides.size + 1
            val newSlide = Slide(
                title = "Slide $slideNumber",
                script = "Script for slide $slideNumber...",
                keywords = listOf("next", "slide")
            )
            state.copy(slides = state.slides + newSlide)
        }
    }

    fun deleteSlide(index: Int) {
        _uiState.update { state ->
            if (state.slides.size <= 1) return@update state
            val updatedList = state.slides.toMutableList().apply { removeAt(index) }
            val newIndex = state.currentSlideIndex.coerceAtMost(updatedList.size - 1)
            state.copy(slides = updatedList, currentSlideIndex = newIndex, spokenCharIndex = 0)
        }
    }

    fun updateSlideTitle(index: Int, newTitle: String) {
        _uiState.update { state ->
            if (index !in state.slides.indices) return@update state
            val updatedList = state.slides.toMutableList()
            updatedList[index] = updatedList[index].copy(title = newTitle)
            state.copy(slides = updatedList)
        }
    }

    fun updateSlideScript(index: Int, newScript: String) {
        _uiState.update { state ->
            if (index !in state.slides.indices) return@update state
            val updatedList = state.slides.toMutableList()
            updatedList[index] = updatedList[index].copy(script = newScript)
            state.copy(slides = updatedList)
        }
    }

    fun addKeywordToSlide(index: Int, rawKeyword: String) {
        val trimmed = rawKeyword.trim()
        if (trimmed.isEmpty()) return

        _uiState.update { state ->
            if (index !in state.slides.indices) return@update state
            val currentSlide = state.slides[index]
            if (currentSlide.keywords.size >= Slide.MAX_KEYWORDS_PER_SLIDE) return@update state
            if (currentSlide.keywords.any { it.equals(trimmed, ignoreCase = true) }) return@update state

            val updatedList = state.slides.toMutableList()
            updatedList[index] = currentSlide.copy(
                keywords = currentSlide.keywords + trimmed
            )
            state.copy(slides = updatedList)
        }
    }

    fun removeKeywordFromSlide(index: Int, keyword: String) {
        _uiState.update { state ->
            if (index !in state.slides.indices) return@update state
            val currentSlide = state.slides[index]
            val updatedList = state.slides.toMutableList()
            updatedList[index] = currentSlide.copy(
                keywords = currentSlide.keywords.filterNot { it.equals(keyword, ignoreCase = true) }
            )
            state.copy(slides = updatedList)
        }
    }

    fun autoSuggestKeywords(index: Int) {
        _uiState.update { state ->
            if (index !in state.slides.indices) return@update state
            val slide = state.slides[index]
            val words = slide.script.lowercase()
                .replace(Regex("[^a-zA-Z0-9 ]"), "")
                .split("\\s+".toRegex())
                .filter { it.length > 3 && it !in commonStopWords }
                .distinct()
                .take(Slide.MAX_KEYWORDS_PER_SLIDE)

            val updatedList = state.slides.toMutableList()
            updatedList[index] = slide.copy(keywords = words)
            state.copy(slides = updatedList)
        }
    }

    companion object {
        private val commonStopWords = setOf(
            "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
            "his", "from", "they", "say", "her", "she", "or", "an", "will", "my", "one",
            "all", "would", "there", "their", "what", "so", "up", "out", "if", "about",
            "who", "get", "which", "go", "me", "when", "make", "can", "like", "time", "just"
        )
    }
}
