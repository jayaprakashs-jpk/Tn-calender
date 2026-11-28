package com.tamilnaatkaatti.pro.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tamilnaatkaatti.pro.data.prefs.ThemeChoice

/** Colours for the traditional daily sheet card, separate from Material roles. */
@Immutable
data class SheetPalette(
    val header: Color,
    val onHeader: Color,
    val accent: Color,
    val paper: Color,
    val ink: Color,
    val mutedInk: Color,
    val holiday: Color,
    val good: Color,
    val bad: Color,
    val border: Color,
)

val LocalSheetPalette = staticCompositionLocalOf { redGoldSheet }

private val redGoldSheet = SheetPalette(
    header = Color(0xFF8B1A1A), onHeader = Color(0xFFFFF8EC), accent = Color(0xFFF2C14E),
    paper = Color(0xFFFFF8EC), ink = Color(0xFF2B1B12), mutedInk = Color(0xFF6D5646),
    holiday = Color(0xFFC0392B), good = Color(0xFF1E7B34), bad = Color(0xFFB3261E), border = Color(0xFFD9A441),
)

private val saffronSheet = SheetPalette(
    header = Color(0xFFE0661B), onHeader = Color(0xFFFFFBF5), accent = Color(0xFF7A2E0E),
    paper = Color(0xFFFFF4E6), ink = Color(0xFF33200F), mutedInk = Color(0xFF75553A),
    holiday = Color(0xFFB71C1C), good = Color(0xFF2E7D32), bad = Color(0xFFB3261E), border = Color(0xFFF0A060),
)

private val darkSheet = SheetPalette(
    header = Color(0xFF3A1414), onHeader = Color(0xFFFFE9C7), accent = Color(0xFFE7B84A),
    paper = Color(0xFF1E1A17), ink = Color(0xFFF1E6D8), mutedInk = Color(0xFFB9A894),
    holiday = Color(0xFFFF8A80), good = Color(0xFF81C995), bad = Color(0xFFFF8A80), border = Color(0xFF6E5422),
)

private val greenSheet = SheetPalette(
    header = Color(0xFF1B5E3A), onHeader = Color(0xFFF3FFF7), accent = Color(0xFFE5C158),
    paper = Color(0xFFF6FBF7), ink = Color(0xFF14261B), mutedInk = Color(0xFF4F6657),
    holiday = Color(0xFFC62828), good = Color(0xFF1B5E3A), bad = Color(0xFFB3261E), border = Color(0xFF9CC9AE),
)

private val redGoldScheme = lightColorScheme(
    primary = Color(0xFF8B1A1A), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD4), onPrimaryContainer = Color(0xFF410001),
    secondary = Color(0xFF9A6B00), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE08F), onSecondaryContainer = Color(0xFF2F2000),
    background = Color(0xFFFFF8EC), onBackground = Color(0xFF2B1B12),
    surface = Color(0xFFFFF8EC), onSurface = Color(0xFF2B1B12),
    surfaceVariant = Color(0xFFF5E3CF), onSurfaceVariant = Color(0xFF52443A),
)

private val saffronScheme = lightColorScheme(
    primary = Color(0xFFC4500E), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBC9), onPrimaryContainer = Color(0xFF351000),
    secondary = Color(0xFF7A2E0E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDBCE), onSecondaryContainer = Color(0xFF2F1000),
    background = Color(0xFFFFF4E6), onBackground = Color(0xFF33200F),
    surface = Color(0xFFFFF4E6), onSurface = Color(0xFF33200F),
    surfaceVariant = Color(0xFFF7DFC8), onSurfaceVariant = Color(0xFF54443A),
)

private val darkScheme = darkColorScheme(
    primary = Color(0xFFFFB4A8), onPrimary = Color(0xFF5F1410),
    primaryContainer = Color(0xFF7E2A22), onPrimaryContainer = Color(0xFFFFDAD4),
    secondary = Color(0xFFE7B84A), onSecondary = Color(0xFF3F2E00),
    secondaryContainer = Color(0xFF5B4300), onSecondaryContainer = Color(0xFFFFDF9A),
    background = Color(0xFF14110F), onBackground = Color(0xFFF1E6D8),
    surface = Color(0xFF14110F), onSurface = Color(0xFFF1E6D8),
    surfaceVariant = Color(0xFF2C2622), onSurfaceVariant = Color(0xFFD7C3B2),
)

private val greenScheme = lightColorScheme(
    primary = Color(0xFF1B5E3A), onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F0CB), onPrimaryContainer = Color(0xFF00210F),
    secondary = Color(0xFF7D6A1E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E7A0), onSecondaryContainer = Color(0xFF261F00),
    background = Color(0xFFF6FBF7), onBackground = Color(0xFF14261B),
    surface = Color(0xFFF6FBF7), onSurface = Color(0xFF14261B),
    surfaceVariant = Color(0xFFDCE8DF), onSurfaceVariant = Color(0xFF404943),
)

fun ThemeChoice.colorScheme(): ColorScheme = when (this) {
    ThemeChoice.TRADITIONAL_RED_GOLD -> redGoldScheme
    ThemeChoice.TEMPLE_SAFFRON -> saffronScheme
    ThemeChoice.DARK -> darkScheme
    ThemeChoice.CLEAN_GREEN -> greenScheme
}

fun ThemeChoice.sheetPalette(): SheetPalette = when (this) {
    ThemeChoice.TRADITIONAL_RED_GOLD -> redGoldSheet
    ThemeChoice.TEMPLE_SAFFRON -> saffronSheet
    ThemeChoice.DARK -> darkSheet
    ThemeChoice.CLEAN_GREEN -> greenSheet
}

val ThemeChoice.isDark: Boolean get() = this == ThemeChoice.DARK

private val baseTypography = Typography()

/** Slightly larger body text: Tamil script reads better with more height. */
private val appTypography = baseTypography.copy(
    bodyLarge = baseTypography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp),
    bodyMedium = baseTypography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
    titleMedium = baseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun TamilNaatkaattiTheme(choice: ThemeChoice, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSheetPalette provides choice.sheetPalette()) {
        MaterialTheme(colorScheme = choice.colorScheme(), typography = appTypography, content = content)
    }
}

val bigDateStyle = TextStyle(fontSize = 96.sp, fontWeight = FontWeight.Black, lineHeight = 100.sp)
