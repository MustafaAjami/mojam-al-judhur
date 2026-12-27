package com.mojam.judhur.data

import android.content.Context
import com.mojam.judhur.engine.ArabicMorphoEngine
import com.mojam.judhur.model.MuassalEntry
import com.mojam.judhur.model.RootLexiconDetail
import com.mojam.judhur.model.SavedBookmark
import org.json.JSONArray
import org.json.JSONObject

class LexiconRepository(private val context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    data class LoadedDatabases(
        val localDetails: Map<String, RootLexiconDetail>,
        val muassalEntries: Map<String, MuassalEntry>,
        val sortedMuassalList: List<MuassalEntry>
    )

    fun loadDatabasesFromAssets(): LoadedDatabases {
        val localMap = parseLocalLexicon(readAssetText("lexicon.json"))
        val muassalMap = parseMuassal(readAssetText("muassal.json"))
        val sortedList = muassalMap.values.sortedBy { it.rootSpaced }
        return LoadedDatabases(
            localDetails = localMap,
            muassalEntries = muassalMap,
            sortedMuassalList = sortedList
        )
    }

    private fun readAssetText(fileName: String): String {
        return context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    // ======================== HISTORY & BOOKMARKS ========================
    fun loadHistory(): List<String> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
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
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
        return updated
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun loadBookmarks(): List<SavedBookmark> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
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
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
        return updated to !already
    }

    companion object {
        private const val PREFS_NAME = "mojam_judhur_prefs"
        private const val KEY_HISTORY = "search_history_v1"
        private const val KEY_BOOKMARKS = "saved_bookmarks_v1"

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
