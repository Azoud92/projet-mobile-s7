package com.pcm.tp.projet

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pcm.tp.projet.data.Activity
import com.pcm.tp.projet.data.Animal
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalDetailsScreen(
    animalId: Int,
    viewModel: AnimalViewModel,
    activityViewModel: ActivityViewModel,
    onBack: () -> Unit
) {
    val animals by viewModel.animals.collectAsState(initial = emptyList())
    val activities by activityViewModel.activities.collectAsState(initial = emptyList())

    val animal = animals.find { it.id == animalId }
    val animalActivities = activities.filter { it.animalId == animalId }
    val groupedActivities = groupActivities(animalActivities)

    val customColors = LocalCustomColors.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fiche de l'animal", color = customColors.primary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = customColors.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = customColors.secondary,
                    titleContentColor = customColors.primary
                )
            )
        },
        contentWindowInsets = WindowInsets(0) // Supprime le padding par défaut
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(customColors.primary)
                .padding(paddingValues) // Padding global pour le contenu
        ) {
            // Section : Carte d'identité de l'animal
            item {
                animal?.let {
                    AnimalIdentityCard(animal = it, viewModel = viewModel)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Section : Titre "Prochaines activités"
            item {
                Text(
                    text = "Prochaines activités",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp), // Padding pour centrer le titre
                    color = customColors.secondary
                )
            }

            // Section : Message si aucune activité
            if (animalActivities.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aucune activité prochainement.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = customColors.secondary
                        )
                    }
                }
            } else {
                // Section : Liste des activités
                groupedActivities.forEach { (recurrenceGroupId, activities) ->
                    if (recurrenceGroupId != null) {
                        item {
                            RecurrenceGroupItem(
                                activities = activities,
                                onDeleteSingle = { activity ->
                                    activityViewModel.deleteActivity(activity)
                                },
                                onDeleteAll = {
                                    activityViewModel.deleteAllActivitiesByRecurrenceGroupId(recurrenceGroupId)
                                },
                                modifier = Modifier.padding(horizontal = 16.dp) // Padding autour du groupe
                            )
                        }
                    } else {
                        items(activities) { activity ->
                            ActivityItem(
                                activity = activity,
                                onDelete = { activityToDelete ->
                                    activityViewModel.deleteActivity(activityToDelete)
                                },
                                modifier = Modifier.padding(horizontal = 16.dp) // Padding autour des activités individuelles
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnimalIdentityCard(animal: Animal, viewModel: AnimalViewModel) {
    val espece = viewModel.especes.collectAsState(initial = emptyList()).value
        .find { it.id == animal.especeId }?.name ?: "Espèce inconnue"
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())
    val dateNaissance = dateFormatter.format(Instant.ofEpochMilli(animal.dateNaissance))

    val customColors = LocalCustomColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = customColors.secondary
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            animal.photo?.let {
                val file = File(it)
                if (file.exists() && file.isFile) {
                    val bitmap = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Photo de ${animal.nom}",
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                                .background(customColors.primary.copy(alpha = 0.1f)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text("Impossible de charger l'image.", color = Color.Red)
                    }
                } else {
                    Text("Aucune image disponible.", color = customColors.primary.copy(alpha = 0.7f))
                }
            }
            Text(
                text = animal.nom,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
                color = customColors.primary
            )
            Text(
                text = espece,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
                color = customColors.primary
            )
            Text(
                text = "Date de naissance : $dateNaissance",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
                color = customColors.primary
            )
        }
    }
}

@Composable
fun ActivityItem(activity: Activity, onDelete: (Activity) -> Unit, modifier: Modifier = Modifier) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

    val customColors = LocalCustomColors.current

    val endTime = Instant.ofEpochMilli(activity.time + (activity.duration * 60 * 1000))
        .atZone(ZoneId.systemDefault())

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = customColors.secondary
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activity.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                    color = customColors.primary
                )
                IconButton(onClick = { onDelete(activity) }) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer", tint = customColors.primary)
                }
            }
            Text(
                text = "Date : ${dateFormatter.format(Instant.ofEpochMilli(activity.date))}",
                style = MaterialTheme.typography.bodyMedium,
                color = customColors.primary
            )
            Text(
                text = "De ${timeFormatter.format(Instant.ofEpochMilli(activity.time))} à ${timeFormatter.format(endTime.toInstant())}",
                style = MaterialTheme.typography.bodyMedium,
                color = customColors.primary
            )
        }
    }
}

@Composable
fun RecurrenceGroupItem(
    activities: List<Activity>,
    onDeleteSingle: (Activity) -> Unit,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier // Paramètre pour personnaliser le Modifier
) {
    val customColors = LocalCustomColors.current
    var expanded by remember { mutableStateOf(false) }

    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())
    val startDate = activities.minByOrNull { it.date }?.date?.let { dateFormatter.format(Instant.ofEpochMilli(it)) }
    val endDate = activities.maxByOrNull { it.date }?.date?.let { dateFormatter.format(Instant.ofEpochMilli(it)) }
    val activityName = activities.firstOrNull()?.name ?: "Activité"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp), // Applique les marges verticales par défaut
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = customColors.secondary)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp), // Padding interne pour le contenu du groupe
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$activityName (du $startDate au $endDate)",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                    color = customColors.primary
                )
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Afficher/Cacher",
                        tint = customColors.primary
                    )
                }
                IconButton(onClick = onDeleteAll) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer tout", tint = customColors.primary)
                }
            }
            if (expanded) {
                activities.forEach { activity ->
                    ActivityItem(
                        activity = activity,
                        onDelete = { onDeleteSingle(activity) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

fun groupActivities(activities: List<Activity>): Map<Int?, List<Activity>> {
    return activities.groupBy { it.recurrenceGroupId }
}