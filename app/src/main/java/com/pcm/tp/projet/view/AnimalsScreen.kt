package com.pcm.tp.projet.view

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.pcm.tp.projet.data.table.Animal
import com.pcm.tp.projet.data.table.Espece
import com.pcm.tp.projet.data.table.nullableAnimalSaver
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.viewmodel.AnimalViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Ecran de gestion des animaux
 * @param viewModel ViewModel de gestion des animaux
 * @param pickImageLauncher Lanceur d'activité pour la sélection d'une image
 * @param imageUri Uri de l'image sélectionnée
 * @param setImageUri Fonction de mise à jour de l'Uri de l'image sélectionnée
 * @param navController Contrôleur de navigation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalsScreen(
    viewModel: AnimalViewModel,
    pickImageLauncher: ActivityResultLauncher<String>,
    imageUri: Uri?,
    setImageUri: (Uri?) -> Unit,
    navController: NavHostController
) {
    val customColors = LocalCustomColors.current

    val animaux by viewModel.animals.collectAsState(initial = emptyList())
    val especes by viewModel.especes.collectAsState(initial = emptyList())
    var showDialog by rememberSaveable { mutableStateOf(false) }

    var animalToEdit by rememberSaveable(stateSaver = nullableAnimalSaver) {
        mutableStateOf(null)
    }

    fun resetImageUri() {
        setImageUri(null)
    }

    if (showDialog) {
        AnimalInputDialog(
            onDismiss = {
                showDialog = false
                animalToEdit = null
            },
            onConfirm = { nom, especeId, dateNaissance, photoPath ->
                val updatedAnimal = animalToEdit?.copy(
                    nom = nom,
                    especeId = especeId,
                    dateNaissance = dateNaissance,
                    photo = photoPath
                ) ?: Animal(
                    nom = nom,
                    especeId = especeId,
                    dateNaissance = dateNaissance,
                    photo = photoPath
                )

                viewModel.addAnimal(updatedAnimal)

                showDialog = false
                animalToEdit = null
            },
            onAddEspece = { especeName ->
                viewModel.addEspece(especeName)
            },
            pickImageLauncher = pickImageLauncher,
            imageUri = imageUri,
            resetImageUri = ::resetImageUri,
            availableEspeces = especes,
            initialAnimal = animalToEdit
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                containerColor = customColors.secondary,
                onClick = { showDialog = true }
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Ajouter un animal", tint = customColors.primary)
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = customColors.secondary,
                    titleContentColor = customColors.primary
                ),
                title = { Text("Gestion des animaux") }
            )
        },
        containerColor = customColors.primary
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(customColors.primary)
                .padding(16.dp)
        ) {
            Text("Mes animaux", style = MaterialTheme.typography.headlineMedium, color = customColors.secondary)

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(animaux) { animal ->
                    val especeName = especes.find { it.id == animal.especeId }?.name ?: "Espèce inconnue"
                    AnimalItem(
                        animal = animal,
                        especeName = especeName,
                        onDelete = { viewModel.deleteAnimal(it) },
                        onClick = { navController.navigate("AnimalDetails/${animal.id}") },
                        onModify = {
                            animalToEdit = it
                            showDialog = true
                        }
                    )
                }
            }
        }
    }
}

