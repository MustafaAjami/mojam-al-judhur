package com.mojam.judhur.data

import com.mojam.judhur.engine.ArabicMorphoEngine
import com.mojam.judhur.model.OnlineWikiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Direct Android HTTPS client for Arabic & English Wiktionary (NO Perchance proxy required).
 * Gracefully handles offline mode without crashing.
 */
class OnlineDictionaryClient {

    private val cache = ConcurrentHashMap<String, OnlineWikiResult>()

    suspend fun fetchArabicWiktionary(termPlain: String): OnlineWikiResult = withContext(Dispatchers.IO) {
        val key = "ar|$termPlain"
        cache[key]?.let { return@withContext it }

        val res = try {
            val encoded = URLEncoder.encode(termPlain, "UTF-8")
            val osUrl = "https://ar.wiktionary.org/w/api.php?action=opensearch&search=$encoded&limit=6&namespace=0&format=json"
            val osBody = httpGet(osUrl)
            val normTerm = ArabicMorphoEngine.normalize(termPlain)
            val titles = ArrayList<String>()
            if (osBody != null) {
                val arr = JSONArray(osBody)
                val sugg = arr.optJSONArray(1)
                if (sugg != null) {
                    val vocalized = ArrayList<String>()
                    val plainMatches = ArrayList<String>()
                    for (i in 0 until sugg.length()) {
                        val t = sugg.optString(i)
                        if (ArabicMorphoEngine.normalize(t) == normTerm) {
                            if (Regex("[\u064B-\u065F]").containsMatchIn(t)) vocalized.add(t)
                            else plainMatches.add(t)
                        }
                    }
                    titles.addAll(vocalized)
                    titles.addAll(plainMatches)
                }
            }
            if (titles.isEmpty()) titles.add(termPlain)

            var best: OnlineWikiResult? = null
            for (title in titles.distinct().take(3)) {
                val tEnc = URLEncoder.encode(title, "UTF-8")
                val qUrl = "https://ar.wiktionary.org/w/api.php?action=query&prop=extracts&explaintext=1&redirects=1&titles=$tEnc&format=json&formatversion=2"
                val qBody = httpGet(qUrl) ?: continue
                val parsed = parseArExtract(qBody)
                if (parsed != null && parsed.items.isNotEmpty()) {
                    best = parsed
                    break
                }
            }
            best ?: OnlineWikiResult(
                title = termPlain,
                items = emptyList(),
                errorMessage = "لم يُعثر على مادة مطابقة لهذه الصورة في ويكاموس العربي."
            )
        } catch (_: Exception) {
            OnlineWikiResult(
                title = termPlain,
                items = emptyList(),
                errorMessage = "لا يوجد اتصال بالإنترنت حالياً — يمكنك الاعتماد على المعاجم المحلية المدمجة."
            )
        }

        if (res.items.isNotEmpty()) cache[key] = res
        res
    }

    suspend fun fetchEnglishWiktionary(termPlain: String): OnlineWikiResult = withContext(Dispatchers.IO) {
        val key = "en|$termPlain"
        cache[key]?.let { return@withContext it }

        val res = try {
            val enc = URLEncoder.encode(termPlain, "UTF-8")
            val url = "https://en.wiktionary.org/w/api.php?action=query&prop=extracts&explaintext=1&redirects=1&titles=$enc&format=json&formatversion=2"
            val body = httpGet(url)
            val parsed = if (body != null) parseEnExtract(body) else null
            parsed ?: OnlineWikiResult(
                title = termPlain,
                items = emptyList(),
                errorMessage = "No English Wiktionary entry found for this form."
            )
        } catch (_: Exception) {
            OnlineWikiResult(
                title = termPlain,
                items = emptyList(),
                errorMessage = "الاتصال غير متاح حالياً."
            )
        }

        if (res.items.isNotEmpty()) cache[key] = res
        res
    }

    private fun parseArExtract(jsonText: String): OnlineWikiResult? {
        val pages = JSONObject(jsonText).optJSONObject("query")?.optJSONArray("pages") ?: return null
        val page = pages.optJSONObject(0) ?: return null
        if (page.optBoolean("missing", false)) return null
        val extract = page.optString("extract", "")
        if (extract.isBlank() || extract.contains("هل كنت تقصد")) return null

        val lines = extract.split("\n")
        val meanings = ArrayList<String>()
        var rootHint = ""
        var section = ""

        for (rawLine in lines) {
            val line = rawLine.trim()
            val hm = Regex("^==+\\s*(.+?)\\s*==+$").find(line)
            if (hm != null) {
                section = hm.groupValues[1]
                continue
            }
            if (rootHint.isEmpty() && line.contains("الجذر")) {
                val rm = Regex("الجذر\\s*[:：]?\\s*([ء-يآإأ\\s]{2,24})").find(line)
                if (rm != null) rootHint = rm.groupValues[1].trim().replace(Regex("\\s+"), " ")
            }
            if (Regex("المعاني|معاني|المعنى").containsMatchIn(section) && line.length > 2 && !line.startsWith("==")) {
                meanings.add(line)
            }
        }
        if (meanings.isEmpty()) {
            for (rawLine in lines) {
                val l2 = rawLine.trim()
                if (l2.length > 8 && !l2.startsWith("==") && !l2.contains("هل كنت")) {
                    meanings.add(l2)
                    if (meanings.size >= 8) break
                }
            }
        }
        return OnlineWikiResult(
            title = page.optString("title", ""),
            items = meanings.take(10),
            rootHint = rootHint
        )
    }

    private fun parseEnExtract(jsonText: String): OnlineWikiResult? {
        val pages = JSONObject(jsonText).optJSONObject("query")?.optJSONArray("pages") ?: return null
        val page = pages.optJSONObject(0) ?: return null
        if (page.optBoolean("missing", false)) return null
        val extract = page.optString("extract", "")
        if (extract.isBlank()) return null

        val stopWords = listOf("Synonym", "Hyponym", "Antonym", "Coordinate terms", "Conjugation", "Descendants", "References", "Further reading")
        val out = ArrayList<String>()
        for (rawLine in extract.split("\n")) {
            val line = rawLine.trim()
            if (line.length < 3 || line.startsWith("==") || line.contains("IPA")) continue
            if (stopWords.any { line.startsWith(it) }) {
                if (out.size >= 3) break else continue
            }
            out.add(line)
            if (out.size >= 10) break
        }
        return OnlineWikiResult(title = page.optString("title", ""), items = out)
    }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 12000
            setRequestProperty("User-Agent", "MojamAlJudhurAndroid/1.0 (Arabic Root Lexicon)")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
