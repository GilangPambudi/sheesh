package dev.pambudi.sheesh.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pambudi.sheesh.data.AppPalette
import dev.pambudi.sheesh.data.AppThemeMode

private val NavyLightColors = lightColorScheme(
    primary = Color(0xFF1C3368),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E3FF),
    onPrimaryContainer = Color(0xFF11234E),
    secondary = Color(0xFF3E5689),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3ECFF),
    onSecondaryContainer = Color(0xFF192B52),
    tertiary = Color(0xFF0F9D68),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFF7E5),
    onTertiaryContainer = Color(0xFF053823),
    background = Color(0xFFF5F7FC),
    onBackground = Color(0xFF131C31),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF131C31),
    surfaceVariant = Color(0xFFE5ECF8),
    onSurfaceVariant = Color(0xFF51607E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F4FC),
    surfaceContainer = Color(0xFFEAEFF8),
    surfaceContainerHigh = Color(0xFFE1E8F5),
    surfaceContainerHighest = Color(0xFFD7E0F0),
    outline = Color(0xFF7B89A6),
    outlineVariant = Color(0xFFCBD5E8),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
)

private val NavyDarkColors = darkColorScheme(
    primary = Color(0xFFADC6FF),
    onPrimary = Color(0xFF0D2250),
    primaryContainer = Color(0xFF263F78),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFFB5C7EE),
    onSecondary = Color(0xFF1D3056),
    secondaryContainer = Color(0xFF24355B),
    onSecondaryContainer = Color(0xFFDCE6FF),
    tertiary = Color(0xFF43DB9A),
    onTertiary = Color(0xFF003823),
    tertiaryContainer = Color(0xFF0B5136),
    onTertiaryContainer = Color(0xFFB8F8D8),
    background = Color(0xFF0E1320),
    onBackground = Color(0xFFEEF3FF),
    surface = Color(0xFF171F33),
    onSurface = Color(0xFFEEF3FF),
    surfaceVariant = Color(0xFF23304C),
    onSurfaceVariant = Color(0xFF9AA9C9),
    surfaceContainerLowest = Color(0xFF0B101C),
    surfaceContainerLow = Color(0xFF141C2E),
    surfaceContainer = Color(0xFF1C263E),
    surfaceContainerHigh = Color(0xFF24314F),
    surfaceContainerHighest = Color(0xFF2D3C5E),
    outline = Color(0xFF6B7B9E),
    outlineVariant = Color(0xFF2D3C5E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val ExpressiveTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
    ),
    labelMedium = TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
    ),
    labelSmall = TextStyle(
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.SemiBold,
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SheeshTheme(
    palette: AppPalette,
    themeMode: AppThemeMode,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val useDynamic = palette == AppPalette.WALLPAPER && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamic && darkTheme -> dynamicDarkColorScheme(context)
        useDynamic && !darkTheme -> dynamicLightColorScheme(context)
        darkTheme -> NavyDarkColors
        else -> NavyLightColors
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ExpressiveShapes,
        typography = ExpressiveTypography,
        content = content,
    )
}
