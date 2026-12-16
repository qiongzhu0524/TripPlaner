package tripplaner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val appColors = lightColorScheme(
    primary = Color(0xFF155D50),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEEE7),
    onPrimaryContainer = Color(0xFF15493E),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF3F6F5),
    onSurface = Color(0xFF182322),
    onSurfaceVariant = Color(0xFF52625F),
    outlineVariant = Color(0xFFDCE5E1),
    error = Color(0xFF9C333C),
)

private fun systemText(size: Int, height: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = FontFamily.Default,
    fontSize = size.sp,
    lineHeight = height.sp,
    fontWeight = weight,
    letterSpacing = 0.sp,
)

private val appTypography = Typography(
    headlineMedium = systemText(28, 38, FontWeight.SemiBold),
    headlineSmall = systemText(24, 34, FontWeight.SemiBold),
    titleLarge = systemText(22, 30, FontWeight.SemiBold),
    titleMedium = systemText(16, 24, FontWeight.Medium),
    bodyLarge = systemText(16, 26),
    bodyMedium = systemText(14, 22),
    bodySmall = systemText(12, 18),
    labelLarge = systemText(14, 20, FontWeight.Medium),
    labelMedium = systemText(13, 18, FontWeight.Medium),
    labelSmall = systemText(12, 18),
)

@Composable
internal fun TripPlanerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = appColors, typography = appTypography, content = content)
}
