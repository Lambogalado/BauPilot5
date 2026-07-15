package ch.baupilot.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BauPilotColors = lightColorScheme(
    primary = Color(0xFF155EEF),
    onPrimary = Color.White,
    secondary = Color(0xFF344054),
    background = Color(0xFFF7F7F9),
    surface = Color.White,
    error = Color(0xFFD92D20)
)

@Composable
fun BauPilotTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BauPilotColors, content = content)
}
