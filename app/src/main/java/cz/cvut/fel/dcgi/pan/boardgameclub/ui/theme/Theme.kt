package cz.cvut.fel.dcgi.pan.boardgameclub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Red = Color(0xFF911D27)
private val Beige = Color(0xFFF2EDE7)
private val Grey = Color(0xFFE5E7EB)
private val Ink = Color(0xFF111827)

private val Scheme = lightColorScheme(
    primary = Red,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD8),
    onPrimaryContainer = Color(0xFF410006),
    secondary = Color(0xFF775654),
    onSecondary = Color.White,
    secondaryContainer = Grey,
    onSecondaryContainer = Ink,
    background = Beige,
    onBackground = Ink,
    surface = Beige,
    onSurface = Ink,
    surfaceVariant = Grey,
    onSurfaceVariant = Color(0xFF4B5563),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF7F3EF),
    surfaceContainerHigh = Color(0xFFEDE7E1),
    surfaceContainerHighest = Grey,
    outline = Color(0xFF9CA3AF),
    outlineVariant = Grey,
)

@Composable
fun ClubTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, content = content)