/**
 * Boîte de dialogue pour l'ajout d'un animal
 * @param onDismiss Fonction appelée lors de la fermeture de la boîte de dialogue
 * @param onConfirm Fonction appelée lors de la confirmation de l'ajout / modification de l'animal
 * @param onAddEspece Fonction appelée lors de l'ajout d'une espèce
 * @param pickImageLauncher Lanceur d'activité pour la sélection d'une image
 * @param imageUri Uri de l'image sélectionnée
 * @param resetImageUri Fonction de réinitialisation de l'Uri de l'image sélectionnée
 * @param availableEspeces Liste des espèces disponibles
 * @param initialAnimal Animal à modifier (null si ajout)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalInputDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Long, String?) -> Unit,
    onAddEspece: suspend (String) -> Int,
    pickImageLauncher: ActivityResultLauncher<String>,
    imageUri: Uri?,
    resetImageUri: () -> Unit,
    availableEspeces: List<Espece>,
    initialAnimal: Animal? = null
) {
    var nom by rememberSaveable { mutableStateOf(initialAnimal?.nom ?: "") }
    var especeId by rememberSaveable { mutableStateOf(initialAnimal?.especeId) }
    var customEspece by rememberSaveable { mutableStateOf("") }
    var isCustomEspece by rememberSaveable { mutableStateOf(false) }
    var dateNaissance by rememberSaveable { mutableStateOf(initialAnimal?.dateNaissance) }
    var dateNaissanceString by rememberSaveable { mutableStateOf(
        initialAnimal?.dateNaissance?.let { date ->
            val calendrier = java.util.Calendar.getInstance().apply { timeInMillis = date }
            "${String.format(Locale.getDefault(), "%02d", calendrier.get(java.util.Calendar.DAY_OF_MONTH))}/${String.format(Locale.getDefault(), "%02d", calendrier.get(java.util.Calendar.MONTH) + 1)}/${calendrier.get(java.util.Calendar.YEAR)}"
        } ?: ""
    ) }
    var currentPhotoPath by rememberSaveable { mutableStateOf(initialAnimal?.photo) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val customColors = LocalCustomColors.current

    AlertDialog(
        containerColor = customColors.secondary,
        onDismissRequest = {
            resetImageUri()
            onDismiss()
        },
        title = {
            Text(
                text = if (initialAnimal == null) "Ajouter un animal" else "Modifier un animal",
                color = customColors.primary,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Champ Nom
                    TextField(
                        value = nom,
                        onValueChange = { nom = it },
                        label = { Text("Nom", color = customColors.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = customColors.secondary.copy(alpha = 0.1f),
                            unfocusedContainerColor = customColors.secondary.copy(alpha = 0.1f),
                            focusedIndicatorColor = customColors.primary,
                            unfocusedIndicatorColor = customColors.primary,
                            cursorColor = customColors.primary,
                            focusedTextColor = customColors.primary,
                            unfocusedTextColor = customColors.primary
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Menu déroulant pour Espèce
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        TextField(
                            value = if (isCustomEspece) "Autre" else availableEspeces.find { it.id == especeId }?.name ?: "",
                            onValueChange = {},
                            label = { Text("Espèce", color = customColors.primary) },
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                                .clickable { expanded = true },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = customColors.secondary.copy(alpha = 0.1f),
                                unfocusedContainerColor = customColors.secondary.copy(alpha = 0.1f),
                                focusedIndicatorColor = customColors.primary,
                                unfocusedIndicatorColor = customColors.primary,
                                cursorColor = customColors.primary,
                                focusedTextColor = customColors.primary,
                                unfocusedTextColor = customColors.primary
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.background(customColors.primary)
                        ) {
                            availableEspeces.forEach { espece ->
                                DropdownMenuItem(
                                    text = { Text(espece.name, color = customColors.secondary) },
                                    onClick = {
                                        especeId = espece.id
                                        isCustomEspece = false
                                        expanded = false
                                    },
                                    modifier = Modifier.background(customColors.primary)
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Autre", color = customColors.secondary) },
                                onClick = {
                                    especeId = null
                                    isCustomEspece = true
                                    expanded = false
                                },
                                modifier = Modifier.background(customColors.primary)
                            )
                        }
                    }

                    if (isCustomEspece) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(
                            value = customEspece,
                            onValueChange = { customEspece = it },
                            label = { Text("Nom de la nouvelle espèce", color = customColors.primary) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = customColors.secondary.copy(alpha = 0.1f),
                                unfocusedContainerColor = customColors.secondary.copy(alpha = 0.1f),
                                focusedIndicatorColor = customColors.primary,
                                unfocusedIndicatorColor = customColors.primary,
                                cursorColor = customColors.primary,
                                focusedTextColor = customColors.primary,
                                unfocusedTextColor = customColors.primary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Date de Naissance
                    Text(
                        "Date de Naissance",
                        color = customColors.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    DatePickerButton(context) { date ->
                        dateNaissance = date
                        val calendrier = java.util.Calendar.getInstance().apply { timeInMillis = date }
                        dateNaissanceString = "${String.format(Locale.getDefault(), "%02d", calendrier.get(java.util.Calendar.DAY_OF_MONTH))}/${String.format(Locale.getDefault(), "%02d", calendrier.get(java.util.Calendar.MONTH) + 1)}/${calendrier.get(java.util.Calendar.YEAR)}"
                    }
                    if (dateNaissanceString.isNotEmpty()) {
                        Text(
                            "Date sélectionnée: $dateNaissanceString",
                            color = customColors.primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Photo
                    Text("Photo", color = customColors.primary)

                    Button(
                        onClick = { pickImageLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = customColors.primary)
                    ) {
                        Text("Sélectionner une photo", color = customColors.secondary)
                    }

                    // On affiche l'aperçu de la nouvelle image sélectionnée si elle existe
                    if (imageUri != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .background(customColors.secondary.copy(alpha = 0.3f))
                                    .padding(8.dp)
                            ) {
                                val source = ImageDecoder.createSource(context.contentResolver, imageUri)
                                val bitmap = ImageDecoder.decodeBitmap(source)
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Aperçu de l'image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            IconButton(
                                onClick = {
                                    resetImageUri()
                                    currentPhotoPath = null
                                },
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Supprimer l'aperçu",
                                    tint = customColors.primary
                                )
                            }
                        }
                        currentPhotoPath = saveImg(context, imageUri, "${nom}_${System.currentTimeMillis()}.jpg")
                    } else if (currentPhotoPath != null) {
                        // On affiche la photo existante si aucune nouvelle image n'est sélectionnée
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .background(customColors.secondary.copy(alpha = 0.3f))
                                    .padding(8.dp)
                            ) {
                                currentPhotoPath?.let { path ->
                                    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(path)))
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Photo existante",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    currentPhotoPath = null
                                },
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Supprimer la photo existante",
                                    tint = customColors.primary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        if (nom.isBlank()) {
                            withContext(Dispatchers.Main) {
                                errorMessage = "Le nom est requis."
                            }
                            return@launch
                        }
                        if (isCustomEspece && customEspece.isBlank()) {
                            withContext(Dispatchers.Main) {
                                errorMessage = "L'espèce personnalisée doit avoir un nom."
                            }
                            return@launch
                        }
                        if (!isCustomEspece && especeId == null) {
                            withContext(Dispatchers.Main) {
                                errorMessage = "Veuillez sélectionner une espèce."
                            }
                            return@launch
                        }
                        if (dateNaissance == null) {
                            withContext(Dispatchers.Main) {
                                errorMessage = "Veuillez sélectionner une date de naissance valide."
                            }
                            return@launch
                        }

                        try {
                            val finalEspeceId = if (isCustomEspece) {
                                onAddEspece(customEspece)
                            } else {
                                especeId!!
                            }
                            withContext(Dispatchers.Main) {
                                onConfirm(nom, finalEspeceId, dateNaissance!!, currentPhotoPath)
                                resetImageUri()
                                onDismiss()
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                errorMessage = "Erreur lors de l'ajout de l'animal : ${e.message}"
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = customColors.primary)
            ) {
                Text(
                    text = if (initialAnimal == null) "Ajouter" else "Modifier",
                    color = customColors.secondary
                )
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    resetImageUri()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = customColors.primary)
            ) {
                Text("Annuler", color = customColors.secondary)
            }
        }
    )
}

/**
 * Bouton pour sélectionner une date
 * @param context Contexte de l'application
 * @param onDateSelected Fonction appelée lorsqu'une date est sélectionnée
 */
