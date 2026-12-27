package com.mojam.judhur.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mojam.judhur.engine.ArabicMorphoEngine
import com.mojam.judhur.model.DictionaryMode
import com.mojam.judhur.model.MorphoAnalysis
import com.mojam.judhur.model.MorphoCandidate
import com.mojam.judhur.model.OnlineWikiResult
import com.mojam.judhur.ui.MojamUiState
import com.mojam.judhur.ui.theme.MojamColors
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: MojamUiState,
    onQueryChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onSelectDictMode: (DictionaryMode) -> Unit,
    onSwitchWord: (String) -> Unit,
    onSelectCandidate: (Int) -> Unit,
    onToggleBookmark: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Emerald Hero Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(MojamColors.EmeraldDeep, MojamColors.EmeraldPrimary, MojamColors.EmeraldLight)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = MojamColors.GoldPrimary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MojamColors.GoldPrimary.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OfflineBolt,
                        contentDescription = null,
                        tint = MojamColors.GoldBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (state.isDbReady) {
                            "يعمل محلياً بلا إنترنت • ${state.allMuassalRoots.size} جذراً مؤصلاً"
                        } else {
                            "جارٍ تجهيز المعجم المحلي..."
                        },
                        color = MojamColors.GoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "مُعجمُ الجُذورِ العربية",
                color = MojamColors.OnEmerald,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 29.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = "أدخل أي كلمة عربية فيحلّلها البرنامج صرفياً ويستخرج جذرها ومعناها في المعاجم المدمجة",
                color = MojamColors.OnEmeraldMuted,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )

            // Dictionary Mode Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DictionaryMode.entries.forEach { mode ->
                    val active = state.dictMode == mode
                    Surface(
                        onClick = { onSelectDictMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MojamColors.GoldPrimary else MojamColors.OnEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            if (active) MojamColors.GoldPrimary else MojamColors.OnEmerald.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = mode.arabicName,
                            color = if (active) MojamColors.EmeraldDeep else MojamColors.OnEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Search Input & Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.queryInput,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "اكتب كلمة عربية... مثال: يكتبون",
                            color = MojamColors.InkMuted,
                            fontSize = 14.sp
                        )
                    },
                    singleLine = true,
                    trailingIcon = {
                        if (state.queryInput.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "مسح",
                                    tint = MojamColors.InkMuted
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(null) }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MojamColors.GoldPrimary,
                        unfocusedBorderColor = MojamColors.OnEmerald.copy(alpha = 0.4f),
                        focusedContainerColor = MojamColors.IvoryCard,
                        unfocusedContainerColor = MojamColors.IvoryCard,
                        focusedTextColor = MojamColors.EmeraldDeep,
                        unfocusedTextColor = MojamColors.EmeraldDeep
                    ),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = { onSearch(null) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MojamColors.GoldPrimary,
                        contentColor = MojamColors.EmeraldDeep
                    ),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = "بحث")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("بحث", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }

            // Quick Example Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ArabicMorphoEngine.EXAMPLE_WORDS.forEach { w ->
                    Surface(
                        onClick = { onSearch(w) },
                        shape = RoundedCornerShape(50),
                        color = MojamColors.OnEmerald.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, MojamColors.OnEmerald.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = w,
                            color = MojamColors.OnEmerald,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Body Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.errorMessage != null) {
                Surface(
                    color = androidx.compose.ui.graphics.Color(0xFFFDECEC),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFFF2B8B8)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errorMessage,
                        color = androidx.compose.ui.graphics.Color(0xFF8B1E1E),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            val analysis = state.analysis
            val cand = state.activeCandidate

            if (analysis != null && cand != null) {
                // Multi-word switcher if user entered a sentence
                if (state.inputWords.size > 1) {
                    MojamCard(title = "اختر الكلمة المراد تحليلها") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.inputWords.forEach { w ->
                                val active = w == state.activeWord
                                Surface(
                                    onClick = { onSwitchWord(w) },
                                    shape = RoundedCornerShape(50),
                                    color = if (active) MojamColors.GoldPrimary else MojamColors.WarmSand,
                                    border = BorderStroke(1.dp, MojamColors.GoldSoftBorder)
                                ) {
                                    Text(
                                        text = w,
                                        color = MojamColors.EmeraldDeep,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 1) Morphological Analysis Card
                MorphoAnalysisCard(
                    analysis = analysis,
                    cand = cand,
                    selectedIdx = state.selectedCandidateIndex,
                    isBookmarked = state.bookmarks.any { it.rootNorm == cand.rootNorm },
                    onSelectCandidate = onSelectCandidate,
                    onToggleBookmark = onToggleBookmark,
                    onCopySummary = { onCopyText(buildShareSummary(analysis.input, cand)) },
                    onShareSummary = { onShareText(buildShareSummary(analysis.input, cand)) }
                )

                // 2) Local Al-Wasit / Lisan al-Arab Card
                val showLocal = state.dictMode in setOf(
                    DictionaryMode.OFFLINE_ALL,
                    DictionaryMode.LOCAL_ONLY,
                    DictionaryMode.ALL_WITH_ONLINE
                )
                if (showLocal) {
                    LocalLexiconCard(cand = cand)
                }

                // 3) Muassal Core Meaning & Quranic Quotes Card
                val showMuassal = state.dictMode in setOf(
                    DictionaryMode.OFFLINE_ALL,
                    DictionaryMode.MUASSAL_ONLY,
                    DictionaryMode.ALL_WITH_ONLINE
                )
                if (showMuassal) {
                    MuassalCard(cand = cand)
                }

                // 4) Derivatives Card
                MojamCard(title = "كلمات مشتقة من الجذر (${cand.spacedRoot()})") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cand.derivatives.forEach { deriv ->
                            Surface(
                                onClick = { onSearch(deriv) },
                                shape = RoundedCornerShape(50),
                                color = MojamColors.EmeraldSoftBg,
                                border = BorderStroke(1.dp, MojamColors.EmeraldSoftBorder)
                            ) {
                                Text(
                                    text = deriv,
                                    color = MojamColors.EmeraldPrimary,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اضغط أي كلمة مشتقة لتحليلها والبحث عن معناها فوراً.",
                        color = MojamColors.InkMuted,
                        fontSize = 12.sp
                    )
                }

                // 5) Optional Online Wiktionary Card
                val showOnline = state.dictMode in setOf(
                    DictionaryMode.ALL_WITH_ONLINE,
                    DictionaryMode.AR_WIKTIONARY,
                    DictionaryMode.EN_WIKTIONARY
                )
                if (showOnline) {
                    OnlineDictionaryCard(
                        isLoading = state.isLoadingOnline,
                        arWord = state.arWordOnline,
                        arRoot = state.arRootOnline,
                        enWord = state.enWordOnline,
                        mode = state.dictMode
                    )
                }

                // 6) Direct External Links (Browser)
                ExternalLinksCard(
                    wordPlain = ArabicMorphoEngine.plain(state.activeWord),
                    rootPlain = ArabicMorphoEngine.plain(cand.rootProper),
                    onOpenUrl = onOpenUrl
                )
            } else {
                // Welcome Help Card when no word searched yet
                MojamCard(title = "كيف يعمل معجم الجذور العربية؟") {
                    val bullets = listOf(
                        "يحلّل الكلمة صرفياً بحذف السوابق (ال، و، ف، س، ب، ك، ل) واللواحق والضمائر وعلامات الجمع والتثنية.",
                        "يطابق الجذع مع أكثر من 50 وزناً عربياً مع معالجة المعتل (الأجوف والناقص والمثال) والمهموز والافتعال المُدغَم (مثل: اتّصل ← وصل).",
                        "يضمّ أكثر من 2,117 جذراً من «المعجم الاشتقاقي المؤصّل لألفاظ القرآن الكريم» (د. محمد حسن جبل) مع المعنى المحوري والشواهد القرآنية، بالإضافة إلى مداخل الوسيط ولسان العرب — كلها تعمل محلياً بلا إنترنت!",
                        "يمكنك أيضاً تصفّح جميع الجذور أبجدياً أو البحث داخل المعاني من تبويب «الجذور» بالأسفل."
                    )
                    bullets.forEach { line ->
                        Text(
                            text = "• $line",
                            color = MojamColors.InkPrimary,
                            fontSize = 14.sp,
                            lineHeight = 23.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MorphoAnalysisCard(
    analysis: MorphoAnalysis,
    cand: MorphoCandidate,
    selectedIdx: Int,
    isBookmarked: Boolean,
    onSelectCandidate: (Int) -> Unit,
    onToggleBookmark: () -> Unit,
    onCopySummary: () -> Unit,
    onShareSummary: () -> Unit
) {
    MojamCard(title = "التحليل الصرفي واستخراج الجذر") {
        // Word + Quick Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = analysis.input,
                    color = MojamColors.EmeraldDeep,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp
                )
                Text(
                    text = "بعد التطبيع: ${analysis.normalized}",
                    color = MojamColors.InkSecondary,
                    fontSize = 12.sp
                )
            }
            Row {
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "حفظ الجذر",
                        tint = if (isBookmarked) MojamColors.GoldDark else MojamColors.EmeraldPrimary
                    )
                }
                IconButton(onClick = onCopySummary) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "نسخ",
                        tint = MojamColors.EmeraldPrimary
                    )
                }
                IconButton(onClick = onShareSummary) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "مشاركة",
                        tint = MojamColors.EmeraldPrimary
                    )
                }
            }
        }

        // Root big badge
        Spacer(modifier = Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MojamColors.WarmSand)
                .border(1.dp, MojamColors.GoldSoftBorder, RoundedCornerShape(14.dp))
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = cand.spacedRoot(),
                color = MojamColors.GoldDark,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cand.tags.forEach { tag ->
                    SmallPillTag(text = tag, isEmerald = true)
                }
                SmallPillTag(
                    text = if (cand.known) "جذر موثّق في المعجم" else "جذر مرجّح صرفياً",
                    isEmerald = cand.known
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Visual Decomposition: Prefix | Stem (highlighting root letters in gold) | Suffix
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (cand.prefix.isNotEmpty()) {
                AffixSegment(text = cand.prefix, label = "بادئة")
            }
            // Stem with highlighted root letters
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MojamColors.GoldSoftBg)
                        .border(1.dp, MojamColors.GoldSoftBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cand.stem.forEachIndexed { i, ch ->
                        val isRootLetter = i in cand.rootIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (isRootLetter) MojamColors.GoldBright else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .padding(horizontal = if (isRootLetter) 7.dp else 3.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = ch.toString(),
                                color = if (isRootLetter) MojamColors.EmeraldDeep else MojamColors.InkMuted,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp
                            )
                        }
                    }
                }
                Text(
                    text = "الوزن: ${cand.template}",
                    color = MojamColors.InkSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            if (cand.suffix.isNotEmpty()) {
                AffixSegment(text = cand.suffix, label = "لاحقة")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Step-by-step explanation
        val steps = buildList {
            if (cand.prefix.isNotEmpty()) {
                val d = if (cand.prefixDesc.isNotEmpty()) " (${cand.prefixDesc.joinToString("، ")})" else ""
                add("حذفنا من أول الكلمة: «${cand.prefix}»$d")
            }
            if (cand.suffix.isNotEmpty()) {
                val d = if (cand.suffixDesc.isNotEmpty()) " (${cand.suffixDesc.joinToString("، ")})" else ""
                add("حذفنا من آخر الكلمة: «${cand.suffix}»$d")
            }
            add("بقي الجذع: «${cand.stem}» على وزن: ${cand.template}")
            add("أصول الحروف المرتّبة: ${cand.spacedRoot()}  ←  الجذر: ${cand.rootProper}")
            if (cand.note.isNotBlank()) add(cand.note)
        }
        steps.forEach { step ->
            Text(
                text = "• $step",
                color = MojamColors.InkPrimary,
                fontSize = 13.5.sp,
                lineHeight = 22.sp,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Confidence Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "درجة الثقة بالجذر المرجّح:",
                color = MojamColors.InkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${cand.confidence}%",
                color = MojamColors.EmeraldPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { cand.confidence / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50)),
            color = MojamColors.EmeraldLight,
            trackColor = MojamColors.WarmSand
        )

        // Alternative candidate roots
        if (analysis.candidates.size > 1) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "جذور مرجّحة أخرى (اضغط للمقارنة):",
                color = MojamColors.InkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                analysis.candidates.forEachIndexed { idx, c ->
                    val active = idx == selectedIdx
                    Surface(
                        onClick = { onSelectCandidate(idx) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MojamColors.EmeraldDeep else MojamColors.WarmSand,
                        border = BorderStroke(1.dp, if (active) MojamColors.EmeraldDeep else MojamColors.GoldSoftBorder)
                    ) {
                        Text(
                            text = "${c.rootProper} (${c.confidence}%)",
                            color = if (active) MojamColors.GoldBright else MojamColors.EmeraldDeep,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalLexiconCard(cand: MorphoCandidate) {
    val detail = cand.localDetail
    MojamCard(title = "معنى الجذر (الوسيط / لسان العرب)") {
        if (detail != null) {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (detail.verbForm.isNotBlank()) {
                        Text(
                            text = detail.verbForm,
                            color = MojamColors.EmeraldPrimary,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    if (detail.generalMeaning.isNotBlank()) {
                        Text(
                            text = detail.generalMeaning,
                            color = MojamColors.InkPrimary,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    detail.meanings.forEach { m ->
                        Text(
                            text = "• $m",
                            color = MojamColors.InkPrimary,
                            fontSize = 14.sp,
                            lineHeight = 23.sp
                        )
                    }
                    Text(
                        text = "المصدر: ${detail.source}",
                        color = MojamColors.InkMuted,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            Text(
                text = "لا يوجد مدخل مختصر لهذا الجذر في قائمة الوسيط المحلية؛ راجع مادة «المعجم الاشتقاقي المؤصّل» أدناه أو اختر جذراً مرجّحاً آخر.",
                color = MojamColors.InkMuted,
                fontSize = 13.5.sp,
                lineHeight = 21.sp
            )
        }
    }
}

@Composable
private fun MuassalCard(cand: MorphoCandidate) {
    val entry = cand.muassalEntry
    MojamCard(title = "المعجم الاشتقاقي المؤصّل — د. محمد حسن جبل") {
        if (entry != null) {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = entry.rootSpaced,
                        color = MojamColors.GoldDark,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "المعنى المحوري للتركيب:",
                        color = MojamColors.EmeraldDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = entry.coreMeaning,
                        color = MojamColors.InkPrimary,
                        fontSize = 15.sp,
                        lineHeight = 25.sp
                    )
                    if (entry.quranicQuotes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "شواهد قرآنية من هذا التركيب:",
                            color = MojamColors.EmeraldDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        entry.quranicQuotes.forEach { q ->
                            Surface(
                                color = MojamColors.WarmSand,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MojamColors.GoldSoftBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "﴿ $q ﴾",
                                    color = MojamColors.EmeraldDeep,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 15.5.sp,
                                    lineHeight = 26.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "المصدر: المعجم الاشتقاقي المؤصّل لألفاظ القرآن الكريم (مضمَّن محلياً بلا إنترنت).",
                        color = MojamColors.InkMuted,
                        fontSize = 11.5.sp
                    )
                }
            }
        } else {
            Text(
                text = "لا مادة لهذا الجذر في المعجم الاشتقاقي المؤصّل، إذ يقتصر الكتاب على جذور ألفاظ القرآن الكريم.",
                color = MojamColors.InkMuted,
                fontSize = 13.5.sp,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun OnlineDictionaryCard(
    isLoading: Boolean,
    arWord: OnlineWikiResult?,
    arRoot: OnlineWikiResult?,
    enWord: OnlineWikiResult?,
    mode: DictionaryMode
) {
    MojamCard(title = "البحث المباشر في ويكاموس (عند توفر الإنترنت)") {
        if (isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = MojamColors.EmeraldPrimary
                )
                Text("جارٍ الاتصال المباشر بويكاموس...", color = MojamColors.InkSecondary, fontSize = 14.sp)
            }
        } else {
            if (mode != DictionaryMode.EN_WIKTIONARY && arWord != null) {
                WikiSection("ويكاموس العربي — الكلمة: ${arWord.title}", arWord)
            }
            if (mode != DictionaryMode.EN_WIKTIONARY && arRoot != null) {
                Spacer(modifier = Modifier.height(8.dp))
                WikiSection("ويكاموس العربي — الجذر: ${arRoot.title}", arRoot)
            }
            if (mode != DictionaryMode.AR_WIKTIONARY && enWord != null) {
                Spacer(modifier = Modifier.height(8.dp))
                WikiSection("English Wiktionary: ${enWord.title}", enWord)
            }
        }
    }
}

@Composable
private fun WikiSection(header: String, res: OnlineWikiResult) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = header,
            color = MojamColors.EmeraldDeep,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        if (res.items.isNotEmpty()) {
            res.items.forEach { item ->
                Text(text = "• $item", color = MojamColors.InkPrimary, fontSize = 13.5.sp, lineHeight = 22.sp)
            }
            if (res.rootHint.isNotBlank()) {
                Text(text = "الجذر في ويكاموس: ${res.rootHint}", color = MojamColors.InkMuted, fontSize = 12.sp)
            }
        } else {
            Text(
                text = res.errorMessage ?: "لا توجد نتائج متاحة.",
                color = MojamColors.InkMuted,
                fontSize = 13.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExternalLinksCard(
    wordPlain: String,
    rootPlain: String,
    onOpenUrl: (String) -> Unit
) {
    val wEnc = URLEncoder.encode(wordPlain, "UTF-8")
    val rEnc = URLEncoder.encode(rootPlain, "UTF-8")
    val links = listOf(
        "معاني — $wordPlain" to "https://www.almaany.com/ar/dict/ar-ar/$wEnc/",
        "معاني — الجذر $rootPlain" to "https://www.almaany.com/ar/dict/ar-ar/$rEnc/",
        "ويكاموس العربي" to "https://ar.wiktionary.org/wiki/$wEnc",
        "English Wiktionary" to "https://en.wiktionary.org/wiki/$wEnc"
    )
    MojamCard(title = "روابط المعاجم الأصلية") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            links.forEach { (label, url) ->
                Surface(
                    onClick = { onOpenUrl(url) },
                    shape = RoundedCornerShape(10.dp),
                    color = MojamColors.EmeraldDeep
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(label, color = MojamColors.OnEmerald, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MojamColors.GoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MojamCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MojamColors.IvoryCard)
            .border(1.dp, MojamColors.CardBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = MojamColors.EmeraldDeep,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = MojamColors.CardBorder)
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun AffixSegment(text: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MojamColors.AffixBg)
                .border(1.dp, MojamColors.EmeraldSoftBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Text(
                text = text,
                color = MojamColors.AffixText,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
        }
        Text(
            text = label,
            color = MojamColors.InkMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun SmallPillTag(text: String, isEmerald: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isEmerald) MojamColors.EmeraldSoftBg else MojamColors.GoldSoftBg,
        border = BorderStroke(1.dp, if (isEmerald) MojamColors.EmeraldSoftBorder else MojamColors.GoldSoftBorder)
    ) {
        Text(
            text = text,
            color = if (isEmerald) MojamColors.EmeraldPrimary else MojamColors.GoldDark,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

private fun buildShareSummary(word: String, cand: MorphoCandidate): String = buildString {
    append("معجم الجذور العربية\n")
    append("الكلمة: ").append(word).append("\n")
    append("الجذر: ").append(cand.spacedRoot()).append(" (").append(cand.tags.joinToString("، ")).append(")\n")
    append("الوزن: ").append(cand.template).append("\n")
    cand.localDetail?.let { d ->
        append("\n• ").append(d.verbForm).append("\n")
        append(d.generalMeaning).append("\n")
    }
    cand.muassalEntry?.let { m ->
        append("\n• المعنى المحوري (المعجم الاشتقاقي المؤصّل):\n")
        append(m.coreMeaning).append("\n")
    }
}
