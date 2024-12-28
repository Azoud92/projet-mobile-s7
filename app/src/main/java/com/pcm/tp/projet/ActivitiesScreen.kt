package com.pcm.tp.projet

import AppPreferences
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.pcm.tp.projet.data.Activity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Écran de la gestion des activités : affichage du calendrier et des événements, module d'ajout et de configuration.
 */
@Composable
fun ActivitiesScreen(preferences: AppPreferences, activities: List<Activity>) {
    ActivitiesScreen(
        primaryColor = preferences.primaryColor,
        secondaryColor = preferences.secondaryColor,
        globalsNotifsEnabled = preferences.notificationsEnabled,
        activities = activities
    )
}

@Composable
fun ActivitiesScreen(
    primaryColor: Color,
    secondaryColor: Color,
    globalsNotifsEnabled: Boolean,
    activities: List<Activity>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(secondaryColor)
    ) {
        Calendar(
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            globalsNotifsEnabled = globalsNotifsEnabled,
            activities = activities
        )
    }
}

/**
 * Calendrier des activités.
 */
@Composable
fun Calendar(
    primaryColor: Color,
    secondaryColor: Color,
    globalsNotifsEnabled: Boolean,
    activities: List<Activity>
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val context = LocalContext.current

    val activitiesForSelectedDate = activities.filter {
        Instant.ofEpochMilli(it.date)
            .atZone(ZoneId.systemDefault())
            .toLocalDate() == selectedDate
    }.sortedWith(compareBy({ it.date }, { it.time }))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(primaryColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            CalendarBar(
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                activities = activities,
                onDateSelected = { date -> selectedDate = date }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Liste des activités
            Text(
                text = "Activités du ${selectedDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}",
                style = MaterialTheme.typography.headlineSmall,
                color = secondaryColor,
                modifier = Modifier.padding(start = 16.dp)
            )

            AfficheActivities(activitiesForSelectedDate, selectedDate)
        }

        // Bouton pour ajouter une activité
        FloatingActionButton(
            onClick = {
                val intent = Intent(context, AddEventActivity::class.java)
                intent.putExtra("selectedDate", selectedDate.atStartOfDay().toEpochSecond(ZoneOffset.UTC) * 1000)
                intent.putExtra("primaryColor", primaryColor.toArgb())
                intent.putExtra("secondaryColor", secondaryColor.toArgb())
                intent.putExtra("globalsNotifsEnabled", globalsNotifsEnabled)
                context.startActivity(intent)
            },
            containerColor = secondaryColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "Ajouter un événement", tint = primaryColor)
        }
    }
}


@Composable
fun AfficheActivities(activities: List<Activity>, selectedDate: LocalDate) {
    val currentTime = System.currentTimeMillis()
    val now = Instant.ofEpochMilli(currentTime).atZone(ZoneId.systemDefault()).toLocalTime()

    val hours = (0..24).map { it }
    val sortedActivities = activities.sortedBy { it.time }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        state = rememberLazyListState(initialFirstVisibleItemIndex = hours.indexOfFirst { it >= now.hour })
    ) {
        // Affichage des heures et des activités
        items(hours) { hour ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.Top
            ) {

                val text = if (hour == 24) "00:00" else "${if (hour < 10) "0" else ""}$hour:00"
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .width(60.dp)
                        .align(Alignment.Bottom),
                    textAlign = TextAlign.End
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                ) {
                    sortedActivities.filter { activity ->
                        val startHour = Instant.ofEpochMilli(activity.time)
                            .atZone(ZoneId.systemDefault()).toLocalTime().hour
                        val endHour = Instant.ofEpochMilli(activity.time + activity.duration * 60 * 1000)
                            .atZone(ZoneId.systemDefault()).toLocalTime().hour
                        startHour == hour - 1 || (startHour < hour-1 && endHour > hour-1)
                    }.forEach { activity ->
                        ActivityBlock(activity)
                    }
                }
            }

            // Ligne pour montrer l'heure actuelle
            if (hour-1 == now.hour && selectedDate == LocalDate.now()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.Red)
                )
            }
        }
    }
}

/**
 * Bloc représentant une activité.
 */
@Composable
fun ActivityBlock(activity: Activity) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    val endTimeMillis = activity.time + activity.duration * 60 * 1000

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height((activity.duration * 2).toFloat().dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
    ) {
        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            Text(
                text = activity.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = "${timeFormatter.format(Instant.ofEpochMilli(activity.time))} - ${timeFormatter.format(Instant.ofEpochMilli(endTimeMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

/**
 * Barre de navigation du calendrier.
 */
@Composable
fun CalendarBar(primaryColor: Color, secondaryColor: Color, activities: List<Activity>, onDateSelected: (LocalDate) -> Unit) {
    val days = listOf("L", "M", "M", "J", "V", "S", "D")
    val currentDate = LocalDate.now()
    var weekStart by remember { mutableStateOf(currentDate.with(DayOfWeek.MONDAY)) }
    var selectedDate by remember { mutableStateOf(currentDate) }
    val dateFormatter = DateTimeFormatter.ofPattern("d")

    val activityDates = activities
        .map { Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalDate() }
        .distinct()

    Column(
        modifier = Modifier
            .wrapContentHeight()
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
                onDateSelected(selectedDate)
            }) {
                Text("Semaine précédente", maxLines = 1, style = MaterialTheme.typography.bodySmall, color = primaryColor)
            }

            TextButton(onClick = {
                weekStart = currentDate.with(DayOfWeek.MONDAY)
                selectedDate = currentDate
                onDateSelected(selectedDate)
            }) {
                Text("Aujourd'hui", maxLines = 1, style = MaterialTheme.typography.bodySmall, color = primaryColor)
            }

            TextButton(onClick = {
                weekStart = weekStart.plusWeeks(1)
                selectedDate = selectedDate.plusWeeks(1)
                onDateSelected(selectedDate)
            }) {
                Text("Semaine suivante", maxLines = 1, style = MaterialTheme.typography.bodySmall, color = primaryColor)
            }
        }

        // Semaine courante
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Semaine du ${weekStart.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRANCE))}",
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
                        .clickable {
                            selectedDate = date
                            onDateSelected(date)
                        }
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
                                    date == selectedDate -> if (secondaryColor != Color.Red) secondaryColor else Color.White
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
                    if (activityDates.contains(date)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(color = secondaryColor, shape = CircleShape)
                        )
                    }
                }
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
