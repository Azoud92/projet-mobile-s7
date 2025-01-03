package com.pcm.tp.projet.view

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.pcm.tp.projet.data.table.Activity
import com.pcm.tp.projet.data.table.Animal
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.viewmodel.ActivityViewModel
import com.pcm.tp.projet.viewmodel.AnimalViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar

/**
 * Ecran de détails d'un animal
 * @param animalId Identifiant de l'animal
 * @param viewModel ViewModel des animaux
 * @param activityViewModel ViewModel des activités
 * @param onBack Fonction appelée lors du clic sur le bouton de retour
 * @param globalsNotifsEnabled Etat global des notifications
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalDetailsScreen(
    animalId: Int,
    viewModel: AnimalViewModel,
    activityViewModel: ActivityViewModel,
    onBack: () -> Unit,
    globalsNotifsEnabled: Boolean
) {
    val animals by viewModel.animals.collectAsState(initial = emptyList())
    val activities by activityViewModel.activities.collectAsState(initial = emptyList())

    val animal = animals.find { it.id == animalId }
    val animalActivities = activities.filter { it.animalId == animalId }

    val customColors = LocalCustomColors.current
    val context = LocalContext.current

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
        contentWindowInsets = WindowInsets(0)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(customColors.primary)
                .padding(paddingValues)
        ) {
            // Carte d'identité de l'animal
            item {
                animal?.let {
                    AnimalIdentityCard(animal = it, viewModel = viewModel)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Titre "Prochaines activités"
            item {
                Text(
                    text = "Prochaines activités",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    color = customColors.secondary
                )
            }

            // Message si aucune activité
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
            }
            else {
                // Liste des activités
                items(animalActivities) { activity ->
                    ActivityItem(
                        activity = activity,
                        onDelete = { activityToDelete ->
                            // Suppression d'une activité et annulation du WorkManager associé
                            activityViewModel.deleteActivity(context, activity.workManagerId, activityToDelete)
                        },
                        onDeleteRecurrence = {
                            // Suppression de toute la récurrence
                            activityViewModel.deleteActivityRecurrence(context, activity.workManagerId, activity.id)
                        },
                        onDeleteDate = {
                            // Suppression d'une date spécifique
                            deleteSingleDate(
                                activity,
                                it,
                                activityViewModel,
                                viewModel,
                                context,
                                globalsNotifsEnabled
                            )
                        },
                        activityViewModel = activityViewModel,
                        onModify = {
                            val intent = Intent(context, AddOrModifyEventActivity::class.java)
                            intent.putExtra("activityId", it.id)
                            intent.putExtra("primaryColor", customColors.primary.toArgb())
                            intent.putExtra("secondaryColor", customColors.secondary.toArgb())
                            intent.putExtra("globalsNotifsEnabled", globalsNotifsEnabled)
                            context.startActivity(intent)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Carte d'identité d'un animal
 * @param animal Animal à afficher
 * @param viewModel ViewModel des animaux
 */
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

/**
 * Item d'une activité
 * @param activity Activité à afficher
 * @param onDelete Fonction appelée lors du clic sur le bouton de suppression
 * @param onDeleteRecurrence Fonction appelée lors du clic sur le bouton de suppression de la récurrence
 * @param onDeleteDate Fonction appelée lors du clic sur le bouton de suppression d'une date
 * @param activityViewModel ViewModel des activités
 */
