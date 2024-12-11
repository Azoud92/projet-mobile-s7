package com.pcm.tp.projet.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class CustomColors(
    val primary: Color,
    val secondary: Color
)

val LocalCustomColors = staticCompositionLocalOf {
    CustomColors(
        primary = Color.Black,
        secondary = Color.Gray
    )
}

@Composable
fun ProjetTheme(
    primaryColor: Color,
    secondaryColor: Color,
    content: @Composable () -> Unit
) {
    val colors = CustomColors(
        primary = primaryColor,
        secondary = secondaryColor
    )

    CompositionLocalProvider(LocalCustomColors provides colors) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = colors.primary,
                secondary = colors.secondary
            ),
            content = content
        )
    }
}