@Composable
fun DatePickerButton(context: Context, onDateSelected: (Long) -> Unit) {
    val calendrier = java.util.Calendar.getInstance()
    val annee = calendrier.get(java.util.Calendar.YEAR)
    val mois = calendrier.get(java.util.Calendar.MONTH)
    val jour = calendrier.get(java.util.Calendar.DAY_OF_MONTH)

    val customColors = LocalCustomColors.current

    val datePickerDialog = remember {
        DatePickerDialog(context, { _, selectedYear, selectedMonth, selectedDay ->
            calendrier.set(selectedYear, selectedMonth, selectedDay)
            onDateSelected(calendrier.timeInMillis)
        }, annee, mois, jour).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }
    }

    Button(onClick = { datePickerDialog.show() }) {
        Text("Sélectionner la date", color = customColors.secondary)
    }
}

/**
 * Affiche un élément de la liste des animaux
 * @param animal Animal à afficher
 * @param especeName Nom de l'espèce de l'animal
 * @param onDelete Fonction appelée lors de la suppression de l'animal
 * @param onModify Fonction appelée lors de la modification de l'animal
 * @param onClick Fonction appelée lors du clic sur l'animal
 */
@Composable
fun AnimalItem(
    animal: Animal,
    especeName: String,
    onDelete: (Animal) -> Unit,
    onModify: (Animal) -> Unit,
    onClick: () -> Unit
) {
    val customColors = LocalCustomColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = customColors.secondary
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = animal.nom,
                style = MaterialTheme.typography.bodyLarge,
                color = customColors.primary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = especeName,
                style = MaterialTheme.typography.bodyMedium,
                color = customColors.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
            IconButton(onClick = { onModify(animal) }) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = "Modifier", tint = customColors.primary)
            }
            IconButton(onClick = { onDelete(animal) }) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer", tint = customColors.primary)
            }
        }
    }
}

/**
 * Sauvegarde une image dans les fichiers de l'application
 * @param context Contexte de l'application
 * @param uri Uri de l'image à sauvegarder
 * @param fileName Nom du fichier de destination
 * @return Chemin absolu du fichier sauvegardé
 */
fun saveImg(context: Context, uri: Uri, fileName: String): String? {
    val externalFilesDir = context.getExternalFilesDir(null) ?: return null
    val file = File(externalFilesDir, fileName)
    val inputStream = context.contentResolver.openInputStream(uri)
    val outputStream = FileOutputStream(file)
    inputStream?.copyTo(outputStream)
    inputStream?.close()
    outputStream.close()
    return file.absolutePath
}