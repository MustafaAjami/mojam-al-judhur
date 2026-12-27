package com.mojam.judhur.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mojam.judhur.engine.ArabicMorphoEngine
import com.mojam.judhur.model.MuassalEntry
import com.mojam.judhur.ui.MojamUiState
import com.mojam.judhur.ui.theme.MojamColors

private val ARABIC_LETTERS = listOf(
    "ا", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش", "ص",
    "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "ه", "و", "ي"
)

@Composable
fun ExplorerScreen(
    state: MojamUiState,
    onQueryChange: (String) -> Unit,
    onSelectLetter: (String?) -> Unit,
    onInspectRoot: (MuassalEntry) -> Unit
) {
    val filtered = remember(state.allMuassalRoots, state.explorerQuery, state.explorerLetter) {
        val qNorm = ArabicMorphoEngine.normalize(state.explorerQuery)
        val qRaw = state.explorerQuery.trim()
        state.allMuassalRoots.filter { entry ->
            val letterOk = state.explorerLetter == null || entry.normKey.startsWith(state.explorerLetter)
            val queryOk = qRaw.isBlank() ||
                entry.normKey.contains(qNorm) ||
                entry.rootSpaced.contains(qRaw) ||
                entry.coreMeaning.contains(qRaw)
            letterOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            Text(
                text = "فهرس الجذور المؤصّلة",
                color = MojamColors.EmeraldDeep,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp
            )
            Text(
                text = "تصفّح ${state.allMuassalRoots.size} جذراً عربياً أو ابحث داخل المعاني المحورية بلا إنترنت",
                color = MojamColors.InkSecondary,
                fontSize = 12.5.sp
            )
        }

        OutlinedTextField(
            value = state.explorerQuery,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = "ابحث بجذر (مثل: كتب) أو بمعنى (مثل: الماء، النور، السفر)...",
                    color = MojamColors.InkMuted,
                    fontSize = 13.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MojamColors.EmeraldPrimary)
            },
            trailingIcon = {
                if (state.explorerQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح", tint = MojamColors.InkMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MojamColors.EmeraldPrimary,
                unfocusedBorderColor = MojamColors.CardBorder,
                focusedContainerColor = MojamColors.IvoryCard,
                unfocusedContainerColor = MojamColors.IvoryCard,
                focusedTextColor = MojamColors.InkPrimary,
                unfocusedTextColor = MojamColors.InkPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Alphabet Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LetterChip("الكل", state.explorerLetter == null) { onSelectLetter(null) }
            ARABIC_LETTERS.forEach { letter ->
                LetterChip(letter, state.explorerLetter == letter) { onSelectLetter(letter) }
            }
        }

        Text(
            text = "النتائج المطابقة: ${filtered.size}",
            color = MojamColors.InkMuted,
            fontSize = 12.sp
        )

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("لا توجد جذور تطابق بحثك حالياً.", color = MojamColors.InkMuted, fontSize = 15.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered.take(250), key = { it.normKey }) { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MojamColors.IvoryCard)
                            .border(1.dp, MojamColors.CardBorder, RoundedCornerShape(14.dp))
                            .clickable { onInspectRoot(entry) }
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.rootSpaced,
                                color = MojamColors.GoldDark,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            )
                            if (entry.quranicQuotes.isNotEmpty()) {
                                Surface(
                                    color = MojamColors.EmeraldSoftBg,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${entry.quranicQuotes.size} شاهد قرآني",
                                        color = MojamColors.EmeraldPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.coreMeaning,
                            color = MojamColors.InkPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 21.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LetterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MojamColors.EmeraldDeep else MojamColors.IvoryCard,
        border = BorderStroke(1.dp, if (selected) MojamColors.EmeraldDeep else MojamColors.CardBorder)
    ) {
        Text(
            text = label,
            color = if (selected) MojamColors.GoldBright else MojamColors.EmeraldDeep,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
