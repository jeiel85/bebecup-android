package com.bebecup.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bebecup.app.R

/** 본문과 제목 (SUITE, OFL) */
val Suite = FontFamily(Font(R.font.suite_medium, FontWeight.Medium), Font(R.font.suite_bold, FontWeight.Bold), Font(R.font.suite_extrabold, FontWeight.ExtraBold))

/** 사진에 손으로 적은 글씨 (Gaegu, OFL). 날짜와 나이에만 쓴다. */
val Pen = FontFamily(Font(R.font.gaegu_bold, FontWeight.Bold))

/** 한글 낱말 가운데에서 줄을 바꾸지 않는다(Android 13부터). */
private val BODY = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase)

private fun style(size: TextUnit, line: TextUnit, weight: FontWeight, tight: Float = -0.01f, breaks: LineBreak = BODY) =
    TextStyle(fontFamily = Suite, fontWeight = weight, fontSize = size, lineHeight = line, letterSpacing = tight.em, lineBreak = breaks, platformStyle = PlatformTextStyle(includeFontPadding = false))

val Typography = Typography(
    displayLarge = style(44.sp, 52.sp, FontWeight.ExtraBold, -0.03f, LineBreak.Heading),
    displayMedium = style(36.sp, 44.sp, FontWeight.ExtraBold, -0.03f, LineBreak.Heading),
    displaySmall = style(31.sp, 39.sp, FontWeight.ExtraBold, -0.025f, LineBreak.Heading),
    headlineLarge = style(28.sp, 36.sp, FontWeight.ExtraBold, -0.025f, LineBreak.Heading),
    headlineMedium = style(24.sp, 32.sp, FontWeight.ExtraBold, -0.02f, LineBreak.Heading),
    headlineSmall = style(21.sp, 28.sp, FontWeight.ExtraBold, -0.02f, LineBreak.Heading),
    titleLarge = style(19.sp, 26.sp, FontWeight.ExtraBold, -0.015f, LineBreak.Heading),
    titleMedium = style(17.sp, 24.sp, FontWeight.Bold, -0.01f, LineBreak.Heading),
    titleSmall = style(15.sp, 21.sp, FontWeight.Bold),
    bodyLarge = style(16.sp, 25.sp, FontWeight.Medium),
    bodyMedium = style(15.sp, 23.sp, FontWeight.Medium),
    bodySmall = style(13.sp, 19.sp, FontWeight.Medium),
    labelLarge = style(16.sp, 21.sp, FontWeight.Bold),
    labelMedium = style(14.sp, 19.sp, FontWeight.Bold),
    labelSmall = style(12.sp, 16.sp, FontWeight.Bold),
)
