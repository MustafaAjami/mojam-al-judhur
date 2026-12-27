package com.mojam.judhur.engine

import com.mojam.judhur.model.ArabicPatternInfo
import com.mojam.judhur.model.MorphoAnalysis
import com.mojam.judhur.model.MorphoCandidate
import com.mojam.judhur.model.MuassalEntry
import com.mojam.judhur.model.RootLexiconDetail

/**
 * Native Kotlin port & enhancement of ArabicMorpho (morpho.js).
 * Combines rule-based Arabic morphological analysis (affix stripping, 52+ templates,
 * weak/hamza/assimilated-ifti'al handling) with 2,117+ authentic Arabic roots from
 * Muassal + Local Lexicon for high-confidence offline root extraction.
 */
class ArabicMorphoEngine(
    private val localDetailsByNorm: Map<String, RootLexiconDetail>,
    private val muassalByNorm: Map<String, MuassalEntry>
) {
    private val knownRoots: Set<String>
    private val properByNorm: Map<String, String>

    init {
        val known = HashSet<String>(localDetailsByNorm.size + muassalByNorm.size + 128)
        val proper = HashMap<String, String>(localDetailsByNorm.size + muassalByNorm.size + 64)

        // 1) All 2,117+ Muassal authentic Arabic roots
        for ((normKey, entry) in muassalByNorm) {
            known.add(normKey)
            val compactProper = entry.rootSpaced.replace(Regex("\\s+"), "")
            if (compactProper.isNotBlank()) {
                proper.putIfAbsent(normKey, compactProper)
            }
        }

        // 2) Local Al-Wasit / Lisan al-Arab entries (override proper display when present)
        for ((normKey, detail) in localDetailsByNorm) {
            known.add(normKey)
            proper[normKey] = detail.rootProper
        }

        // 3) Guard roots from original morpho.js
        val guards = (
            "وصل وضع وجد وقف ولد وعد ورد وزن وثق وصف وهب وهي ولي ويل وين وجه " +
                "أخذ أكل أمر أسر أشر أصل أمن أنس أنف يقظ يئس يقن يقو يقى يبس يسر سلم " +
                "شهد نظم قلم درس نصر كلم ظهر سمع لعب جلس شرب جاء ذهب حضر سافر صنع " +
                "بنى زرع نظر فهم ذكر حفظ عرف باع غفر بدأ سأل رأى حبب كبر صغر جمل حسن " +
                "نور ظلم عدل صدق كذب خوف دعا رمى جرى شكر صبر غضب فرح حزن بكى ضحك صلح فسد " +
                "عون حرك كسر طلق بسم"
            ).split(Regex("\\s+")).filter { it.isNotBlank() }

        for (g in guards) {
            val ng = normalize(g)
            known.add(ng)
            proper.putIfAbsent(ng, g)
        }

        knownRoots = known
        properByNorm = proper
    }

    fun isKnown(rootNorm: String): Boolean = rootNorm in knownRoots

    fun properOf(rootNorm: String): String = properByNorm[rootNorm] ?: rootNorm

    fun findMuassal(rootProperOrNorm: String): MuassalEntry? {
        val norm = normalize(rootProperOrNorm)
        for (k in muassalKeys(norm)) {
            muassalByNorm[k]?.let { return it }
        }
        return null
    }

    fun analyze(originalInput: String): MorphoAnalysis {
        val w = normalize(originalInput)
        if (w.isBlank()) {
            return MorphoAnalysis(originalInput, w, emptyList())
        }

        val candidates = LinkedHashMap<String, CandidateDraft>()

        fun addCand(rootNorm: String, draft: CandidateDraft) {
            if (rootNorm.length !in 3..5) return
            val existing = candidates[rootNorm]
            if (existing == null || draft.score > existing.score) {
                candidates[rootNorm] = draft
            }
        }

        val pvs = prefixVariants(w)
        for (pv in pvs) {
            val afterP = w.substring(pv.prefix.length)
            val svs = suffixVariants(afterP)
            for (sv in svs) {
                val stem = sv.rest
                if (stem.length !in 3..7) continue

                for (tpl in TEMPLATES) {
                    if (tpl.slots.size != stem.length) continue
                    val rootLetters = StringBuilder(5)
                    val idx = ArrayList<Int>(5)
                    var ok = true
                    for (i in tpl.slots.indices) {
                        val slot = tpl.slots[i]
                        val ch = stem[i]
                        if (slot == "F" || slot == "A" || slot == "L" || slot == "D" || slot == "O") {
                            rootLetters.append(ch)
                            idx.add(i)
                        } else if (slot[0] != ch) {
                            ok = false
                            break
                        }
                    }
                    if (!ok || rootLetters.length < 3) continue

                    val rootNorm = rootLetters.toString()
                    var score = tpl.weight * 10
                    val isKnownDirect = isKnown(rootNorm)
                    val hasLocalDirect = rootNorm in localDetailsByNorm
                    val hasMuassalDirect = rootNorm in muassalByNorm
                    if (isKnownDirect) score += 70
                    if (hasLocalDirect) score += 30
                    if (hasMuassalDirect) score += 12
                    // Reward rich multi-marker templates (e.g., مُتَفَاعِل, مُسْتَفْعِل, اِسْتِفْعَال) over aggressive stripping
                    val fixedMarkers = tpl.slots.count { it != "F" && it != "A" && it != "L" && it != "D" && it != "O" }
                    if (fixedMarkers >= 2) score += fixedMarkers * 5
                    score -= pv.prefix.length * 4
                    score -= sv.suffix.length * 4
                    if (sv.desc.size > 1) score -= (sv.desc.size - 1) * 6
                    if (pv.desc.isNotEmpty()) score -= 1
                    if (rootNorm.length == 4) score -= 6
                    if (rootNorm.length == 5) score -= 14
                    if (stem == rootNorm && rootNorm.length == 3 && pv.prefix.isEmpty() && sv.suffix.isEmpty()) score += 8

                    addCand(
                        rootNorm,
                        CandidateDraft(
                            rootNorm = rootNorm,
                            score = score,
                            template = tpl.name,
                            stem = stem,
                            rootIdx = idx.toList(),
                            prefix = pv.prefix,
                            prefixDesc = pv.desc,
                            suffix = sv.suffix,
                            suffixDesc = sv.desc,
                            note = ""
                        )
                    )

                    // Weak / hamza variants (أجوف / ناقص / مهموز)
                    for (alt in weakVariants(rootNorm)) {
                        val altKnown = isKnown(alt)
                        val altLocal = alt in localDetailsByNorm
                        val altMuassal = alt in muassalByNorm
                        if (altKnown || altLocal || altMuassal) {
                            var s2 = score - 6 -
                                (if (isKnownDirect) 70 else 0) -
                                (if (hasLocalDirect) 30 else 0) -
                                (if (hasMuassalDirect) 12 else 0)
                            if (altKnown) s2 += 70
                            if (altLocal) s2 += 30
                            if (altMuassal) s2 += 12
                            addCand(
                                alt,
                                CandidateDraft(
                                    rootNorm = alt,
                                    score = s2,
                                    template = "${tpl.name} (مع إبدال حرف علة)",
                                    stem = stem,
                                    rootIdx = idx.toList(),
                                    prefix = pv.prefix,
                                    prefixDesc = pv.desc,
                                    suffix = sv.suffix,
                                    suffixDesc = sv.desc,
                                    note = "اِستُبدل حرف العلة في الجذر بحرفٍ آخر: ${spaced(rootNorm)} ← ${spaced(alt)}"
                                )
                            )
                        }
                    }
                }

                // Special case: Assimilated Ifti'al verbal noun (اتّصال / اتّصالات -> وصل)
                if (stem.length == 5 && stem[0] == 'ا' && stem[1] == 'ت' && stem[3] == 'ا') {
                    val altRoot5 = "و${stem[2]}${stem[4]}"
                    if (isKnown(altRoot5) || altRoot5 in localDetailsByNorm) {
                        var s5 = 94
                        if (isKnown(altRoot5)) s5 += 70
                        if (altRoot5 in localDetailsByNorm) s5 += 30
                        if (altRoot5 in muassalByNorm) s5 += 12
                        addCand(
                            altRoot5,
                            CandidateDraft(
                                rootNorm = altRoot5,
                                score = s5,
                                template = "اِفْتِعَال (مُدغَم الواو)",
                                stem = stem,
                                rootIdx = listOf(1, 2, 4),
                                prefix = pv.prefix,
                                prefixDesc = pv.desc,
                                suffix = sv.suffix,
                                suffixDesc = sv.desc,
                                note = "أصلها مصدر على وزن افتعال وقُلبت الواو تاءً وأُدغمت: $stem ← $altRoot5"
                            )
                        )
                    }
                }

                // Special case: Assimilated Ifti'al verb (اتّصل -> وصل، ادّعى -> دعا)
                if (stem.length == 4 && stem[0] == 'ا' && stem[1] in "تدرزطظ") {
                    val altRoot = "و${stem.substring(2)}"
                    var s3 = 92
                    if (isKnown(altRoot)) s3 += 70
                    if (altRoot in localDetailsByNorm) s3 += 30
                    if (altRoot in muassalByNorm) s3 += 12
                    addCand(
                        altRoot,
                        CandidateDraft(
                            rootNorm = altRoot,
                            score = s3,
                            template = "اِفْتَعَلَ (مُدغَم الواو)",
                            stem = stem,
                            rootIdx = listOf(1, 2, 3),
                            prefix = pv.prefix,
                            prefixDesc = pv.desc,
                            suffix = sv.suffix,
                            suffixDesc = sv.desc,
                            note = "أصلها على وزن افتعل وقُلبت الواو تاءً وأُدغمت: $stem ← $altRoot"
                        )
                    )
                    for (alt4 in weakVariants(altRoot)) {
                        if (isKnown(alt4) || alt4 in localDetailsByNorm) {
                            addCand(
                                alt4,
                                CandidateDraft(
                                    rootNorm = alt4,
                                    score = s3 - 4,
                                    template = "اِفْتَعَلَ (مُدغَم الواو)",
                                    stem = stem,
                                    rootIdx = listOf(1, 2, 3),
                                    prefix = pv.prefix,
                                    prefixDesc = pv.desc,
                                    suffix = sv.suffix,
                                    suffixDesc = sv.desc,
                                    note = "مع إبدال حرف العلة"
                                )
                            )
                        }
                    }
                }
            }
        }

        // Fallback approximate root if no template matched
        if (candidates.isEmpty()) {
            val fb = w
                .replace(Regex("^(وال|فال|بال|كال|لل|ال)"), "")
                .replace(Regex("(هما|كما|هم|هن|ها|كم|كن|نا|ني|ون|ين|وا|ات|ه|ك|ي|ت|ن)$"), "")
            if (fb.length in 3..5) {
                addCand(
                    fb,
                    CandidateDraft(
                        rootNorm = fb,
                        score = 40,
                        template = "جذر تقريبي (احتياطي بعد حذف البادئات واللواحق)",
                        stem = fb,
                        rootIdx = fb.indices.toList(),
                        prefix = "",
                        prefixDesc = emptyList(),
                        suffix = "",
                        suffixDesc = emptyList(),
                        note = "لم يُعثر على وزن مطابق، فعُرضت الكلمة بعد تجريد البادئات واللواحق الظاهرة كجذر مرجح تقريبي."
                    )
                )
            }
        }

        val sorted = candidates.values
            .sortedByDescending { it.score }
            .take(8)
            .mapIndexed { idx, d ->
                val known = isKnown(d.rootNorm)
                val confidence = if (known) {
                    (82 + ((d.score - 80) / 12) + (if (idx == 0) 6 else 0)).coerceIn(80, 98)
                } else {
                    (52 + ((d.score - 60) / 10)).coerceIn(38, 74)
                }
                val proper = properOf(d.rootNorm)
                val localDetail = localDetailsByNorm[d.rootNorm]
                val muassalEntry = findMuassal(proper)
                val generatedDerivs = LinkedHashSet<String>()
                localDetail?.derivatives?.let { generatedDerivs.addAll(it) }
                generatedDerivs.addAll(generateDerivatives(d.rootNorm))

                MorphoCandidate(
                    rootNorm = d.rootNorm,
                    rootProper = proper,
                    score = d.score,
                    confidence = confidence,
                    known = known,
                    template = d.template,
                    stem = d.stem,
                    rootIdx = d.rootIdx,
                    prefix = d.prefix,
                    prefixDesc = d.prefixDesc,
                    suffix = d.suffix,
                    suffixDesc = d.suffixDesc,
                    note = d.note,
                    tags = classify(proper),
                    derivatives = generatedDerivs.toList(),
                    localDetail = localDetail,
                    muassalEntry = muassalEntry
                )
            }

        return MorphoAnalysis(
            input = originalInput,
            normalized = w,
            candidates = sorted
        )
    }

    private data class CandidateDraft(
        val rootNorm: String,
        val score: Int,
        val template: String,
        val stem: String,
        val rootIdx: List<Int>,
        val prefix: String,
        val prefixDesc: List<String>,
        val suffix: String,
        val suffixDesc: List<String>,
        val note: String
    )

    private data class PrefixVariant(val prefix: String, val desc: List<String>)
    private data class SuffixVariant(val rest: String, val suffix: String, val desc: List<String>, val depth: Int = 0)
    private data class MorphoTemplate(val name: String, val slots: List<String>, val weight: Int)

    private fun prefixVariants(w: String): List<PrefixVariant> {
        val out = ArrayList<PrefixVariant>()
        val seen = HashSet<String>()

        fun add(p: String, parts: List<String>) {
            if (!w.startsWith(p)) return
            if (w.length - p.length < 3) return
            val key = "$p|${parts.joinToString(",")}"
            if (seen.add(key)) {
                out.add(PrefixVariant(p, parts))
            }
        }

        val inter = listOf("" to "", "ا" to "همزة الاستفهام")
        val conj = listOf("" to "", "و" to "حرف العطف (و)", "ف" to "حرف العطف (ف)")
        val fut = listOf("" to "", "س" to "سين الاستقبال")
        val prep = listOf("" to "", "ب" to "حرف الجر (ب)", "ك" to "حرف الجر (ك)", "ل" to "حرف الجر (ل)")
        val art = listOf("" to "", "ال" to "أل التعريف")

        for (a in inter) {
            for (b in conj) {
                for (c in fut) {
                    for (d in prep) {
                        for (e in art) {
                            val p = a.first + b.first + c.first + d.first + e.first
                            val parts = listOf(a.second, b.second, c.second, d.second, e.second).filter { it.isNotEmpty() }
                            add(p, parts)
                        }
                    }
                }
            }
        }
        return out
    }

    private fun suffixVariants(base: String): List<SuffixVariant> {
        val out = ArrayList<SuffixVariant>()
        val queue = ArrayDeque<SuffixVariant>()
        val seen = HashSet<String>()

        val start = SuffixVariant(base, "", emptyList(), 0)
        out.add(start)
        queue.add(start)
        seen.add("$base|")

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur.depth >= 3) continue
            for ((tok, desc) in SUFFIX_TOKENS) {
                if (cur.rest.length - tok.length < 3) continue
                if (tok.length + cur.suffix.length > 6) continue
                if (tok == "ا" && cur.suffix.isNotEmpty()) continue
                if (!cur.rest.endsWith(tok)) continue
                val nextRest = cur.rest.dropLast(tok.length)
                val nextSuf = tok + cur.suffix
                val key = "$nextRest|$nextSuf"
                if (seen.add(key)) {
                    val nxt = SuffixVariant(nextRest, nextSuf, listOf(desc) + cur.desc, cur.depth + 1)
                    out.add(nxt)
                    queue.add(nxt)
                }
            }
        }
        return out
    }

    private fun weakVariants(rootNorm: String): List<String> {
        val v = ArrayList<String>()
        for (hi in rootNorm.indices) {
            if (rootNorm[hi] == 'ء') v.add(rootNorm.substring(0, hi) + "ا" + rootNorm.substring(hi + 1))
            if (rootNorm[hi] == 'ا') v.add(rootNorm.substring(0, hi) + "ء" + rootNorm.substring(hi + 1))
        }
        if (rootNorm.length == 3) {
            val mid = rootNorm[1]
            val last = rootNorm[2]
            if (mid in "اوي") {
                for (c in listOf('و', 'ي', 'ا')) {
                    if (c != mid) v.add("${rootNorm[0]}$c${rootNorm[2]}")
                }
            }
            if (last in "اوي") {
                for (c in listOf('و', 'ي', 'ا')) {
                    if (c != last) v.add("${rootNorm[0]}${rootNorm[1]}$c")
                }
            }
        }
        return v
    }

    companion object {
        private val DIACRITICS = Regex("[\u064B-\u065F\u0670\u0640]")

        fun normalize(s: String?): String {
            if (s.isNullOrBlank()) return ""
            return s
                .replace(DIACRITICS, "")
                .replace('إ', 'ا')
                .replace('أ', 'ا')
                .replace('آ', 'ا')
                .replace('ٱ', 'ا')
                .replace('ؤ', 'و')
                .replace('ئ', 'ي')
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .replace(Regex("\\s+"), "")
        }

        fun plain(s: String?): String {
            if (s.isNullOrBlank()) return ""
            return s.replace(DIACRITICS, "").trim()
        }

        fun spaced(s: String): String = s.toCharArray().joinToString(" ")

        fun muassalKeys(rootNorm: String): List<String> {
            val keys = LinkedHashSet<String>()
            keys.add(rootNorm)
            if (rootNorm.length == 3) {
                for (c in listOf('و', 'ي', 'ا')) {
                    if (c != rootNorm[1]) keys.add("${rootNorm[0]}$c${rootNorm[2]}")
                }
                for (c in listOf('و', 'ي', 'ا')) {
                    if (c != rootNorm[2]) keys.add("${rootNorm[0]}${rootNorm[1]}$c")
                }
                for (c in listOf('و', 'ي')) {
                    if (c != rootNorm[0]) keys.add("$c${rootNorm[1]}${rootNorm[2]}")
                }
            }
            for (i in rootNorm.indices) {
                if (rootNorm[i] == 'ء') keys.add(rootNorm.substring(0, i) + "ا" + rootNorm.substring(i + 1))
                if (rootNorm[i] == 'ا') keys.add(rootNorm.substring(0, i) + "ء" + rootNorm.substring(i + 1))
            }
            return keys.toList()
        }

        fun classify(rootText: String): List<String> {
            val norm = normalize(rootText)
            if (norm.length < 3) return emptyList()
            val tags = ArrayList<String>()
            val first = norm.first()
            val mid = norm[1]
            val last = norm.last()

            if (norm.length == 3) tags.add("ثلاثي")
            else if (norm.length == 4) tags.add("رباعي")
            else if (norm.length >= 5) tags.add("خماسي")

            if (first == 'و' || first == 'ي') tags.add("مثال (${if (first == 'و') "واوي" else "يائي"})")
            if (mid == 'و' || mid == 'ي' || mid == 'ا') {
                tags.add("أجوف (${when (mid) { 'ا' -> "ألفي"; 'و' -> "واوي"; else -> "يائي" }})")
            }
            if (last == 'و' || last == 'ي' || last == 'ا') tags.add("ناقص")
            if (norm.length >= 3 && norm[norm.length - 1] == norm[norm.length - 2]) tags.add("مضعّف")
            if (rootText.contains('ء') || rootText.contains('أ') || rootText.contains('إ') || rootText.contains('ئ') || rootText.contains('ؤ')) {
                tags.add("مهموز")
            }
            if (tags.size == 1) tags.add("صحيح سالم")
            return tags
        }

        fun generateDerivatives(rootNorm: String): List<String> {
            if (rootNorm.length == 3) {
                val f = rootNorm[0]
                val a = rootNorm[1]
                val l = rootNorm[2]
                return linkedSetOf(
                    "${f}ا$a$l",
                    "م${f}ا$a$l",
                    "م${f}${a}و$l",
                    "م${f}$a${l}ة",
                    "${f}${a}ا${l}ة",
                    "$f$a$l",
                    "${f}ا${a}${l}ة",
                    "ت$f$a$l",
                    "ا${f}ت$a$l",
                    "است$f$a$l",
                    "م${f}ا${a}ي$l",
                    "${f}${a}ي$l",
                    "${f}${a}و$l",
                    "ت${f}ا$a$l"
                ).toList()
            } else if (rootNorm.length == 4) {
                val a = rootNorm[0]
                val b = rootNorm[1]
                val c = rootNorm[2]
                val d = rootNorm[3]
                return linkedSetOf(
                    "$a$b$c${d}ة",
                    "م$a$b$c$d",
                    "ت$a$b$c$d",
                    "$a${b}ا$c$d"
                ).toList()
            }
            return listOf(rootNorm)
        }

        val EXAMPLE_WORDS = listOf(
            "يكتبون", "استغفار", "المكتبات", "معلمون", "اتّصل",
            "مستغفرون", "مدارس", "يقول", "منتظم", "متعاون", "قراءة", "وسيكتبون"
        )

        val PATTERNS_GUIDE = listOf(
            ArabicPatternInfo("فَعَلَ / فَعِلَ / فَعُلَ", "الفعل الثلاثي المجرّد — أصل الاشتقاق", listOf("كَتَبَ", "عَلِمَ", "حَسُنَ")),
            ArabicPatternInfo("فَاعَلَ / مُفَاعَلَة", "المشاركة والمفاعلة بين طرفين", listOf("سَافَرَ", "مُراجَعة", "مُعَامَلة")),
            ArabicPatternInfo("أَفْعَلَ / إِفْعَال", "التعدية والدخول في الشيء", listOf("إصلاح", "إيقاف", "إكرام")),
            ArabicPatternInfo("تَفَعَّلَ / تَفْعِيل", "المطاوعة والتدرّج والتكثير", listOf("تَعليم", "تنظيم", "تذكير")),
            ArabicPatternInfo("اِفْتَعَلَ / اِفْتِعَال", "الاتخاذ والمطاوعة والاجتهاد", listOf("اتّصل", "انتظام", "اجتماع")),
            ArabicPatternInfo("اِنْفَعَلَ / اِنْفِعَال", "المطاوعة والانقياد للفعل", listOf("انفتاح", "انطلاق", "انكسار")),
            ArabicPatternInfo("تَفَاعَلَ / مُتَفَاعِل", "المشاركة والتظاهر والتدرّج", listOf("متعاون", "تلاعب", "تعامل")),
            ArabicPatternInfo("اِسْتَفْعَلَ / اِسْتِفْعَال", "الطلب والصيرورة والاعتقاد", listOf("استغفار", "مستغفرون", "استحياء")),
            ArabicPatternInfo("فَاعِل / مَفْعُول", "اسم الفاعل واسم المفعول من الثلاثي", listOf("كاتب", "مكتوب", "مفهوم")),
            ArabicPatternInfo("مَفْعَل / مَفْعَلَة / مَفَاعِل", "اسم المكان والزمان وجموع التكسير", listOf("مدرسة", "مدارس", "المكتبات"))
        )

        private val SUFFIX_TOKENS = listOf(
            "هما" to "ضمير المثنى",
            "كما" to "ضمير المخاطب المثنى",
            "تما" to "علامة الفعل المثنى",
            "هن" to "ضمير الإناث",
            "هم" to "ضمير الذكور",
            "ها" to "ضمير المفردة المؤنثة",
            "كم" to "ضمير المخاطبين",
            "كن" to "ضمير المخاطبات",
            "نا" to "ضمير المتكلمين",
            "ني" to "ياء المتكلم مع نون الوقاية",
            "تم" to "علامة الفعل الماضي",
            "تن" to "علامة الفعل",
            "توا" to "علامة الفعل",
            "ون" to "واو الجماعة / جمع المذكر",
            "ين" to "ياء المخاطبة / جمع المذكر",
            "وا" to "واو الجماعة",
            "ان" to "ألف الاثنين / مثنى",
            "ات" to "جمع المؤنث السالم",
            "ه" to "ضمير الغائب / تاء مربوطة",
            "ك" to "ضمير المخاطب",
            "ي" to "ياء المتكلم",
            "ت" to "تاء الفاعل / التأنيث",
            "ن" to "نون النسوة / نون الوقاية",
            "ا" to "ألف الاثنين أو الإطلاق"
        )

        private val TEMPLATES = listOf(
            MorphoTemplate("فَعَلَ", listOf("F", "A", "L"), 10),
            MorphoTemplate("فَعْلَلَ (رباعي)", listOf("F", "A", "L", "D"), 7),
            MorphoTemplate("فَاعَلَ / فِعَال", listOf("F", "ا", "A", "L"), 9),
            MorphoTemplate("أَفْعَلَ", listOf("ا", "F", "A", "L"), 9),
            MorphoTemplate("يَفْعَلُ (مضارع)", listOf("ي", "F", "A", "L"), 9),
            MorphoTemplate("تَفْعَلُ (مضارع)", listOf("ت", "F", "A", "L"), 8),
            MorphoTemplate("أَفْعَلُ (مضارع المتكلم)", listOf("ا", "F", "A", "L"), 8),
            MorphoTemplate("نَفْعَلُ (مضارع)", listOf("ن", "F", "A", "L"), 8),
            MorphoTemplate("تَفَعَّلَ", listOf("ت", "F", "A", "L"), 8),
            MorphoTemplate("اِفْتَعَلَ", listOf("ا", "F", "ت", "A", "L"), 9),
            MorphoTemplate("اِنْفَعَلَ", listOf("ا", "ن", "F", "A", "L"), 9),
            MorphoTemplate("تَفَاعَلَ", listOf("ت", "F", "ا", "A", "L"), 8),
            MorphoTemplate("يَفْتَعِلُ", listOf("ي", "F", "ت", "A", "L"), 8),
            MorphoTemplate("يَتَفَاعَلُ", listOf("ي", "ت", "F", "ا", "A", "L"), 8),
            MorphoTemplate("يَنْفَعِلُ", listOf("ي", "ن", "F", "A", "L"), 8),
            MorphoTemplate("يُفَاعِلُ", listOf("ي", "F", "ا", "A", "L"), 8),
            MorphoTemplate("اِسْتَفْعَلَ", listOf("ا", "س", "ت", "F", "A", "L"), 9),
            MorphoTemplate("يَسْتَفْعِلُ", listOf("ي", "س", "ت", "F", "A", "L"), 8),
            MorphoTemplate("اِسْتِفْعَال", listOf("ا", "س", "ت", "F", "A", "ا", "L"), 8),
            MorphoTemplate("اِفْتِعَال", listOf("ا", "F", "ت", "A", "ا", "L"), 8),
            MorphoTemplate("اِنْفِعَال", listOf("ا", "ن", "F", "A", "ا", "L"), 8),
            MorphoTemplate("إِفْعَال", listOf("ا", "F", "A", "ا", "L"), 8),
            MorphoTemplate("تَفْعِيل", listOf("ت", "F", "A", "ي", "L"), 7),
            MorphoTemplate("مُفَاعَلَة / مُفَاعَل", listOf("م", "F", "ا", "A", "L"), 7),
            MorphoTemplate("مَفْعُول", listOf("م", "F", "A", "و", "L"), 8),
            MorphoTemplate("مَفْعَل / مُفَعِّل (اسم مكان وآلة وفاعل)", listOf("م", "F", "A", "L"), 8),
            MorphoTemplate("مَفْعَلَة", listOf("م", "F", "A", "L", "ه"), 7),
            MorphoTemplate("مَفَاعِل", listOf("م", "F", "ا", "A", "L"), 6),
            MorphoTemplate("مَفَاعِيل", listOf("م", "F", "ا", "A", "ي", "L"), 6),
            MorphoTemplate("فَعِيل", listOf("F", "A", "ي", "L"), 7),
            MorphoTemplate("فَعُول", listOf("F", "A", "و", "L"), 6),
            MorphoTemplate("فَعَّال", listOf("F", "A", "ا", "L"), 7),
            MorphoTemplate("فَعَّالَة / فَعَالَة", listOf("F", "A", "ا", "L", "ه"), 6),
            MorphoTemplate("فَعْلَة / فَعَلَة", listOf("F", "A", "L", "ه"), 6),
            MorphoTemplate("فَاعِلَة", listOf("F", "ا", "A", "L", "ه"), 6),
            MorphoTemplate("فَعَائِل", listOf("F", "A", "ا", "A", "L"), 4),
            MorphoTemplate("مُسْتَفْعِل / مُسْتَفْعَل", listOf("م", "س", "ت", "F", "A", "L"), 7),
            MorphoTemplate("مُنْفَعِل", listOf("م", "ن", "F", "A", "L"), 8),
            MorphoTemplate("مُتَفَعِّل", listOf("م", "ت", "F", "A", "L"), 7),
            MorphoTemplate("مُفْتَعِل", listOf("م", "F", "ت", "A", "L"), 7),
            MorphoTemplate("مُتَفَاعِل", listOf("م", "ت", "F", "ا", "A", "L"), 7),
            MorphoTemplate("تَفْعَلُل (رباعي مزيد)", listOf("ت", "F", "A", "L", "D"), 6),
            MorphoTemplate("اِفْعَلَلَّ (رباعي مزيد)", listOf("ا", "F", "A", "L", "D"), 6),
            MorphoTemplate("يَفْعَلِلُ (رباعي مضارع)", listOf("ي", "F", "A", "L", "D"), 7),
            MorphoTemplate("فَعْلَلَة (مصدر رباعي)", listOf("F", "A", "L", "D", "ه"), 5),
            MorphoTemplate("مَفْعَلَل (اسم رباعي)", listOf("م", "F", "A", "L", "D"), 5),
            MorphoTemplate("اِفْعِلَالّ (رباعي)", listOf("ا", "F", "A", "L", "ا", "D"), 5),
            MorphoTemplate("فَعْلَان", listOf("F", "A", "L", "ا", "ن"), 3),
            MorphoTemplate("خُمَاسِي مُجَرَّد", listOf("F", "A", "L", "D", "O"), 3),
            MorphoTemplate("أَفْعَلَلَ (خماسي مزيد)", listOf("ا", "F", "A", "L", "D", "O"), 2)
        )
    }
}
