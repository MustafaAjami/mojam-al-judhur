package com.mojam.judhur.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mojam.judhur.data.LexiconRepository
import com.mojam.judhur.data.OnlineDictionaryClient
import com.mojam.judhur.engine.ArabicMorphoEngine
import com.mojam.judhur.model.DictionaryMode
import com.mojam.judhur.model.MorphoAnalysis
import com.mojam.judhur.model.MorphoCandidate
import com.mojam.judhur.model.MuassalEntry
import com.mojam.judhur.model.OnlineWikiResult
import com.mojam.judhur.model.SavedBookmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MojamTab(val label: String) {
    SEARCH("البحث"),
    EXPLORER("الجذور"),
    SAVED("المحفوظات"),
    PATTERNS("الأوزان")
}

data class MojamUiState(
    val activeTab: MojamTab = MojamTab.SEARCH,
    val isDbReady: Boolean = false,
    val totalOfflineRoots: Int = 0,
    val dictMode: DictionaryMode = DictionaryMode.OFFLINE_ALL,
    // Search & Analysis
    val queryInput: String = "",
    val inputWords: List<String> = emptyList(),
    val activeWord: String = "",
    val analysis: MorphoAnalysis? = null,
    val selectedCandidateIndex: Int = 0,
    val errorMessage: String? = null,
    // Optional Online Wiktionary
    val isLoadingOnline: Boolean = false,
    val arWordOnline: OnlineWikiResult? = null,
    val arRootOnline: OnlineWikiResult? = null,
    val enWordOnline: OnlineWikiResult? = null,
    // Explorer (2,117+ Muassal roots)
    val allMuassalRoots: List<MuassalEntry> = emptyList(),
    val explorerQuery: String = "",
    val explorerLetter: String? = null,
    // Saved & History
    val bookmarks: List<SavedBookmark> = emptyList(),
    val history: List<String> = emptyList(),
    val snackbarMessage: String? = null
) {
    val activeCandidate: MorphoCandidate?
        get() = analysis?.candidates?.getOrNull(selectedCandidateIndex)
}

class MojamViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LexiconRepository(application)
    private val onlineClient = OnlineDictionaryClient()
    private var engine: ArabicMorphoEngine = ArabicMorphoEngine(emptyMap(), emptyMap())
    private var onlineJob: Job? = null

    private val _uiState = MutableStateFlow(MojamUiState())
    val uiState: StateFlow<MojamUiState> = _uiState.asStateFlow()

    init {
        _uiState.update {
            it.copy(
                bookmarks = repository.loadBookmarks(),
                history = repository.loadHistory()
            )
        }
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                repository.loadDatabasesFromAssets()
            }
            engine = ArabicMorphoEngine(
                localDetailsByNorm = loaded.localDetails,
                muassalByNorm = loaded.muassalEntries
            )
            _uiState.update {
                it.copy(
                    isDbReady = true,
                    totalOfflineRoots = loaded.muassalEntries.size + loaded.localDetails.size,
                    allMuassalRoots = loaded.sortedMuassalList
                )
            }
        }
    }

    fun selectTab(tab: MojamTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateQueryInput(value: String) {
        _uiState.update { it.copy(queryInput = value, errorMessage = null) }
    }

    fun selectDictionaryMode(mode: DictionaryMode) {
        _uiState.update { it.copy(dictMode = mode) }
        val state = _uiState.value
        val cand = state.activeCandidate
        if (state.activeWord.isNotBlank() && cand != null) {
            maybeLoadOnline(state.activeWord, cand, mode)
        }
    }

    fun search(overrideQuery: String? = null) {
        val raw = (overrideQuery ?: _uiState.value.queryInput).trim()
        if (raw.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "اكتب كلمةً عربيةً أولاً ثم اضغط زر البحث.") }
            return
        }
        val arabicWords = raw.split(Regex("\\s+")).filter { Regex("[\\u0621-\\u064A]").containsMatchIn(it) }
        if (arabicWords.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "لم نجد حروفاً عربية في النص المدخل. أدخل كلمة عربية واحدة أو أكثر.") }
            return
        }

        val updatedHistory = repository.pushHistory(if (raw.length <= 40) raw else arabicWords.first())
        _uiState.update {
            it.copy(
                activeTab = MojamTab.SEARCH,
                queryInput = raw,
                inputWords = arabicWords,
                history = updatedHistory,
                errorMessage = null
            )
        }
        analyzeSingleWord(arabicWords.first())
    }

    fun switchActiveWord(word: String) {
        analyzeSingleWord(word)
    }

    fun selectCandidate(index: Int) {
        val state = _uiState.value
        val cand = state.analysis?.candidates?.getOrNull(index) ?: return
        _uiState.update { it.copy(selectedCandidateIndex = index) }
        maybeLoadOnline(state.activeWord, cand, state.dictMode)
    }

    fun inspectMuassalRoot(entry: MuassalEntry) {
        val compact = entry.rootSpaced.replace(Regex("\\s+"), "")
        search(compact)
    }

    fun toggleBookmarkCurrent() {
        val state = _uiState.value
        val cand = state.activeCandidate ?: return
        val summary = cand.localDetail?.generalMeaning?.ifBlank { null }
            ?: cand.muassalEntry?.coreMeaning?.take(140)
            ?: "جذر عربي (${cand.tags.joinToString("، ")})"

        val (updated, added) = repository.toggleBookmark(
            SavedBookmark(
                rootNorm = cand.rootNorm,
                rootProper = cand.rootProper,
                sampleWord = state.activeWord,
                summary = summary
            )
        )
        _uiState.update {
            it.copy(
                bookmarks = updated,
                snackbarMessage = if (added) "حُفظ الجذر «${cand.spacedRoot()}» في المحفوظات" else "أُزيل الجذر من المحفوظات"
            )
        }
    }

    fun removeBookmark(rootNorm: String) {
        val current = _uiState.value.bookmarks.find { it.rootNorm == rootNorm } ?: return
        val (updated, _) = repository.toggleBookmark(current)
        _uiState.update {
            it.copy(
                bookmarks = updated,
                snackbarMessage = "تم الحذف من المحفوظات"
            )
        }
    }

    fun clearHistory() {
        repository.clearHistory()
        _uiState.update { it.copy(history = emptyList(), snackbarMessage = "تم مسح سجل البحث") }
    }

    fun updateExplorerQuery(q: String) {
        _uiState.update { it.copy(explorerQuery = q) }
    }

    fun selectExplorerLetter(letter: String?) {
        _uiState.update { state ->
            val next = if (state.explorerLetter == letter) null else letter
            state.copy(explorerLetter = next)
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun analyzeSingleWord(word: String) {
        val res = engine.analyze(word)
        if (res.candidates.isEmpty()) {
            _uiState.update {
                it.copy(
                    activeWord = word,
                    analysis = null,
                    errorMessage = "تعذّر تحليل هذه الكلمة صرفياً. جرّب صيغةً أخرى منها (كالماضي المجرّد أو المفرد)."
                )
            }
            return
        }
        val firstCand = res.candidates.first()
        _uiState.update {
            it.copy(
                activeWord = word,
                analysis = res,
                selectedCandidateIndex = 0,
                errorMessage = null,
                arWordOnline = null,
                arRootOnline = null,
                enWordOnline = null
            )
        }
        maybeLoadOnline(word, firstCand, _uiState.value.dictMode)
    }

    private fun maybeLoadOnline(word: String, cand: MorphoCandidate, mode: DictionaryMode) {
        onlineJob?.cancel()
        val needsAr = mode == DictionaryMode.ALL_WITH_ONLINE || mode == DictionaryMode.AR_WIKTIONARY
        val needsEn = mode == DictionaryMode.ALL_WITH_ONLINE || mode == DictionaryMode.EN_WIKTIONARY
        if (!needsAr && !needsEn) {
            _uiState.update { it.copy(isLoadingOnline = false) }
            return
        }
        val wordPlain = ArabicMorphoEngine.plain(word)
        val rootPlain = ArabicMorphoEngine.plain(cand.rootProper)
        onlineJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOnline = true) }
            val arW = if (needsAr) onlineClient.fetchArabicWiktionary(wordPlain) else null
            val arR = if (needsAr && rootPlain != wordPlain) onlineClient.fetchArabicWiktionary(rootPlain) else null
            val enW = if (needsEn) onlineClient.fetchEnglishWiktionary(wordPlain) else null
            _uiState.update {
                it.copy(
                    isLoadingOnline = false,
                    arWordOnline = arW,
                    arRootOnline = arR,
                    enWordOnline = enW
                )
            }
        }
    }
}
