package vn.io.zy.svmail.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PrimaryBlue = Color(0xFF1D4ED8)
val PrimaryContainer = Color(0xFFDBEAFE)
val OnPrimaryContainer = Color(0xFF1E3A8A)
val SuccessGreen = Color(0xFF059669)
val SuccessBg = Color(0xFFECFDF5)
val ErrorRed = Color(0xFFDC2626)
val ErrorBg = Color(0xFFFEF2F2)
val SurfaceGray = Color(0xFFF3F4F6)
val CardBorder = Color(0xFFE5E7EB)
val TextPrimary = Color(0xFF111827)
val TextSecondary = Color(0xFF6B7280)

private val LightColors = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = SuccessGreen,
    onSecondary = Color.White,
    background = SurfaceGray,
    onBackground = TextPrimary,
    surface = Color.White,
    onSurface = TextPrimary,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun SvMailTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
