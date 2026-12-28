package com.example.ui

import android.app.Application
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
import com.example.service.OfflineAdMobService
import com.example.service.SpeechCaptureManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SwapnaTab { DECODE, JOURNAL, SYMBOLS }

data class HomeUiState(
    val dreamInput: String = "",
    val selectedMood: DreamMood = DreamMood.CALM,
    val speechLanguage: SpeechLanguage = SpeechLanguage.HINDI,
    val validationError: String? = null
)

class SwapnaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SwapnaDatabase.getInstance(application)
    private val repository = DreamRepository(database.dreamDao())
    val dreamEngine = DreamEngine(application)
    val adMobService: AdMobService = OfflineAdMobService().also { it.initialize() }

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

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
    }

    fun clearDreamInput() {
        _homeState.value = _homeState.value.copy(dreamInput = "", validationError = null)
    }

    fun selectMood(mood: DreamMood) {
        _homeState.value = _homeState.value.copy(selectedMood = mood)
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

        val analysis = dreamEngine.analyze(text, state.selectedMood)
        _activeResult.value = analysis
        _bonusUnlocked.value = false

        // Persist immediately in Room offline database
        viewModelScope.launch {
            repository.saveAnalysis(analysis)
        }
    }

    fun openJournalEntry(entry: DreamEntity) {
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
            createdAt = entry.createdAt
        )
        _bonusUnlocked.value = false
    }

    fun closeResult() {
        _activeResult.value = null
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
        speechManager.stopAndDestroy()
    }
}
