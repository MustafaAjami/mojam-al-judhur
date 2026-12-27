package com.mojam.judhur.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mojam.judhur.ui.MojamUiState
import com.mojam.judhur.ui.theme.MojamColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedScreen(
    state: MojamUiState,
    onSearchWord: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "المحفوظات وسجل البحث",
            color = MojamColors.EmeraldDeep,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp
        )

        // Bookmarked Roots
        MojamCard(title = "الجذور المحفوظة (${state.bookmarks.size})") {
            if (state.bookmarks.isEmpty()) {
                Text(
                    text = "لم تحفظ أي جذر بعد. عند تحليل أي كلمة اضغط أيقونة الحفظ لإضافتها هنا.",
                    color = MojamColors.InkMuted,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.bookmarks.forEach { b ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MojamColors.WarmSand)
                                .border(1.dp, MojamColors.GoldSoftBorder, RoundedCornerShape(12.dp))
                                .clickable { onSearchWord(b.sampleWord) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${b.rootProper.toCharArray().joinToString(" ")}  •  ${b.sampleWord}",
                                    color = MojamColors.EmeraldDeep,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                if (b.summary.isNotBlank()) {
                                    Text(
                                        text = b.summary,
                                        color = MojamColors.InkSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { onRemoveBookmark(b.rootNorm) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف",
                                    tint = MojamColors.InkMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search History
        MojamCard(title = "آخر ما بحثت عنه") {
            if (state.history.isEmpty()) {
                Text(
                    text = "سجل البحث فارغ حالياً.",
                    color = MojamColors.InkMuted,
                    fontSize = 14.sp
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.history.forEach { word ->
                        Surface(
                            onClick = { onSearchWord(word) },
                            shape = RoundedCornerShape(50),
                            color = MojamColors.EmeraldSoftBg,
                            border = BorderStroke(1.dp, MojamColors.EmeraldSoftBorder)
                        ) {
                            Text(
                                text = word,
                                color = MojamColors.EmeraldPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onClearHistory) {
                    Text("مسح سجل البحث", color = MojamColors.InkMuted, fontSize = 13.sp)
                }
            }
        }
    }
}
