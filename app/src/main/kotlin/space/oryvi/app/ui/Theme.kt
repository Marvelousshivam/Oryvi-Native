package space.oryvi.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import space.oryvi.app.R
import space.oryvi.app.ink
import space.oryvi.core.Phase

private val Poppins = FontFamily(
    Font(R.font.poppins_light, FontWeight.Light),
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
)

private fun style(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontFamily = Poppins, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val type = Typography(
    displayMedium = style(48, 54, FontWeight.Light),
    headlineMedium = style(28, 36, FontWeight.Light),
    titleLarge = style(20, 28, FontWeight.Medium),
    titleMedium = style(16, 24, FontWeight.Medium),
    bodyLarge = style(16, 25, FontWeight.Normal),
    bodyMedium = style(14, 22, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.Medium),
    labelMedium = style(12, 16, FontWeight.Medium),
    // Used inside Material's own dialogs, sheets and fields.
    headlineSmall = style(22, 30, FontWeight.Normal),
    titleSmall = style(14, 20, FontWeight.Medium),
    bodySmall = style(13, 19, FontWeight.Normal),
    labelSmall = style(11, 16, FontWeight.Medium),
)

private val Night = darkColorScheme(
    primary = Color(0xFFF7A1B5), onPrimary = Color(0xFF3A1030),
    background = Color(0xFF1B1230), onBackground = Color(0xFFF3ECF8),
    surface = Color(0xFF1B1230), onSurface = Color(0xFFF3ECF8),
    surfaceVariant = Color(0xFF2D2148), onSurfaceVariant = Color(0xFFBFB2D0),
    surfaceContainerLow = Color(0xFF241A3C), surfaceContainer = Color(0xFF241A3C), surfaceContainerHigh = Color(0xFF2D2148),
    surfaceContainerHighest = Color(0xFF2D2148),
    secondaryContainer = Color(0xFF44305F), onSecondaryContainer = Color(0xFFF3ECF8),
    // Material's clock would use its own purple and pink.
    primaryContainer = Color(0xFF44305F), onPrimaryContainer = Color(0xFFF3ECF8), tertiaryContainer = Color(0xFF44305F), onTertiaryContainer = Color(0xFFF3ECF8),
    outline = Color(0xFF7A6B92), outlineVariant = Color(0xFF41335C), error = Color(0xFFFFB3AE),
)
private val Day = lightColorScheme(
    primary = Color(0xFF9A3568), onPrimary = Color.White,
    background = Color(0xFFF3EEF8), onBackground = Color(0xFF2A1636),
    surface = Color(0xFFF3EEF8), onSurface = Color(0xFF2A1636),
    surfaceVariant = Color(0xFFE5DBEF), onSurfaceVariant = Color(0xFF655574),
    surfaceContainerLow = Color(0xFFFBF8FD), surfaceContainer = Color(0xFFFBF8FD), surfaceContainerHigh = Color(0xFFFBF8FD),
    surfaceContainerHighest = Color(0xFFE5DBEF),
    secondaryContainer = Color(0xFFE6D0E6), onSecondaryContainer = Color(0xFF2A1636),
    primaryContainer = Color(0xFFE6D0E6), onPrimaryContainer = Color(0xFF2A1636), tertiaryContainer = Color(0xFFE6D0E6), onTertiaryContainer = Color(0xFF2A1636),
    outline = Color(0xFF8C7C9B), outlineVariant = Color(0xFFD3C6DF), error = Color(0xFFAB2D38),
)

@Composable
fun OryviTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Night else Day, typography = type, content = content)

val Phase.color: Color get() = Color(ink)
