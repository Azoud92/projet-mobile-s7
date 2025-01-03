package com.pcm.tp.projet.view

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pcm.tp.projet.data.table.Activity
import com.pcm.tp.projet.model.AppPreferences
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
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

/**
 * Affichage de l'écran des activités.
 * @param primaryColor Couleur principale.
 * @param secondaryColor Couleur secondaire.
 * @param globalsNotifsEnabled Indique si les notifications sont activées.
 * @param activities Liste des activités.
 */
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
 * Affichage du calendrier.
 * @param primaryColor Couleur principale.
 * @param secondaryColor Couleur secondaire.
 * @param globalsNotifsEnabled Indique si les notifications sont activées.
 * @param activities Liste des activités.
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

    val activitiesForSelectedDate = activities.filter { activity ->
        val startDate = Instant.ofEpochMilli(activity.startDate)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val stopDate = activity.stopDate?.let {
            Instant.ofEpochMilli(it)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
        }
        val isInRange = selectedDate.isEqual(startDate) ||
                (selectedDate.isAfter(startDate) && (stopDate == null || selectedDate.isBefore(stopDate)))

        val isScheduled = when (activity.schedule) {
            "quotidien" -> true
            "hebdomadaire" -> startDate.dayOfWeek == selectedDate.dayOfWeek
            else -> startDate == selectedDate
        }
        isInRange && isScheduled
    }.sortedWith(compareBy({ it.startDate }, { it.time }))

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

            ShowActivities(activitiesForSelectedDate)
        }

        // Bouton pour ajouter une activité
        FloatingActionButton(
            onClick = {
                val intent = Intent(context, AddOrModifyEventActivity::class.java)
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

/**
 * Affiche les activités de la journée.
 * @param activities Liste des activités.
 */
@Composable
fun ShowActivities(activities: List<Activity>) {
    val hours = (0..23).map { it }
    val context = LocalContext.current

    // On prépare les activités en calculant les plages horaires
    val activitiesByHour = hours.associateWith { hour ->
        activities.filter { activity ->
            val startTime = Instant.ofEpochMilli(activity.time)
                .atZone(ZoneId.systemDefault()).toLocalTime()
            var endTime = Instant.ofEpochMilli(activity.time + activity.duration * 60 * 1000)
                .atZone(ZoneId.systemDefault()).toLocalTime()

            if (endTime < startTime) {
                endTime = LocalTime.of(23, 59)
            }

            hour in startTime.hour until endTime.hour ||
                    (hour == endTime.hour && endTime.minute > 0) ||
                    (hour == startTime.hour && startTime.minute != 0)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        items(hours) { hour ->
            val activitiesInHour = activitiesByHour[hour] ?: emptyList()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                // On affiche l'heure
                Text(
                    text = String.format(Locale.getDefault(), "%02d:00", hour),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .width(60.dp)
                        .padding(end = 8.dp),
                    textAlign = TextAlign.End
                )

                if (activitiesInHour.isNotEmpty()) {
                    // On gère les activités qui se chevauchent
                    val groupedActivities = groupOverlappingActivities(activitiesInHour)

                    Row(modifier = Modifier.fillMaxWidth()) {
                        groupedActivities.forEach { group ->
                            Row(modifier = Modifier.weight(1f)) {
                                group.forEach { activity ->
                                    val primaryColor = LocalCustomColors.current.primary.toArgb()
                                    val secondaryColor = LocalCustomColors.current.secondary.toArgb()
                                    ActivityBlock(activity, Modifier.weight(1f)) { clickedActivity ->
                                        val intent = Intent(context, AddOrModifyEventActivity::class.java).apply {
                                            putExtra("activityId", clickedActivity.id)
                                            putExtra("primaryColor", primaryColor)
                                            putExtra("secondaryColor", secondaryColor)
                                        }
                                        context.startActivity(intent)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }
}

/**
 * Groupe les activités qui se chevauchent.
 * @param activities Liste des activités.
 * @return Liste des groupes d'activités.
 */
fun groupOverlappingActivities(activities: List<Activity>): List<List<Activity>> {
    val groupedActivities = mutableListOf<MutableList<Activity>>()

    activities.sortedBy { it.time }.forEach { activity ->
        val overlappingGroup = groupedActivities.find { group ->
            group.any { existing ->
                val existingEnd = existing.time + existing.duration * 60 * 1000
                val activityStart = activity.time
                val activityEnd = activity.time + activity.duration * 60 * 1000

                (activityStart < existingEnd && activityEnd > existing.time)
            }
        }
        if (overlappingGroup != null) {
            overlappingGroup.add(activity)
        } else {
            groupedActivities.add(mutableListOf(activity))
        }
    }
    return groupedActivities
}

/**
 * Représente un bloc d'activité.
 * @param activity Activité à afficher.
 * @param modifier Modificateur de la card.
 */
@Composable
fun ActivityBlock(activity: Activity, modifier: Modifier = Modifier, onClick: (Activity) -> Unit) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    val endTimeMillis = activity.time + activity.duration * 60 * 1000

    Card(
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clickable { onClick(activity) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
        ) {
            // Nom de l'activité
            Text(
                text = activity.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSecondary,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // Plage horaire
            Text(
                text = "${timeFormatter.format(Instant.ofEpochMilli(activity.time))} - ${timeFormatter.format(Instant.ofEpochMilli(endTimeMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondary
            )
        }
    }
}


/**
 * Barre de navigation du calendrier.
 * @param primaryColor Couleur principale.
 * @param secondaryColor Couleur secondaire.
 * @param activities Liste des activités.
 * @param onDateSelected Fonction appelée lorsqu'une date est sélectionnée.
 */
@Composable
fun CalendarBar(
    primaryColor: Color,
    secondaryColor: Color,
    activities: List<Activity>,
    onDateSelected: (LocalDate) -> Unit
) {
    val days = listOf("L", "M", "M", "J", "V", "S", "D")
    val currentDate = LocalDate.now()
    var weekStart by rememberSaveable { mutableStateOf(currentDate.with(DayOfWeek.MONDAY)) }
    var selectedDate by rememberSaveable { mutableStateOf(currentDate) }
    val dateFormatter = DateTimeFormatter.ofPattern("d")
    val weekEnd = weekStart.plusDays(6)

    // Liste des dates ayant des activités
    val activityDates = activities.flatMap { activity ->
        val startDate = Instant.ofEpochMilli(activity.startDate)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val stopDate = activity.stopDate?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        }

        when (activity.schedule) {
            "quotidien" -> generateSequence(startDate) { it.plusDays(1) }
                .takeWhile { it <= weekEnd && (stopDate == null || !it.isAfter(stopDate)) }
                .filter { it in weekStart..weekEnd }
                .toList()
            "hebdomadaire" -> generateSequence(startDate) { it.plusWeeks(1) }
                .takeWhile { it <= weekEnd && (stopDate == null || !it.isAfter(stopDate)) }
                .filter { it in weekStart..weekEnd }
                .toList()
            else -> if (startDate in weekStart..weekEnd) listOf(startDate) else emptyList() // Activité unique
        }
    }.distinct()

    Column(
        modifier = Modifier
            .wrapContentHeight()
            .background(primaryColor)
    ) {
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
                                    date == selectedDate && date == currentDate ->
                                        if (primaryColor != Color.Red) Color.Red else Color.White
                                    date == selectedDate ->
                                        if (secondaryColor != Color.Red) secondaryColor else Color.White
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