package com.mojam.judhur.data

import com.mojam.judhur.engine.ArabicMorphoEngine
import com.mojam.judhur.model.MuassalEntry
import com.mojam.judhur.model.RootLexiconDetail
import com.mojam.judhur.model.SavedBookmark
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LexiconRepository {

    private val dataDir: File by lazy {
        val base = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
            ?: System.getProperty("user.home")
        File(base, "MojamAlJudhur").apply { mkdirs() }
    }

    private val historyFile: File get() = File(dataDir, "history.json")
    private val bookmarksFile: File get() = File(dataDir, "bookmarks.json")

    data class LoadedDatabases(
        val localDetails: Map<String, RootLexiconDetail>,
        val muassalEntries: Map<String, MuassalEntry>,
        val sortedMuassalList: List<MuassalEntry>
    )

    fun loadDatabasesFromAssets(): LoadedDatabases {
        val localMap = parseLocalLexicon(readResourceText("lexicon.json"))
        val muassalMap = parseMuassal(readResourceText("muassal.json"))
        val sortedList = muassalMap.values.sortedBy { it.rootSpaced }
        return LoadedDatabases(
            localDetails = localMap,
            muassalEntries = muassalMap,
            sortedMuassalList = sortedList
        )
    }

    private fun readResourceText(fileName: String): String {
        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(fileName)
            ?: LexiconRepository::class.java.classLoader.getResourceAsStream(fileName)
            ?: throw IllegalStateException("Missing resource: $fileName")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun loadHistory(): List<String> {
        if (!historyFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(historyFile.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotBlank()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun pushHistory(query: String): List<String> {
        val clean = query.trim()
        if (clean.isBlank()) return loadHistory()
        val updated = (listOf(clean) + loadHistory().filterNot { it == clean }).take(15)
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        try {
            historyFile.writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
        return updated
    }

    fun clearHistory() {
        try {
            if (historyFile.exists()) historyFile.delete()
        } catch (_: Exception) {
        }
    }

    fun loadBookmarks(): List<SavedBookmark> {
        if (!bookmarksFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(bookmarksFile.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val norm = o.optString("rootNorm").ifBlank { continue }
                    add(
                        SavedBookmark(
                            rootNorm = norm,
                            rootProper = o.optString("rootProper", norm),
                            sampleWord = o.optString("sampleWord", norm),
                            summary = o.optString("summary", ""),
                            savedAtMillis = o.optLong("savedAtMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.savedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun toggleBookmark(item: SavedBookmark): Pair<List<SavedBookmark>, Boolean> {
        val existing = loadBookmarks()
        val already = existing.any { it.rootNorm == item.rootNorm }
        val updated = if (already) {
            existing.filterNot { it.rootNorm == item.rootNorm }
        } else {
            listOf(item) + existing
        }
        val arr = JSONArray()
        updated.forEach { b ->
            val o = JSONObject()
            o.put("rootNorm", b.rootNorm)
            o.put("rootProper", b.rootProper)
            o.put("sampleWord", b.sampleWord)
            o.put("summary", b.summary)
            o.put("savedAtMillis", b.savedAtMillis)
            arr.put(o)
        }
        try {
            bookmarksFile.writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
        return updated to !already
    }

    companion object {
        fun parseLocalLexicon(jsonText: String): Map<String, RootLexiconDetail> {
            val map = LinkedHashMap<String, RootLexiconDetail>()
            val obj = JSONObject(jsonText)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val rawKey = keys.next()
                val entry = obj.optJSONObject(rawKey) ?: continue
                val proper = rawKey.replace(Regex("\\s+"), "")
                val norm = ArabicMorphoEngine.normalize(proper)
                val meanings = jsonArrayToList(entry.optJSONArray("m"))
                val derivs = jsonArrayToList(entry.optJSONArray("d"))
                map[norm] = RootLexiconDetail(
                    rootProper = proper,
                    verbForm = entry.optString("v", ""),
                    generalMeaning = entry.optString("g", ""),
                    meanings = meanings,
                    derivatives = derivs,
                    source = entry.optString("s", "المعجم الوسيط / لسان العرب")
                )
            }
            return map
        }

        fun parseMuassal(jsonText: String): Map<String, MuassalEntry> {
            val map = LinkedHashMap<String, MuassalEntry>(2200)
            val rootObj = JSONObject(jsonText)
            val entriesObj = rootObj.optJSONObject("entries") ?: return map
            val keys = entriesObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val e = entriesObj.optJSONObject(key) ?: continue
                val r = e.optString("r", key)
                val m = e.optString("m", "")
                val q = jsonArrayToList(e.optJSONArray("q"))
                val normKey = ArabicMorphoEngine.normalize(key)
                map[normKey] = MuassalEntry(
                    normKey = normKey,
                    rootSpaced = r,
                    coreMeaning = m,
                    quranicQuotes = q
                )
            }
            return map
        }

        private fun jsonArrayToList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotBlank()) add(s)
                }
            }
        }
    }
}
