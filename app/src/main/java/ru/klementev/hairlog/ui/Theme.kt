package ru.klementev.hairlog.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.klementev.hairlog.data.AppSettings

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB6F2E8),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFFB45309),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFDE7C8),
    onSecondaryContainer = Color(0xFF3A1E00),
    tertiary = Color(0xFF0E9F8A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9F7EA),
    onTertiaryContainer = Color(0xFF00332B),
    background = Color(0xFFF4FAF8),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFE0EDEA),
    onSurfaceVariant = Color(0xFF475853),
    outline = Color(0xFF7C8F8A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7DE0D4),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF00504A),
    onPrimaryContainer = Color(0xFFB6F2E8),
    secondary = Color(0xFFF5C077),
    onSecondary = Color(0xFF442A00),
    secondaryContainer = Color(0xFF603F00),
    onSecondaryContainer = Color(0xFFFDE7C8),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF00332B),
    tertiaryContainer = Color(0xFF134E4A),
    onTertiaryContainer = Color(0xFFC9F7EA),
    background = Color(0xFF0C1513),
    onBackground = Color(0xFFE2EBE8),
    surface = Color(0xFF131D1B),
    onSurface = Color(0xFFE2EBE8),
    surfaceVariant = Color(0xFF3D4A47),
    onSurfaceVariant = Color(0xFFBDCAC6),
    outline = Color(0xFF879792)
)

private val MintCardLight = listOf(Color(0xFFC9F7EA), Color(0xFF7FE8D2))
private val MintCardDark = listOf(Color(0xFF0D3B35), Color(0xFF1D6A5F))

@Composable
fun isAppInDarkTheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun mintCardGradient(): List<Color> =
    if (isAppInDarkTheme()) MintCardDark else MintCardLight

@Composable
fun onMintCard(): Color =
    if (isAppInDarkTheme()) Color(0xFFE4FFF8) else Color(0xFF07332C)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun HairLogTheme(
    themeMode: String = AppSettings.THEME_SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        AppSettings.THEME_LIGHT -> false
        AppSettings.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
