package com.pcm.tp.projet.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pcm.tp.projet.MyApplication
import com.pcm.tp.projet.data.table.Espece
import com.pcm.tp.projet.data.table.nullableEspeceSaver
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.viewmodel.AnimalViewModel
import com.pcm.tp.projet.viewmodel.AnimalViewModelFactory
import kotlinx.coroutines.launch

/**
 * Activité de gestion des espèces.
 * Permet d'ajouter, modifier et supprimer des espèces.
 * @property animalViewModel ViewModel des animaux.
 */
class EspecesManagementActivity : ComponentActivity() {

    private lateinit var animalViewModel: AnimalViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val application = application as MyApplication

        val animalDao = application.database.animalDao()
        val animalViewModelFactory = AnimalViewModelFactory(animalDao)
        animalViewModel = ViewModelProvider(this, animalViewModelFactory)[AnimalViewModel::class.java]

        setContent {
            val primaryColor = intent.getIntExtra("primaryColor", LocalCustomColors.current.primary.toArgb())
            val secondaryColor = intent.getIntExtra("secondaryColor", LocalCustomColors.current.secondary.toArgb())

            val especes = animalViewModel.especes.collectAsState(initial = emptyList())

            EspecesManagementScreen(
                primaryColor = Color(primaryColor),
                secondaryColor = Color(secondaryColor),
                especes = especes.value,
                onAddEspece = {
                    animalViewModel.viewModelScope.launch {
                        animalViewModel.addEspece(it)
                    }
                },
                onModifyEspece = { espece, newName ->
                    animalViewModel.modifyEspece(espece.id, newName)
                },
                onDeleteEspece = {
                    animalViewModel.removeEspece(it)
                },
                onFinish = {
                    finish()
                }
            )
        }
    }
}

/**
 * Écran de gestion des espèces.
 * @param primaryColor Couleur principale de l'application.
 * @param secondaryColor Couleur secondaire de l'application.
 * @param especes Liste des espèces à afficher.
 * @param onAddEspece Fonction à appeler si l'utilisateur souhaite ajouter une espèce.
 * @param onModifyEspece Fonction à appeler si l'utilisateur souhaite modifier une espèce.
 * @param onDeleteEspece Fonction à appeler si l'utilisateur souhaite supprimer une espèce.
 * @param onFinish Fonction à appeler si l'utilisateur souhaite quitter l'écran.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EspecesManagementScreen(
    primaryColor: Color,
    secondaryColor: Color,
    especes: List<Espece>,
    onAddEspece: (String) -> Unit,
    onModifyEspece: (Espece, String) -> Unit,
    onDeleteEspece: (Espece) -> Unit,
    onFinish: () -> Unit
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var dialogEspece by rememberSaveable(stateSaver = nullableEspeceSaver) {
        mutableStateOf(null)
    }
    var isEditMode by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestion des espèces", color = primaryColor) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = secondaryColor
                )
            )
        },
        bottomBar = {
            Button(
                onClick = { onFinish() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = secondaryColor,
                )
            ) {
                Text(
                    text = "Retour",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    isEditMode = false
                    dialogEspece = null
                    showDialog = true
                },
                containerColor = secondaryColor,
                contentColor = primaryColor
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Ajouter une espèce")
            }
        },
        containerColor = primaryColor,
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            items(especes) { espece ->
                EspeceCard(
                    espece = espece,
                    onModifyEspece = {
                        isEditMode = true
                        dialogEspece = espece
                        showDialog = true
                    },
                    onDeleteEspece = onDeleteEspece,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor
                )
            }
        }

        if (showDialog) {
            AddOrModifyEspeceDialog(
                initialName = dialogEspece?.name.orEmpty(),
                isEditMode = isEditMode,
                existingEspeces = especes,
                onConfirm = { newName ->
                    if (isEditMode && dialogEspece != null) {
                        onModifyEspece(dialogEspece!!, newName)
                    } else {
                        onAddEspece(newName)
                    }
                    showDialog = false
                },
                onCancel = { showDialog = false },
                primaryColor = primaryColor,
                secondaryColor = secondaryColor
            )
        }
    }
}

/**
 * Carte représentant une espèce.
 * @param espece Espèce à afficher.
 * @param onModifyEspece Fonction à appeler si l'utilisateur souhaite modifier l'espèce.
 * @param onDeleteEspece Fonction à appeler si l'utilisateur souhaite supprimer l'espèce.
 * @param primaryColor Couleur principale de l'application.
 * @param secondaryColor Couleur secondaire de l'application.
 */
