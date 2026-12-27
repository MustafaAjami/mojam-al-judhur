package com.mojam.judhur

import com.mojam.judhur.data.LexiconRepository
import com.mojam.judhur.engine.ArabicMorphoEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class ArabicMorphoEngineTest {

    private lateinit var engine: ArabicMorphoEngine
    private lateinit var muassalMap: Map<String, com.mojam.judhur.model.MuassalEntry>

    @Before
    fun setUp() {
        val assetsDir = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        ).first { it.exists() }

        val localJson = File(assetsDir, "lexicon.json").readText(Charsets.UTF_8)
        val muassalJson = File(assetsDir, "muassal.json").readText(Charsets.UTF_8)

        val localMap = LexiconRepository.parseLocalLexicon(localJson)
        muassalMap = LexiconRepository.parseMuassal(muassalJson)
        engine = ArabicMorphoEngine(localMap, muassalMap)
    }

    @Test
    fun loadsCompleteOfflineDatabases() {
        assertTrue("Expected > 2000 Muassal entries, got ${muassalMap.size}", muassalMap.size > 2000)
        assertTrue(engine.isKnown("كتب"))
        assertTrue(engine.isKnown("غفر"))
        assertTrue(engine.isKnown("بحر"))
    }

    @Test
    fun extractsExactRootsForAllBenchmarkWords() {
        val benchmarks = listOf(
            "يكتبون" to "كتب",
            "استغفار" to "غفر",
            "المكتبات" to "كتب",
            "معلمون" to "علم",
            "اتصل" to "وصل",
            "اتصالات" to "وصل",
            "قراءة" to "قرأ",
            "يقول" to "قول",
            "منتظم" to "نظم",
            "متعاون" to "عون"
        )

        for ((word, expectedRoot) in benchmarks) {
            val analysis = engine.analyze(word)
            assertTrue("No candidates for $word", analysis.candidates.isNotEmpty())
            val top = analysis.candidates.first()
            assertEquals(
                "Expected root '$expectedRoot' for '$word', got '${top.rootProper}' (norm=${top.rootNorm}, cands=${analysis.candidates.map { it.rootProper }})",
                ArabicMorphoEngine.normalize(expectedRoot),
                top.rootNorm
            )
            assertTrue("Expected high confidence for known root of $word", top.confidence >= 80)
        }
    }

    @Test
    fun findsMuassalCoreMeaningAndQuranicQuotesOffline() {
        val analysis = engine.analyze("الأبواب")
        val top = analysis.candidates.firstOrNull()
        assertNotNull(top)

        val muassal = engine.findMuassal("بوب")
        assertNotNull("Expected Muassal entry for بوب", muassal)
        assertTrue(muassal!!.coreMeaning.isNotBlank())
        assertTrue(muassal.quranicQuotes.isNotEmpty())
    }
}
