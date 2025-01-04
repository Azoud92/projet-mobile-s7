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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.pcm.tp.projet.data.table.ActivityType
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.viewmodel.ActivityViewModel
import com.pcm.tp.projet.viewmodel.ActivityViewModelFactory
import com.pcm.tp.projet.viewmodel.AnimalViewModel
import com.pcm.tp.projet.viewmodel.AnimalViewModelFactory
import kotlinx.coroutines.launch

/**
 * Activité pour ajouter ou modifier un type d'activité.
 */
class AddOrModifyActivityTypeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val application = application as MyApplication
        val animalDao = application.database.animalDao()
        val animalViewModelFactory = AnimalViewModelFactory(animalDao)
        val animalViewModel = ViewModelProvider(this, animalViewModelFactory)[AnimalViewModel::class.java]

        val activityDao = application.database.activityDao()
        val activityViewModelFactory = ActivityViewModelFactory(activityDao)
        val activityViewModel = ViewModelProvider(this, activityViewModelFactory)[ActivityViewModel::class.java]

        val activityTypeId = intent.getIntExtra("activityTypeId", -1)

        setContent {
            val primaryColor = intent.getIntExtra("primaryColor", LocalCustomColors.current.primary.toArgb())
            val secondaryColor = intent.getIntExtra("secondaryColor", LocalCustomColors.current.secondary.toArgb())
            AddOrModifyActivityTypeScreen(
                primaryColor = Color(primaryColor),
                secondaryColor = Color(secondaryColor),
                animalViewModel = animalViewModel,
                activityViewModel = activityViewModel,
                activityTypeId = if (activityTypeId != -1) activityTypeId else null,
                onCancel = { finish() },
                onConfirm = { activityTypeName, selectedEspeces ->
                    val activityType = if (activityTypeId != -1) {
                        ActivityType(
                            id = activityTypeId,
                            name = activityTypeName
                        )
                    } else {
                        ActivityType(
                            name = activityTypeName
                        )
                    }

                    activityViewModel.viewModelScope.launch {
                        activityViewModel.saveOrUpdateActivityType(activityType, selectedEspeces)
                        setResult(RESULT_OK)
                        finish()
                    }
                }
            )
        }
    }
}

/**
 * Écran pour ajouter ou modifier un type d'activité.
 * @param primaryColor Couleur primaire de l'application.
 * @param secondaryColor Couleur secondaire de l'application.
 * @param animalViewModel ViewModel pour les animaux.
 * @param activityViewModel ViewModel pour les activités.
 * @param activityTypeId ID du type d'activité à modifier, null pour un ajout.
 * @param onCancel Fonction à appeler lors de l'annulation.
 * @param onConfirm Fonction à appeler lors de la confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrModifyActivityTypeScreen(
    primaryColor: Color,
    secondaryColor: Color,
    animalViewModel: AnimalViewModel,
    activityViewModel: ActivityViewModel,
    activityTypeId: Int?,
    onCancel: () -> Unit,
    onConfirm: (String, List<Int>) -> Unit
) {
    val especes = animalViewModel.especes.collectAsState(initial = emptyList())
    val especeActivityTypesAssoc = activityViewModel.especeActivityTypesAssociations.collectAsState(initial = emptyList())
    val activityTypes = activityViewModel.activityTypes.collectAsState(initial = emptyList())

    val activityName = rememberSaveable { mutableStateOf("") }
    val selectedEspeces = rememberSaveable {
        mutableStateOf(especes.value.associate { it.id to false })
    }

    // On préremplit les champs si on est en modification
    LaunchedEffect(activityTypeId, activityTypes.value, especeActivityTypesAssoc.value) {
        if (activityTypeId != null) {
            val activityType = activityTypes.value.find { it.id == activityTypeId }
            activityName.value = activityType?.name ?: ""
            val associatedEspecesIds = especeActivityTypesAssoc.value
                .filter { it.activityTypeId == activityTypeId }
                .map { it.especeId }
            selectedEspeces.value = especes.value.associate { it.id to associatedEspecesIds.contains(it.id) }
        }
    }

    val expanded = remember { mutableStateOf(false) }
    val snackbarVisible = remember { mutableStateOf(false) }
    val snackbarMessage = remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (activityTypeId != null) "Modification d'un type d'activité" else "Ajout d'un type d'activité",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = secondaryColor
                )
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { onCancel() },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = secondaryColor)
                ) {
                    Text("Annuler", color = primaryColor)
                }
                Button(
                    onClick = {
                        if (activityName.value.isBlank()) {
                            snackbarMessage.value = "Le nom du type d'activité est requis."
                            snackbarVisible.value = true
                            return@Button
                        }

                        if (selectedEspeces.value.values.none { it }) {
                            snackbarMessage.value = "Veuillez sélectionner au moins une espèce."
                            snackbarVisible.value = true
                            return@Button
                        }

                        if (activityTypeId == null && activityTypes.value.any { it.name == activityName.value }) {
                            snackbarMessage.value = "Le nom du type d'activité existe déjà."
                            snackbarVisible.value = true
                            return@Button
                        }

                        onConfirm(
                            activityName.value,
                            selectedEspeces.value.filterValues { it }.keys.toList()
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = secondaryColor)
                ) {
                    Text("Confirmer", color = primaryColor)
                }
            }
        },
        containerColor = primaryColor,
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Nom du type d'activité
            TextField(
                value = activityName.value,
                onValueChange = { activityName.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                placeholder = { Text("Nom du type d'activité") }
            )

            // Liste déroulante pour les espèces
            Text(
                text = "Choix des espèces :",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Column {
                Button(
                    onClick = { expanded.value = !expanded.value },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = secondaryColor)
                ) {
                    Text(text = "Sélectionnez les espèces associées", color = primaryColor)
                }

                DropdownMenu(
                    expanded = expanded.value,
                    onDismissRequest = { expanded.value = false }
                ) {
                    especes.value.forEach { espece ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = espece.name,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Checkbox(
                                checked = selectedEspeces.value[espece.id] ?: false,
                                onCheckedChange = {
                                    selectedEspeces.value = selectedEspeces.value.toMutableMap().apply {
                                        this[espece.id] = it
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Snackbar pour les messages d'erreur
            if (snackbarVisible.value) {
                Snackbar(
                    action = {
                        Button(onClick = { snackbarVisible.value = false },
                            colors = ButtonDefaults.buttonColors(containerColor = secondaryColor)) {
                            Text("OK", color = primaryColor)
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(snackbarMessage.value, color = primaryColor)
                }
            }
        }
    }
}