@Composable
fun EspeceCard(
    espece: Espece,
    onModifyEspece: (Espece) -> Unit,
    onDeleteEspece: (Espece) -> Unit,
    primaryColor: Color,
    secondaryColor: Color
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = secondaryColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = espece.name,
                style = MaterialTheme.typography.bodyLarge,
                color = primaryColor,
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = { onModifyEspece(espece) }) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Modifier l'espèce",
                    tint = primaryColor
                )
            }

            IconButton(onClick = {
                showDialog = true
            }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Supprimer l'espèce",
                    tint = primaryColor
                )
            }
        }
    }

    if (showDialog) {
        ConfirmDeleteDialog(
            onConfirm = {
                showDialog = false
                onDeleteEspece(espece)
            },
            onCancel = { showDialog = false },
            especeName = espece.name,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor
        )
    }
}

/**
 * Dialogue d'ajout ou de modification d'une espèce.
 * @param initialName Nom initial de l'espèce.
 * @param isEditMode Indique si le dialogue est en mode modification.
 * @param existingEspeces Liste des espèces existantes.
 * @param onConfirm Fonction à appeler si l'utilisateur confirme l'ajout ou la modification.
 * @param onCancel Fonction à appeler si l'utilisateur annule l'ajout ou la modification.
 * @param primaryColor Couleur principale de l'application.
 * @param secondaryColor Couleur secondaire de l'application.
 */
@Composable
fun AddOrModifyEspeceDialog(
    initialName: String = "",
    isEditMode: Boolean = false,
    existingEspeces: List<Espece>,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
    primaryColor: Color,
    secondaryColor: Color
) {
    var especeName by rememberSaveable { mutableStateOf(initialName) }
    var errorMessage by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(
                text = if (isEditMode) "Modifier une espèce" else "Ajouter une espèce",
                color = primaryColor,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                TextField(
                    value = especeName,
                    onValueChange = {
                        especeName = it
                        errorMessage = ""
                    },
                    label = { Text("Nom de l'espèce") },
                    singleLine = true,
                    isError = errorMessage.isNotEmpty(),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = primaryColor,
                        unfocusedIndicatorColor = secondaryColor,
                        errorIndicatorColor = Color.Red
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = Color.Red,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (especeName.isBlank()) {
                    errorMessage = "Le nom de l'espèce ne peut pas être vide."
                } else if (existingEspeces.any { it.name.equals(especeName, ignoreCase = true) && it.name != initialName }) {
                    errorMessage = "Cette espèce existe déjà."
                } else {
                    onConfirm(especeName)
                }
            }) {
                Text("Confirmer", color = primaryColor)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Annuler", color = secondaryColor)
            }
        },
        containerColor = secondaryColor,
        tonalElevation = 4.dp
    )
}

/**
 * Dialogue de confirmation de suppression d'une espèce.
 * @param onConfirm Fonction à appeler si l'utilisateur confirme la suppression.
 * @param onCancel Fonction à appeler si l'utilisateur annule la suppression.
 * @param especeName Nom de l'espèce à supprimer.
 * @param primaryColor Couleur principale de l'application.
 * @param secondaryColor Couleur secondaire de l'application.
 */
@Composable
fun ConfirmDeleteDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    especeName: String,
    primaryColor: Color,
    secondaryColor: Color
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(
                text = "Confirmation de suppression",
                color = primaryColor,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = "Voulez-vous vraiment supprimer l'espèce \"$especeName\" ?",
                color = primaryColor,
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Confirmer", color = Color.Red)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Annuler", color = primaryColor)
            }
        },
        containerColor = secondaryColor,
        tonalElevation = 4.dp
    )
}