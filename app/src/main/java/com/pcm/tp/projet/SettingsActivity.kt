package com.pcm.tp.projet

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.pcm.tp.projet.ui.theme.ProjetTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ProjetTheme {
                init(this)
            }
        }
    }
}

@Composable
fun init(context : Context) {
    var backgroundColor by remember { mutableStateOf(Color.White) }
    var fontSize by remember { mutableStateOf(16f) }

    val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    backgroundColor = Color(preferences.getInt("backgroundColor", Color.White.toArgb()))
    fontSize = preferences.getFloat("fontSize", 16f)

    SettingsScreen(
        backgroundColor = backgroundColor,
        onBackgroundColorChange = {
            backgroundColor = it
            preferences.edit().putInt("backgroundColor", it.toArgb()).apply()
        },
        fontSize = fontSize,
        onFontSizeChange = {
            fontSize = it
            preferences.edit().putFloat("fontSize", it).apply()
        },
        onBackClick = { (context as ComponentActivity).finish() }
    )
}

@Composable
fun SettingsScreen(
    backgroundColor: Color,
    onBackgroundColorChange: (Color) -> Unit,
    fontSize: Float,
    onFontSizeChange: (Float) -> Unit,
    onBackClick: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Paramètres", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(16.dp))

        Text("Couleur de fond")
        Row {
            ColorPicker(
                selectedColor = backgroundColor,
                onColorSelected = onBackgroundColorChange
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Taille de la police")
        Slider(
            value = fontSize,
            onValueChange = onFontSizeChange,
            valueRange = 12f..30f,
            steps = 10
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = onBackClick) {
            Text("Valider et retourner à l'accueil")
        }
    }
}

@Composable
fun ColorPicker(selectedColor: Color, onColorSelected: (Color) -> Unit) {
    val colors = listOf(Color.Transparent, Color.Gray, Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Cyan, Color.Magenta)
    Row {
        colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .padding(4.dp)
                    .background(color)
                    .border(
                        width = if (color == selectedColor) 3.dp else 1.dp,
                        color = if (color == selectedColor) Color.Black else Color.Gray
                    )
                    .clickable { onColorSelected(color) }
            ) {}
        }
    }
}