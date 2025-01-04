package com.pcm.tp.projet.view

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.pcm.tp.projet.MyApplication
import com.pcm.tp.projet.data.table.ActivityType
import com.pcm.tp.projet.data.table.Espece
import com.pcm.tp.projet.data.table.EspeceActivityRelation
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.viewmodel.ActivityViewModel
import com.pcm.tp.projet.viewmodel.ActivityViewModelFactory
import com.pcm.tp.projet.viewmodel.AnimalViewModel
import com.pcm.tp.projet.viewmodel.AnimalViewModelFactory

/**
 * Activité pour la gestion des types d'activités et des espèces associées.
 * @property activityViewModel ViewModel pour les activités
 * @property animalViewModel ViewModel pour les animaux
 */
class ActivityTypeManagementActivity : ComponentActivity() {

    private lateinit var activityViewModel: ActivityViewModel
    private lateinit var animalViewModel: AnimalViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val application = application as MyApplication
        val animalDao = application.database.animalDao()
        val animalViewModelFactory = AnimalViewModelFactory(animalDao)
        animalViewModel = ViewModelProvider(this, animalViewModelFactory)[AnimalViewModel::class.java]

        val activityDao = application.database.activityDao()
        val activityViewModelFactory = ActivityViewModelFactory(activityDao)
        activityViewModel = ViewModelProvider(this, activityViewModelFactory)[ActivityViewModel::class.java]

        val addOrModifyLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                activityViewModel.refreshData()
            }
        }

        setContent {
            val primaryColor = intent.getIntExtra("primaryColor", LocalCustomColors.current.primary.toArgb())
            val secondaryColor = intent.getIntExtra("secondaryColor", LocalCustomColors.current.secondary.toArgb())

            val especes = animalViewModel.especes.collectAsState(initial = emptyList())
            val activityTypes = activityViewModel.activityTypes.collectAsState(initial = emptyList())
            val especeActivityTypesAssoc = activityViewModel.especeActivityTypesAssociations.collectAsState(initial = emptyList())

            EspecesActivityTypeManagementScreen(
                primaryColor = Color(primaryColor),
                secondaryColor = Color(secondaryColor),
                activityViewModel = activityViewModel,
                onCancel = { finish() },
                onAddActivityType = {
                    val intent = Intent(this, AddOrModifyActivityTypeActivity::class.java)
                    intent.putExtra("primaryColor", primaryColor)
                    intent.putExtra("secondaryColor", secondaryColor)
                    addOrModifyLauncher.launch(intent)
                },
                onModifyActivityType = { activityType ->
                    val intent = Intent(this, AddOrModifyActivityTypeActivity::class.java)
                    intent.putExtra("primaryColor", primaryColor)
                    intent.putExtra("secondaryColor", secondaryColor)
                    intent.putExtra("activityTypeId", activityType.id) // Passer l'ID pour modification
                    addOrModifyLauncher.launch(intent)
                },
                especes = especes.value,
                activityTypes = activityTypes.value,
                especeActivityTypesAssoc = especeActivityTypesAssoc.value
            )
        }
    }
}

/**
 * Écran de gestion des types d'activités et des espèces associées.
 * @param primaryColor Couleur principale de l'application
 * @param secondaryColor Couleur secondaire de l'application
 * @param activityViewModel ViewModel pour les activités
 * @param onCancel Fonction à appeler lors de l'annulation
 * @param onAddActivityType Fonction à appeler lors de l'ajout d'un type d'activité
 * @param onModifyActivityType Fonction à appeler lors de la modification d'un type d'activité
 * @param especes Liste des espèces
 * @param activityTypes Liste des types d'activités
 * @param especeActivityTypesAssoc Liste des associations espèce / type d'activité
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EspecesActivityTypeManagementScreen(
    primaryColor: Color,
    secondaryColor: Color,
    activityViewModel: ActivityViewModel,
    onCancel: () -> Unit,
    onAddActivityType: () -> Unit,
    onModifyActivityType: (ActivityType) -> Unit,
    especes: List<Espece>,
    activityTypes: List<ActivityType>,
    especeActivityTypesAssoc: List<EspeceActivityRelation>
) {
    var activityToDelete by remember { mutableStateOf<ActivityType?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Configuration des types d'activités",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = secondaryColor
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        bottomBar = {
            Button(
                onClick = { onCancel() },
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
                onClick = { onAddActivityType() },
                containerColor = secondaryColor,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Ajouter un type d'activité"
                )
            }
        },
        floatingActionButtonPosition = FabPosition.End,
        containerColor = primaryColor,
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(activityTypes) { activityType ->
                val associatedEspeces = especeActivityTypesAssoc
                    .filter { it.activityTypeId == activityType.id }
                    .mapNotNull { association -> especes.find { it.id == association.especeId } }
                    .sortedBy { it.id }

                ActivityTypeCard(
                    activityType = activityType,
                    associatedEspeces = associatedEspeces,
                    secondaryColor = secondaryColor,
                    onDeleteActivityType = { activityToDelete = it },
                    onModifyActivityType = { onModifyActivityType(it) }
                )
            }
        }

        activityToDelete?.let { activity ->
            ConfirmationDialog(
                title = "Confirmer la suppression",
                message = "Voulez-vous vraiment supprimer le type d'activité \"${activity.name}\" ?",
                onConfirm = {
                    activityViewModel.deleteActivityType(activity)
                    activityToDelete = null
                },
                onDismiss = { activityToDelete = null }
            )
        }
    }
}

/**
 * Affiche une carte pour un type d'activité avec ses espèces associées.
 * @param activityType Type d'activité à afficher
 * @param associatedEspeces Liste des espèces associées à ce type d'activité
 * @param secondaryColor Couleur de fond de la carte
 * @param onDeleteActivityType Fonction à appeler lors de la suppression du type d'activité
 * @param onModifyActivityType Fonction à appeler lors de la modification du type d'activité
 */
@Composable
fun ActivityTypeCard(
    activityType: ActivityType,
    associatedEspeces: List<Espece>,
    secondaryColor: Color,
    onDeleteActivityType: (ActivityType) -> Unit,
    onModifyActivityType: (ActivityType) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .background(secondaryColor)
                .padding(16.dp)
        ) {
            // Nom de l'activité & boutons d'action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activityType.name,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onModifyActivityType(activityType) } // Modif
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Modifier",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = { onDeleteActivityType(activityType) } // Suppression
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Supprimer",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = 1.dp,
                color = Color.White.copy(alpha = 0.5f)
            )

            // La liste des espèces associées
            Text(
                text = "Espèces associées :",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (associatedEspeces.isNotEmpty()) {
                associatedEspeces.forEach { espece ->
                    Text(
                        text = "- ${espece.name}",
                        fontSize = 14.sp,
                        color = Color.White,
                        modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                    )
                }
            } else {
                Text(
                    text = "Aucune espèce associée.",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                )
            }
        }
    }
}

/**
 * Affiche une boîte de dialogue de confirmation avec un titre, un message et des boutons de confirmation et d'annulation.
 * @param title Titre de la boîte de dialogue
 * @param message Message de la boîte de dialogue
 * @param onConfirm Fonction à appeler lors de la confirmation
 * @param onDismiss Fonction à appeler lors de l'annulation
 */
@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(text = title, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = { Text(text = message, fontSize = 16.sp) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Confirmer")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}