@Composable
fun ActivityItem(
    activity: Activity,
    onDelete: (Activity) -> Unit,
    onModify: (Activity) -> Unit,
    onDeleteRecurrence: () -> Unit,
    onDeleteDate: (LocalDate) -> Unit,
    activityViewModel: ActivityViewModel
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

    val customColors = LocalCustomColors.current

    val endTime = Instant.ofEpochMilli(activity.time + (activity.duration * 60 * 1000))
        .atZone(ZoneId.systemDefault())

    val isRecurrent = activity.schedule != "unique"

    val context = LocalContext.current

    var activityType by remember { mutableStateOf("") }

    LaunchedEffect(activity) {
        activityType = activityViewModel.getActivityTypeName(activity.activityType)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(6.dp),
        colors = CardDefaults.cardColors(
            containerColor = customColors.secondary
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRecurrent) {
                        "${activity.name} - $activityType - Planifié (${activity.schedule})"
                    } else {
                        "${activity.name} - $activityType"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                    color = customColors.primary
                )
                IconButton(onClick = { onModify(activity) }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Modifier",
                        tint = customColors.primary
                    )
                }
                IconButton(onClick = {
                    if (isRecurrent) {
                        showDeleteOptionsMenu(context, onDeleteRecurrence, onDeleteDate, activity)
                    } else {
                        onDelete(activity)
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Supprimer",
                        tint = customColors.primary
                    )
                }
            }
            Text(
                text = if (isRecurrent) {
                    if (activity.stopDate != null) {
                        "Du ${dateFormatter.format(Instant.ofEpochMilli(activity.startDate))} au ${
                            dateFormatter.format(Instant.ofEpochMilli(activity.stopDate))
                        }"
                    } else {
                        "À partir du ${dateFormatter.format(Instant.ofEpochMilli(activity.startDate))}"
                    }
                } else {
                    "Le ${dateFormatter.format(Instant.ofEpochMilli(activity.startDate))}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = customColors.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = "De ${timeFormatter.format(Instant.ofEpochMilli(activity.time))} à ${timeFormatter.format(endTime.toInstant())}",
                style = MaterialTheme.typography.bodyMedium,
                color = customColors.primary
            )
        }
    }
}

/**
 * Affiche un dialogue pour choisir entre supprimer une récurrence ou une date
 * @param context Contexte de l'application
 * @param onDeleteRecurrence Fonction appelée lors de la suppression de la récurrence
 * @param onDeleteDate Fonction appelée lors de la suppression d'une date
 * @param activity Activité concernée
 */
fun showDeleteOptionsMenu(
    context: Context,
    onDeleteRecurrence: () -> Unit,
    onDeleteDate: (LocalDate) -> Unit,
    activity: Activity
) {
    // Dialogue pour supprimer la récurrence ou une date
    val options = arrayOf("Supprimer toute la récurrence", "Supprimer une date spécifique")
    val builder = android.app.AlertDialog.Builder(context)
    builder.setTitle("Que souhaitez-vous faire ?")
    builder.setItems(options) { _, which ->
        when (which) {
            0 -> onDeleteRecurrence()
            1 -> showDatePickerForDeletion(context, activity, onDeleteDate)
        }
    }
    builder.show()
}

/**
 * Affiche un dialogue pour choisir une date à supprimer
 * @param context Contexte de l'application
 * @param activity Activité concernée
 * @param onDeleteDate Fonction appelée lors de la suppression de la date
 */
fun showDatePickerForDeletion(
    context: Context,
    activity: Activity,
    onDeleteDate: (LocalDate) -> Unit
) {
    val calendar = Calendar.getInstance()
    val startDate = Instant.ofEpochMilli(activity.startDate).atZone(ZoneId.systemDefault()).toLocalDate()
    val stopDate = activity.stopDate?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    val datePickerDialog = android.app.DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
            val isValidDate = when (activity.schedule) {
                "quotidien" -> true
                "hebdomadaire" -> selectedDate.dayOfWeek == startDate.dayOfWeek
                else -> true
            }
            if (selectedDate.isBefore(startDate) || (stopDate != null && selectedDate.isAfter(stopDate)) || !isValidDate) {
                android.widget.Toast.makeText(context, "Date invalide", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                onDeleteDate(selectedDate)
            }
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )
    datePickerDialog.show()
}

/**
 * Supprime une date spécifique d'une activité
 * @param activity Activité concernée
 * @param selectedDate Date à supprimer
 * @param activityViewModel ViewModel des activités
 * @param animalViewModel ViewModel des animaux
 * @param context Contexte de l'application
 * @param globalsNotifsEnabled Etat global des notifications
 */
fun deleteSingleDate(
    activity: Activity,
    selectedDate: LocalDate,
    activityViewModel: ActivityViewModel,
    animalViewModel: AnimalViewModel,
    context: Context,
    globalsNotifsEnabled: Boolean
) {
    val dateToRemove = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    activityViewModel.viewModelScope.launch {
        val animalName = animalViewModel.getAnimalName(activity.animalId)

        activityViewModel.removeIndividualActivity(
            context,
            activity.workManagerId,
            globalsNotifsEnabled,
            animalName,
            activity.id,
            dateToRemove
        )
        activityViewModel.loadActivities()
    }
}