package com.nbks.lumimei.ui.theme


import androidx.compose.material3.*
import androidx.compose.runtime.Composable


private val LightColors = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF7C4DFF),
    onPrimary = androidx.compose.ui.graphics.Color.White,
    background = androidx.compose.ui.graphics.Color(0xFFF6F6F9)
)


@Composable
fun LumiMeiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors) { content() }
}