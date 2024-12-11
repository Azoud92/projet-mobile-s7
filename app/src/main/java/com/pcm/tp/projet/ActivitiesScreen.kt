package com.pcm.tp.projet

import AppPreferences
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Écran de la gestion des activités : affichage du calendrier et des événements, module d'ajout et de configuration.
 */
@Composable
fun ActivitiesScreen(preferences: AppPreferences) {
    ActivitiesScreen(
        primaryColor = preferences.primaryColor,
        secondaryColor = preferences.secondaryColor
    )
}

@Composable
fun ActivitiesScreen(
    primaryColor: Color,
    secondaryColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(secondaryColor)
    ) {
        CalendarBar(
            primaryColor = primaryColor,
            secondaryColor = secondaryColor
        )
    }
}

/**
 * Barre de navigation du calendrier.
 */
@Composable
fun CalendarBar(primaryColor: Color, secondaryColor: Color) {
    val days = listOf("L", "M", "M", "J", "V", "S", "D")
    val currentDate = LocalDate.now()
    var weekStart by remember { mutableStateOf(currentDate.with(DayOfWeek.MONDAY)) }
    var selectedDate by remember { mutableStateOf(currentDate) }
    val dateFormatter = DateTimeFormatter.ofPattern("d")

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(primaryColor)) {
        // Barre du haut pour naviguer entre les semaines
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .background(secondaryColor),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                weekStart = weekStart.minusWeeks(1)
                selectedDate = selectedDate.minusWeeks(1)
            }) {
                Text("Semaine précédente", maxLines = 1, style = MaterialTheme.typography.bodySmall, color = primaryColor)
            }

            TextButton(onClick = {
                weekStart = currentDate.with(DayOfWeek.MONDAY)
                selectedDate = currentDate
            }) {
                Text("Aujourd'hui", maxLines = 1, style = MaterialTheme.typography.bodySmall, color = primaryColor)
            }

            TextButton(onClick = {
                weekStart = weekStart.plusWeeks(1)
                selectedDate = selectedDate.plusWeeks(1)
            }) {
                Text("Semaine suivante", maxLines = 1, style = MaterialTheme.typography.bodySmall, color = primaryColor)
            }
        }

        // Semaine courante + bouton d'ajout d'événement
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Semaine du ${weekStart.format(DateTimeFormatter.ofPattern("d MMM"))}",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = secondaryColor
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Ligne des jours de la semaine
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            daysOfWeek(weekStart).forEachIndexed { index, date ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(8.dp)
                        .clickable { selectedDate = date }
                ) {
                    Text(
                        text = days[index],
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryColor
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Affichage des numéros de jours avec la sélection
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = when {
                                    date == selectedDate && date == currentDate -> if (primaryColor != Color.Red) Color.Red else Color.White
                                    date == selectedDate -> secondaryColor
                                    else -> Color.Transparent
                                },
                                shape = CircleShape
                            )
                    ) {
                        Text(
                            text = date.format(dateFormatter),
                            color = when {
                                date == selectedDate && date == currentDate -> primaryColor
                                date == selectedDate -> primaryColor
                                else -> secondaryColor
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            FloatingActionButton(
                onClick = {
                    val intent = Intent(context, AddEventActivity::class.java)
                    intent.putExtra("selectedDate", selectedDate.atStartOfDay().toEpochSecond(ZoneOffset.UTC) * 1000)
                    intent.putExtra("primaryColor", primaryColor.toArgb())
                    intent.putExtra("secondaryColor", secondaryColor.toArgb())
                    context.startActivity(intent)
                },
                containerColor = secondaryColor
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Ajouter un événement", tint = primaryColor)
            }
        }
    }
}

/**
 * Génère les jours de la semaine à partir du lundi.
 * @param weekStart Date du lundi de la semaine.
 * @return Liste des jours de la semaine.
 */
fun daysOfWeek(weekStart: LocalDate): List<LocalDate> {
    return (0 until 7).map { weekStart.plusDays(it.toLong()) }
}
