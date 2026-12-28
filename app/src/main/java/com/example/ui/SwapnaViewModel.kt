package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DreamAnalysisResult
import com.example.data.DreamEngine
import com.example.data.DreamEntity
import com.example.data.DreamMood
import com.example.data.DreamSymbol
import com.example.data.SpeechLanguage
import com.example.data.local.DreamRepository
import com.example.data.local.SwapnaDatabase
import com.example.service.AdMobService
import com.example.service.GeminiDreamService
import com.example.service.GuideChatMessage
import com.example.service.OfflineAdMobService
import com.example.service.SpeechCaptureManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "SwapnaViewModel"

enum class SwapnaTab { DECODE, JOURNAL, SYMBOLS }

enum class DecodeMode { GEMINI_AI, OFFLINE }

sealed interface AiDecodeState {
    data object Idle : AiDecodeState
    data object Loading : AiDecodeState
    data class Error(val message: String) : AiDecodeState
}

data class GuideChatUiState(
    val messages: List<GuideChatMessage> = emptyList(),
    val input: String = "",
    val streamingReply: String = "",
    val isSending: Boolean = false,
    val errorMessage: String? = null
)

data class HomeUiState(
    val dreamInput: String = "",
    val selectedMood: DreamMood = DreamMood.CALM,
    val speechLanguage: SpeechLanguage = SpeechLanguage.HINDI,
    val decodeMode: DecodeMode = DecodeMode.GEMINI_AI,
    val validationError: String? = null
)

class SwapnaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SwapnaDatabase.getInstance(application)
    private val repository = DreamRepository(database.dreamDao())
    val dreamEngine = DreamEngine(application)
    private val geminiDreamService = GeminiDreamService()
    val adMobService: AdMobService = OfflineAdMobService().also { it.initialize() }

    private var decodeJob: Job? = null
    private var chatJob: Job? = null

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _aiDecodeState = MutableStateFlow<AiDecodeState>(AiDecodeState.Idle)
    val aiDecodeState: StateFlow<AiDecodeState> = _aiDecodeState.asStateFlow()

    private val _guideChatState = MutableStateFlow(GuideChatUiState())
    val guideChatState: StateFlow<GuideChatUiState> = _guideChatState.asStateFlow()

    private val _activeTab = MutableStateFlow(SwapnaTab.DECODE)
    val activeTab: StateFlow<SwapnaTab> = _activeTab.asStateFlow()

    private val _activeResult = MutableStateFlow<DreamAnalysisResult?>(null)
    val activeResult: StateFlow<DreamAnalysisResult?> = _activeResult.asStateFlow()

    private val _bonusUnlocked = MutableStateFlow(false)
    val bonusUnlocked: StateFlow<Boolean> = _bonusUnlocked.asStateFlow()

    private val _journalSearch = MutableStateFlow("")
    val journalSearch: StateFlow<String> = _journalSearch.asStateFlow()

    private val _journalMoodFilter = MutableStateFlow<DreamMood?>(null)
    val journalMoodFilter: StateFlow<DreamMood?> = _journalMoodFilter.asStateFlow()

    private val _symbolSearch = MutableStateFlow("")
    val symbolSearch: StateFlow<String> = _symbolSearch.asStateFlow()

    private val _symbolCategory = MutableStateFlow("All")
    val symbolCategory: StateFlow<String> = _symbolCategory.asStateFlow()

    val speechManager = SpeechCaptureManager(application) { transcript ->
        _homeState.value = _homeState.value.copy(
            dreamInput = transcript,
            validationError = null
        )
    }

    val allDreams: StateFlow<List<DreamEntity>> = repository.allDreams
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val streakDays: StateFlow<Int> = allDreams
        .map { repository.calculateStreakDays(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val filteredDreams: StateFlow<List<DreamEntity>> = combine(
        allDreams,
        _journalSearch,
        _journalMoodFilter
    ) { dreams, query, moodFilter ->
        val q = query.trim().lowercase()
        dreams.filter { entry ->
            val moodMatch = moodFilter == null || entry.mood == moodFilter
            val queryMatch = q.isEmpty() ||
                entry.dreamText.lowercase().contains(q) ||
                entry.traditionalEn.lowercase().contains(q) ||
                entry.traditionalHi.lowercase().contains(q) ||
                entry.sentimentLabelEn.lowercase().contains(q) ||
                entry.sentimentLabelHi.lowercase().contains(q)
            moodMatch && queryMatch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allCategories: List<String> = dreamEngine.getCategories()

    val filteredSymbols: StateFlow<List<DreamSymbol>> = combine(
        _symbolSearch,
        _symbolCategory
    ) { query, category ->
        val q = query.trim().lowercase()
        dreamEngine.symbols.filter { symbol ->
            val catMatch = category == "All" || symbol.category.equals(category, ignoreCase = true)
            val qMatch = q.isEmpty() ||
                symbol.nameEn.lowercase().contains(q) ||
                symbol.nameHi.lowercase().contains(q) ||
                symbol.keywords.any { it.contains(q) } ||
                symbol.traditionalEn.lowercase().contains(q)
            catMatch && qMatch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = dreamEngine.symbols
    )

    fun selectTab(tab: SwapnaTab) {
        _activeTab.value = tab
    }

    fun updateDreamInput(text: String) {
        _homeState.value = _homeState.value.copy(
            dreamInput = text,
            validationError = null
        )
        if (_aiDecodeState.value is AiDecodeState.Error) {
            _aiDecodeState.value = AiDecodeState.Idle
        }
    }

    fun clearDreamInput() {
        _homeState.value = _homeState.value.copy(dreamInput = "", validationError = null)
        _aiDecodeState.value = AiDecodeState.Idle
    }

    fun selectMood(mood: DreamMood) {
        _homeState.value = _homeState.value.copy(selectedMood = mood)
    }

    fun selectDecodeMode(mode: DecodeMode) {
        _homeState.value = _homeState.value.copy(decodeMode = mode)
        if (mode == DecodeMode.OFFLINE && _aiDecodeState.value is AiDecodeState.Error) {
            _aiDecodeState.value = AiDecodeState.Idle
        }
    }

    fun toggleSpeechLanguage() {
        val next = if (_homeState.value.speechLanguage == SpeechLanguage.HINDI) {
            SpeechLanguage.ENGLISH
        } else {
            SpeechLanguage.HINDI
        }
        _homeState.value = _homeState.value.copy(speechLanguage = next)
    }

    fun setQuickExample(text: String, mood: DreamMood) {
        _homeState.value = _homeState.value.copy(
            dreamInput = text,
            selectedMood = mood,
            validationError = null
        )
        if (_aiDecodeState.value is AiDecodeState.Error) {
            _aiDecodeState.value = AiDecodeState.Idle
        }
    }

    fun decodeCurrentDream() {
        speechManager.stopListening()
        val state = _homeState.value
        val text = state.dreamInput.trim()
        if (text.length < 3) {
            _homeState.value = state.copy(
                validationError = "Speak or type at least a few words about your dream."
            )
            return
        }

        if (state.decodeMode == DecodeMode.OFFLINE) {
            decodeOffline(text, state.selectedMood)
            return
        }

        decodeJob?.cancel()
        _aiDecodeState.value = AiDecodeState.Loading
        decodeJob = viewModelScope.launch {
            try {
                val matchedSymbols = dreamEngine.matchSymbols(text)
                val analysis = geminiDreamService.interpretDream(
                    dreamText = text,
                    mood = state.selectedMood,
                    matchedSymbols = matchedSymbols
                )
                presentAndPersistResult(analysis)
                _aiDecodeState.value = AiDecodeState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini dream decoding timed out", e)
                _aiDecodeState.value = AiDecodeState.Error(
                    "Gemini request timed out. Please retry or use Offline mode."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini dream decoding failed", e)
                _aiDecodeState.value = AiDecodeState.Error(
                    e.localizedMessage ?: "Failed to decode dream with Gemini AI."
                )
            }
        }
    }

    fun decodeOfflineFallback() {
        speechManager.stopListening()
        decodeJob?.cancel()
        val state = _homeState.value
        val text = state.dreamInput.trim()
        if (text.length < 3) {
            _homeState.value = state.copy(
                validationError = "Speak or type at least a few words about your dream."
            )
            return
        }
        _aiDecodeState.value = AiDecodeState.Idle
        decodeOffline(text, state.selectedMood)
    }

    private fun decodeOffline(text: String, mood: DreamMood) {
        val analysis = dreamEngine.analyze(text, mood)
        presentAndPersistResult(analysis)
    }

    private fun presentAndPersistResult(analysis: DreamAnalysisResult) {
        resetGuideChat()
        _activeResult.value = analysis
        _bonusUnlocked.value = false
        viewModelScope.launch {
            repository.saveAnalysis(analysis)
        }
    }

    fun openJournalEntry(entry: DreamEntity) {
        resetGuideChat()
        val matched = dreamEngine.getSymbolsByIds(entry.symbolIds)
        _activeResult.value = DreamAnalysisResult(
            dreamText = entry.dreamText,
            mood = entry.mood,
            matchedSymbols = matched,
            traditionalHi = entry.traditionalHi,
            traditionalEn = entry.traditionalEn,
            psychologicalHi = entry.psychologicalHi,
            psychologicalEn = entry.psychologicalEn,
            guidanceHi = entry.guidanceHi,
            guidanceEn = entry.guidanceEn,
            bonusReflectionHi = entry.bonusReflectionHi,
            bonusReflectionEn = entry.bonusReflectionEn,
            sentimentLabelEn = entry.sentimentLabelEn,
            sentimentLabelHi = entry.sentimentLabelHi,
            sentimentScore = entry.sentimentScore,
            createdAt = entry.createdAt,
            isAiGenerated = entry.isAiGenerated
        )
        _bonusUnlocked.value = false
    }

    fun closeResult() {
        resetGuideChat()
        _activeResult.value = null
    }

    fun updateGuideChatInput(text: String) {
        _guideChatState.value = _guideChatState.value.copy(
            input = text,
            errorMessage = null
        )
    }

    fun sendGuideChatMessage(overrideText: String? = null) {
        val currentResult = _activeResult.value ?: return
        val currentChat = _guideChatState.value
        if (currentChat.isSending) return

        val prompt = (overrideText ?: currentChat.input).trim()
        if (prompt.isEmpty()) return

        val priorMessages = currentChat.messages
        val userMsg = GuideChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt
        )
        _guideChatState.value = currentChat.copy(
            messages = priorMessages + userMsg,
            input = "",
            streamingReply = "",
            isSending = true,
            errorMessage = null
        )

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            try {
                val reply = geminiDreamService.streamFollowUp(
                    dreamResult = currentResult,
                    priorMessages = priorMessages,
                    userMessage = prompt,
                    onPartialUpdate = { partial ->
                        _guideChatState.value = _guideChatState.value.copy(
                            streamingReply = partial
                        )
                    }
                )
                val modelMsg = GuideChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = reply
                )
                _guideChatState.value = _guideChatState.value.copy(
                    messages = _guideChatState.value.messages + modelMsg,
                    streamingReply = "",
                    isSending = false
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Follow-up chat timed out", e)
                _guideChatState.value = _guideChatState.value.copy(
                    streamingReply = "",
                    isSending = false,
                    errorMessage = "Reply timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Follow-up chat failed", e)
                _guideChatState.value = _guideChatState.value.copy(
                    streamingReply = "",
                    isSending = false,
                    errorMessage = e.localizedMessage ?: "Could not reach Gemini right now."
                )
            }
        }
    }

    private fun resetGuideChat() {
        chatJob?.cancel()
        _guideChatState.value = GuideChatUiState()
    }

    fun unlockBonusReflection() {
        adMobService.showRewardedAd(
            onRewardEarned = { _bonusUnlocked.value = true }
        )
    }

    fun deleteDream(entity: DreamEntity) {
        viewModelScope.launch {
            repository.deleteById(entity.id)
        }
    }

    fun restoreDream(entity: DreamEntity) {
        viewModelScope.launch {
            repository.restoreDream(entity)
        }
    }

    fun updateJournalSearch(q: String) {
        _journalSearch.value = q
    }

    fun selectJournalMoodFilter(mood: DreamMood?) {
        _journalMoodFilter.value = if (_journalMoodFilter.value == mood) null else mood
    }

    fun updateSymbolSearch(q: String) {
        _symbolSearch.value = q
    }

    fun selectSymbolCategory(category: String) {
        _symbolCategory.value = category
    }

    override fun onCleared() {
        super.onCleared()
        decodeJob?.cancel()
        chatJob?.cancel()
        speechManager.stopAndDestroy()
    }
}
