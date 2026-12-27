package com.mojam.judhur.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

object MojamColors {
    val ParchmentBg = Color(0xFFF6EFE0)
    val IvoryCard = Color(0xFFFFFDF7)
    val WarmSand = Color(0xFFFAF3DC)
    val CardBorder = Color(0xFFE5D8B8)
    val EmeraldDeep = Color(0xFF0D3B2E)
    val EmeraldPrimary = Color(0xFF14532D)
    val EmeraldLight = Color(0xFF1B6B4A)
    val EmeraldSoftBg = Color(0xFFE9F4EC)
    val EmeraldSoftBorder = Color(0xFFBCD8C8)
    val GoldPrimary = Color(0xFFD4AF37)
    val GoldBright = Color(0xFFF3D27A)
    val GoldDark = Color(0xFF8A6D1F)
    val GoldSoftBg = Color(0xFFFFF7DD)
    val GoldSoftBorder = Color(0xFFE5CF8A)
    val AffixBg = Color(0xFFEEF2EE)
    val AffixText = Color(0xFF55665D)
    val InkPrimary = Color(0xFF1E2E28)
    val InkSecondary = Color(0xFF665A38)
    val InkMuted = Color(0xFF8A7A4D)
    val OnEmerald = Color(0xFFFFFFFF)
    val OnEmeraldMuted = Color(0xFFD3ECE0)
}

private val MojamColorScheme = lightColorScheme(
    primary = MojamColors.EmeraldPrimary,
    onPrimary = MojamColors.OnEmerald,
    primaryContainer = MojamColors.EmeraldSoftBg,
    onPrimaryContainer = MojamColors.EmeraldDeep,
    secondary = MojamColors.GoldPrimary,
    onSecondary = MojamColors.EmeraldDeep,
    secondaryContainer = MojamColors.GoldSoftBg,
    onSecondaryContainer = MojamColors.GoldDark,
    background = MojamColors.ParchmentBg,
    onBackground = MojamColors.InkPrimary,
    surface = MojamColors.IvoryCard,
    onSurface = MojamColors.InkPrimary,
    surfaceVariant = MojamColors.WarmSand,
    onSurfaceVariant = MojamColors.InkSecondary,
    outline = MojamColors.CardBorder
)

val MojamTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun MojamTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MojamColorScheme,
            typography = MojamTypography,
            content = content
        )
    }
}
