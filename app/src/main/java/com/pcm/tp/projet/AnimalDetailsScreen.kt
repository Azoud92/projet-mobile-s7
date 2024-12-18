package com.pcm.tp.projet

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
    Log.d("AnimalDetailsScreen", "Animal: $animal, Activities: $animalActivities")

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
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(customColors.primary)
        ) {
            animal?.let {
                AnimalIdentityCard(animal = it, viewModel = viewModel)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Prochaines activités",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 8.dp),
                color = customColors.secondary
            )
            LazyColumn {
                items(animalActivities.sortedWith(compareBy({ it.date }, { it.time }))) { activity ->
                    // On affiche seulement les activités futures
                    if (activity.date >= Instant.now().toEpochMilli() || (activity.date == Instant.now().toEpochMilli() && activity.time + (activity.duration * 60 * 1000) > Instant.now().toEpochMilli())) {
                        ActivityItem(
                            activity = activity,
                            onDelete = { activityToDelete ->
                                activityViewModel.deleteActivity(activityToDelete)
                            }
                        )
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
                                .padding(8.dp)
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
fun ActivityItem(activity: Activity, onDelete: (Activity) -> Unit) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

    val customColors = LocalCustomColors.current

    val endTime = Instant.ofEpochMilli(activity.time + (activity.duration * 60 * 1000))
        .atZone(ZoneId.systemDefault())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = customColors.secondary
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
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
                modifier = Modifier.padding(bottom = 4.dp),
                color = customColors.primary
            )
            Text(
                text = "De ${timeFormatter.format(Instant.ofEpochMilli(activity.time))} à ${timeFormatter.format(endTime.toInstant())}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 4.dp),
                color = customColors.primary
            )
        }
    }
}
