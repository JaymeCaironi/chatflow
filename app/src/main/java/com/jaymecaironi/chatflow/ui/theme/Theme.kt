package com.jaymecaironi.chatflow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B5FFF),
    primaryContainer = Color(0xFFD8E4FF),
    surfaceVariant = Color(0xFFF0F1F5),
)

@Composable
fun ChatFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
