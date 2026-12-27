package com.mojam.judhur.model

data class RootLexiconDetail(
    val rootProper: String,
    val verbForm: String,
    val generalMeaning: String,
    val meanings: List<String>,
    val derivatives: List<String>,
    val source: String
)

data class MuassalEntry(
    val normKey: String,
    val rootSpaced: String,
    val coreMeaning: String,
    val quranicQuotes: List<String>
)

data class MorphoCandidate(
    val rootNorm: String,
    val rootProper: String,
    val score: Int,
    val confidence: Int,
    val known: Boolean,
    val template: String,
    val stem: String,
    val rootIdx: List<Int>,
    val prefix: String,
    val prefixDesc: List<String>,
    val suffix: String,
    val suffixDesc: List<String>,
    val note: String,
    val tags: List<String>,
    val derivatives: List<String>,
    val localDetail: RootLexiconDetail?,
    val muassalEntry: MuassalEntry?
) {
    fun spacedRoot(): String = rootProper.toCharArray().joinToString(" ")
}

data class MorphoAnalysis(
    val input: String,
    val normalized: String,
    val candidates: List<MorphoCandidate>
)

enum class DictionaryMode(
    val id: String,
    val arabicName: String,
    val shortDesc: String
) {
    OFFLINE_ALL("offline_all", "المعاجم المحلية (بلا إنترنت)", "المؤصّل (2117 جذراً) + الوسيط ولسان العرب — فوري"),
    MUASSAL_ONLY("muassal", "الاشتقاقي المؤصّل", "د. محمد حسن جبل — المعنى المحوري وشواهد القرآن"),
    LOCAL_ONLY("local", "الوسيط ولسان العرب", "مختصرات أشهر الجذور وتصريفاتها"),
    ALL_WITH_ONLINE("all", "كل المعاجم (+ ويكاموس)", "المحلي + بحث حيّ مباشر في ويكاموس عند توفر الإنترنت"),
    AR_WIKTIONARY("ar_wiki", "ويكاموس العربي", "بحث حيّ مباشر في ar.wiktionary.org"),
    EN_WIKTIONARY("en_wiki", "English Wiktionary", "ترجمات وتعريفات إنجليزية مباشرة")
}

data class OnlineWikiResult(
    val title: String,
    val items: List<String>,
    val rootHint: String = "",
    val errorMessage: String? = null
)

data class SavedBookmark(
    val rootNorm: String,
    val rootProper: String,
    val sampleWord: String,
    val summary: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

data class ArabicPatternInfo(
    val pattern: String,
    val meaning: String,
    val examples: List<String>
)
