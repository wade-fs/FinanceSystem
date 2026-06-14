// ui/theme/Theme.kt
package com.wade.fs.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary         = Color(0xFF82B1FF),
    secondary       = Color(0xFF80CBC4),
    background      = Color(0xFF0D1117),
    surface         = Color(0xFF161B22),
    onBackground    = Color(0xFFE6EDF3),
    onSurface       = Color(0xFFE6EDF3),
)

@Composable
fun FsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
