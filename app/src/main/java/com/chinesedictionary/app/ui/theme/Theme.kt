package com.chinesedictionary.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class DictionaryColors(
    val traditionalText: Color,
    val simplifiedText: Color,
    val simplifiedContainer: Color,
    val cantoneseContainer: Color,
    val cantoneseOnContainer: Color,
    val mandarinContainer: Color,
    val mandarinOnContainer: Color,
    val favoriteActive: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val highlightBackground: Color,
    val highlightText: Color,
)

private val LightDictionaryColors = DictionaryColors(
    traditionalText = Color(0xFF14284B),
    simplifiedText = Color(0xFFB42318),
    simplifiedContainer = Color(0xFFFEF3F2),
    cantoneseContainer = Color(0xFFE6F4F1),
    cantoneseOnContainer = Color(0xFF0F6B5F),
    mandarinContainer = Color(0xFFEBF1FD),
    mandarinOnContainer = Color(0xFF1D4ED8),
    favoriteActive = Color(0xFFD92D20),
    cardBackground = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE7E5E0),
    highlightBackground = Color(0xFFFEF08A),
    highlightText = Color(0xFF111827),
)

private val DarkDictionaryColors = DictionaryColors(
    traditionalText = Color(0xFFEAF2FF),
    simplifiedText = Color(0xFFFCA5A5),
    simplifiedContainer = Color(0xFF331819),
    cantoneseContainer = Color(0xFF102C29),
    cantoneseOnContainer = Color(0xFF5EEAD4),
    mandarinContainer = Color(0xFF172542),
    mandarinOnContainer = Color(0xFF93C5FD),
    favoriteActive = Color(0xFFF97066),
    cardBackground = Color(0xFF161B22),
    cardBorder = Color(0xFF28303D),
    highlightBackground = Color(0xFF854D0E),
    highlightText = Color(0xFFFFFFFF),
)

val LocalDictionaryColors = staticCompositionLocalOf { LightDictionaryColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1E3A5F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7F7),
    onPrimaryContainer = Color(0xFF0D1E36),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF083B37),
    tertiary = Color(0xFFC83E3B),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F6F3),
    onBackground = Color(0xFF141619),
    surface = Color(0xFFF6F6F3),
    onSurface = Color(0xFF141619),
    surfaceVariant = Color(0xFFECEAE4),
    onSurfaceVariant = Color(0xFF59606D),
    outline = Color(0xFFD4D2CA),
    outlineVariant = Color(0xFFE7E5E0),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0A1D37),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFCA5A5),
    onTertiary = Color(0xFF450A0A),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFF0F3F6),
    surface = Color(0xFF0E1116),
    onSurface = Color(0xFFF0F3F6),
    surfaceVariant = Color(0xFF1C222B),
    onSurfaceVariant = Color(0xFF9AA4B2),
    outline = Color(0xFF333C4A),
    outlineVariant = Color(0xFF242B35),
)

@Composable
fun ChineseDictionaryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val dictionaryColors = if (darkTheme) DarkDictionaryColors else LightDictionaryColors

    CompositionLocalProvider(LocalDictionaryColors provides dictionaryColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DictionaryTypography,
            content = content,
        )
    }
}
