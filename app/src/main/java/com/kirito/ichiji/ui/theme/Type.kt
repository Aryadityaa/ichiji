package com.kirito.ichiji.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.sp
import com.kirito.ichiji.R

private val JapaneseFont = FontFamily(Font(R.font.noto_sans_jp_regular))
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Nunito = FontFamily(
    *listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.Bold, FontWeight.ExtraBold).map { weight ->
        Font(R.font.nunito, weight = weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }.toTypedArray()
)

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Nunito, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = true)
)

@Composable
internal fun kanjiTypography(large: Boolean): TextStyle =
    MaterialTheme.typography.headlineLarge.copy(
        fontFamily = JapaneseFont, fontWeight = FontWeight.Normal,
        fontSize = if (large) 92.sp else 32.sp, lineHeight = if (large) 112.sp else 42.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        localeList = LocaleList("ja-JP")
    )

internal val Typography = Typography(
    displayLarge = type(48, 58, FontWeight.ExtraBold),
    displayMedium = type(40, 50, FontWeight.ExtraBold),
    displaySmall = type(36, 46, FontWeight.ExtraBold),
    headlineLarge = type(32, 42, FontWeight.ExtraBold),
    headlineMedium = type(28, 36, FontWeight.ExtraBold),
    headlineSmall = type(24, 32, FontWeight.Bold),
    titleLarge = type(22, 30, FontWeight.Bold),
    titleMedium = type(18, 26, FontWeight.Bold),
    titleSmall = type(16, 24, FontWeight.Bold),
    bodyLarge = type(16, 24),
    bodyMedium = type(16, 24),
    bodySmall = type(16, 24),
    labelLarge = type(14, 20, FontWeight.Bold),
    labelMedium = type(13, 19, FontWeight.Medium),
    labelSmall = type(12, 17, FontWeight.Medium)
)
