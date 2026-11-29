package com.cronache.sigillo

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val chewYellow = Color(0xFFF2C200)
val bloodRed = Color(0xFFD0252D)
val darkBackground = Color(0xFF14110A)
val cardBrown = Color(0xFF241E10)
val parchment = Color(0xFFF5EFD8)

@Composable
fun SigilloTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = chewYellow,
            onPrimary = Color.Black,
            background = darkBackground,
            onBackground = parchment,
            surface = cardBrown,
            onSurface = parchment,
            error = bloodRed
        ),
        content = content
    )
}
