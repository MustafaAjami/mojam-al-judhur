package com.mojam.judhur.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mojam.judhur.engine.ArabicMorphoEngine
import com.mojam.judhur.ui.theme.MojamColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatternsScreen(
    onTryExample: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "دليل الميزان الصرفي والأوزان",
            color = MojamColors.EmeraldDeep,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp
        )
        Text(
            text = "اضغط على أي مثال لتحليله صرفياً واستخراج جذره ومعناه فوراً:",
            color = MojamColors.InkSecondary,
            fontSize = 13.sp
        )

        ArabicMorphoEngine.PATTERNS_GUIDE.forEach { info ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MojamColors.IvoryCard)
                    .border(1.dp, MojamColors.CardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = info.pattern,
                    color = MojamColors.GoldDark,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    text = info.meaning,
                    color = MojamColors.InkPrimary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    info.examples.forEach { ex ->
                        Surface(
                            onClick = { onTryExample(ex) },
                            shape = RoundedCornerShape(50),
                            color = MojamColors.EmeraldSoftBg,
                            border = BorderStroke(1.dp, MojamColors.EmeraldSoftBorder)
                        ) {
                            Text(
                                text = "جرّب: $ex",
                                color = MojamColors.EmeraldPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
