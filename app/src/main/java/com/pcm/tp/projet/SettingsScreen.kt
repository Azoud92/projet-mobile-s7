package com.pcm.tp.projet

import AppPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(preferences: AppPreferences) {
    SettingsScreen(
        primaryColor = preferences.primaryColor,
        onPrimaryColorChange = { preferences.updatePrimaryColor(it) },
        secondaryColor = preferences.secondaryColor,
        onSecondaryColorChange = { preferences.updateSecondaryColor(it) },
        backgroundColor = preferences.primaryColor
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    primaryColor: Color,
    onPrimaryColorChange: (Color) -> Unit,
    secondaryColor: Color,
    onSecondaryColorChange: (Color) -> Unit,
    backgroundColor: Color
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paramètres", color = primaryColor) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = secondaryColor,
                    titleContentColor = primaryColor
                )
            )
        },
        content = { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .padding(padding)
                    .padding(16.dp)
            ) {
                // Choix de la couleur principale
                Text(
                    "Couleur principale",
                    color = secondaryColor,
                    style = MaterialTheme.typography.bodyLarge
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    ColorPicker(
                        selectedColor = primaryColor,
                        onColorSelected = onPrimaryColorChange,
                        otherColor = secondaryColor,
                        isPrimary = true
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Choix de la couleur secondaire
                Text(
                    "Couleur secondaire",
                    color = secondaryColor,
                    style = MaterialTheme.typography.bodyLarge
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    ColorPicker(
                        selectedColor = secondaryColor,
                        onColorSelected = onSecondaryColorChange,
                        otherColor = primaryColor,
                        isPrimary = false
                    )
                }
            }
        }
    )
}

@Composable
fun ColorPicker(selectedColor: Color, onColorSelected: (Color) -> Unit, otherColor: Color, isPrimary: Boolean) {
    val colors: List<Color> = if (isPrimary) {
        listOf(Color.White, Color.Red, Color.Blue, Color.DarkGray, Color.LightGray)
    } else {
        listOf(Color.White, Color.Green, Color.Red, Color.Blue, Color.Cyan, Color.Magenta, Color.DarkGray, Color.LightGray)
    }

    Row {
        colors.forEach { color ->
            val isDisabled = color == otherColor
            Box(
                modifier = Modifier
                    .size(if (isPrimary) 55.dp else 45.dp)
                    .padding(4.dp)
                    .background(color)
                    .border(
                        width = if (color == selectedColor) 3.dp else 1.dp,
                        color = if (color == selectedColor) Color.Black else Color.Gray
                    )
                    .clickable(enabled = !isDisabled) { onColorSelected(color) }
            ) {}
        }
    }
}