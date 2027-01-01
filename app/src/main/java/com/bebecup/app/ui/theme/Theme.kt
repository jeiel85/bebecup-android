package com.bebecup.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** 설정 > 화면 테마. Light is the default: a dark system theme no longer turns BebeCup dark by itself. */
enum class ThemeMode(val storageKey: String, val label: String) {
    LIGHT("light", "밝게"),
    DARK("dark", "어둡게"),
    SYSTEM("system", "휴대폰 설정 따르기");

    companion object {
        val DEFAULT = LIGHT
        fun fromStorageKey(key: String?): ThemeMode = entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

/** 낮의 볕(false)인지 밤의 수유등(true)인지. 이불·사진·판이 모두 이것을 본다. */
val LocalNight = staticCompositionLocalOf { false }

private val Night = darkColorScheme(
    primary = CoralLamp, onPrimary = Dark, primaryContainer = CoralDim, onPrimaryContainer = Cream,
    secondary = PeaLamp, onSecondary = Dark, secondaryContainer = PeaDim, onSecondaryContainer = Cream,
    tertiary = MustardLamp, onTertiary = Dark, tertiaryContainer = MustardDim, onTertiaryContainer = Cream,
    background = Dark, onBackground = Cream, surface = GauzeDim, onSurface = Cream, surfaceVariant = GauzeDimmer, onSurfaceVariant = CreamSoft, surfaceTint = CoralLamp,
    surfaceContainerLowest = Dark, surfaceContainerLow = GauzeDimmer, surfaceContainer = GauzeDim, surfaceContainerHigh = GauzeDim, surfaceContainerHighest = GauzeDimmer,
    outline = HemDim, outlineVariant = HemDim,
)

private val Day = lightColorScheme(
    primary = Coral, onPrimary = Gauze, primaryContainer = CoralPale, onPrimaryContainer = Ink,
    secondary = Pea, onSecondary = Gauze, secondaryContainer = PeaPale, onSecondaryContainer = Ink,
    tertiary = Mustard, onTertiary = Ink, tertiaryContainer = MustardPale, onTertiaryContainer = Ink,
    background = PeaPale, onBackground = Ink, surface = Gauze, onSurface = Ink, surfaceVariant = GauzeShade, onSurfaceVariant = InkSoft, surfaceTint = Coral,
    surfaceContainerLowest = Gauze, surfaceContainerLow = Gauze, surfaceContainer = Gauze, surfaceContainerHigh = Gauze, surfaceContainerHighest = GauzeShade,
    outline = Hem, outlineVariant = Hem,
)

private val Soft = Shapes(extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(30.dp))

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalNight provides darkTheme) {
        MaterialTheme(colorScheme = if (darkTheme) Night else Day, typography = Typography, shapes = Soft, content = content)
    }
}
