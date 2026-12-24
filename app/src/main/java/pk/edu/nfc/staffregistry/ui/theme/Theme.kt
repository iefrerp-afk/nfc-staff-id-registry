package pk.edu.nfc.staffregistry.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val PrimaryNavy = Color(0xFF1B365D)
val PrimaryNavyDeep = Color(0xFF102542)
val SecondaryTeal = Color(0xFF335C67)
val AccentGold = Color(0xFFE09F3E)

val StatusSyncedGreen = Color(0xFF15803D)
val StatusCriticalRed = Color(0xFFC62828)
val StatusWarningAmber = Color(0xFFB45309)
val StatusFutureBlue = Color(0xFF1D4ED8)
val StatusNeutralSlate = Color(0xFF475569)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E4F5),
    onPrimaryContainer = PrimaryNavyDeep,
    secondary = SecondaryTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7E9ED),
    onSecondaryContainer = Color(0xFF143038),
    tertiary = AccentGold,
    onTertiary = Color(0xFF281A02),
    tertiaryContainer = Color(0xFFFDF1DC),
    onTertiaryContainer = Color(0xFF4A3104),
    error = StatusCriticalRed,
    onError = Color.White,
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEBF0F6),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFD5DFEA)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FB8E8),
    onPrimary = Color(0xFF0B2240),
    primaryContainer = Color(0xFF1B365D),
    onPrimaryContainer = Color(0xFFD9E4F5),
    secondary = Color(0xFF7FC3D1),
    onSecondary = Color(0xFF0B2830),
    secondaryContainer = Color(0xFF21424C),
    onSecondaryContainer = Color(0xFFD7E9ED),
    tertiary = Color(0xFFF2C06B),
    onTertiary = Color(0xFF2E1E03),
    tertiaryContainer = Color(0xFF463310),
    onTertiaryContainer = Color(0xFFFDF1DC),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF0D1520),
    onBackground = Color(0xFFEBF1F8),
    surface = Color(0xFF142030),
    onSurface = Color(0xFFEBF1F8),
    surfaceVariant = Color(0xFF1E2D40),
    onSurfaceVariant = Color(0xFFA0B1C5),
    outline = Color(0xFF2B3D54)
)

val RegistryTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, fontFeatureSettings = "tnum"),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, fontFeatureSettings = "tnum"),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, fontFeatureSettings = "tnum"),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, fontFeatureSettings = "tnum")
)

@Composable
fun StaffRegistryTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = RegistryTypography,
        content = content
    )
}
