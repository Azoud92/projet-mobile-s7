package com.pcm.tp.projet

import AppPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(preferences: AppPreferences) {
    SettingsScreen(
        primaryColor = preferences.primaryColor,
        onPrimaryColorChange = { preferences.updatePrimaryColor(it) },
        secondaryColor = preferences.secondaryColor,
        onSecondaryColorChange = { preferences.updateSecondaryColor(it) },
        notificationsEnabled = preferences.notificationsEnabled,
        onNotificationsToggle = { preferences.updateNotificationsEnabled(it) },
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
    notificationsEnabled: Boolean,
    onNotificationsToggle: (Boolean) -> Unit,
    backgroundColor: Color
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Paramètres",
                        color = primaryColor,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = secondaryColor
                )
            )
        },
        content = { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Couleur principale
                SettingCard(title = "Couleur principale") {
                    ColorPickerGrid(
                        selectedColor = primaryColor,
                        onColorSelected = onPrimaryColorChange,
                        colors = listOf(Color.White, Color.LightGray)
                    )
                }

                // Couleur secondaire
                SettingCard(title = "Couleur secondaire") {
                    ColorPickerGrid(
                        selectedColor = secondaryColor,
                        onColorSelected = onSecondaryColorChange,
                        colors = listOf(Color.Magenta, Color.Black, Color.Blue, Color.Red, Color.Green)
                    )
                }

                // Notifications
                SettingCard(title = "Notifications") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Activer les notifications",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = secondaryColor,
                                uncheckedThumbColor = primaryColor
                            )
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun SettingCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier
            .fillMaxWidth(),
        elevation = CardDefaults.cardElevation(6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = secondaryColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Start,
                color = primaryColor
            )
            content()
        }
    }
}

@Composable
fun ColorPickerGrid(selectedColor: Color, onColorSelected: (Color) -> Unit, colors: List<Color>) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            colors.forEach { color ->
                val isSelected = selectedColor == color
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(color, shape = CircleShape)
                        .border(
                            width = if (isSelected) 4.dp else 2.dp,
                            color = primaryColor,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(color) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Text(
                            text = "✓",
                            color = if (color == Color.White) Color.Black else Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}
