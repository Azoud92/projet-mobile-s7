package com.pcm.tp.projet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.pcm.tp.projet.data.Animal
import com.pcm.tp.projet.ui.theme.ProjetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val application = application as MyApplication
        val animalDao = application.database.animalDao()
        val viewModelFactory = AnimalViewModelFactory(animalDao)
        val viewModel: AnimalViewModel = ViewModelProvider(this, viewModelFactory).get(AnimalViewModel::class.java)
        setContent {
            ProjetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EcranAccueil(viewModel)
                }
            }
        }
    }
}

@Composable
fun EcranAccueil(viewModel: AnimalViewModel) {
    val animaux by viewModel.animals.collectAsState(initial = emptyList())
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        AnimalInputDialog(
            onDismiss = { showDialog = false },
            onAdd = { nom, espece ->
                val newAnimal = Animal(nom = nom, espece = espece, photo = null) /* TODO: Ajouter une photo */
                viewModel.addAnimal(newAnimal)
                showDialog = false
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Text("+")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text("Mes Animaux", style = MaterialTheme.typography.headlineMedium)

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(animaux) { animal ->
                    AnimalItem(animal = animal)
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalInputDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var nom by remember { mutableStateOf("") }
    var espece by remember { mutableStateOf("") }
    var customEspece by remember { mutableStateOf("") }
    val especes = listOf("Chien", "Chat", "Hamster", "Poisson", "Oiseau", "Autre")
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter un Animal") },
        text = {
            Column {
                TextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Nom") }
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    TextField(
                        value = espece,
                        onValueChange = { espece = it },
                        label = { Text("Espèce") },
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        especes.forEach { e ->
                            DropdownMenuItem(
                                text = { Text(e) },
                                onClick = {
                                    espece = e
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                if (espece == "Autre") {
                    TextField(
                        value = customEspece,
                        onValueChange = { customEspece = it },
                        label = { Text("Autre espèce") }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val finalEspece = if (espece == "Autre" && customEspece.isNotBlank()) customEspece else espece
                if (nom.isNotBlank() && finalEspece.isNotBlank()) {
                    onAdd(nom, finalEspece)
                }
            }) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}


@Composable
fun AnimalItem(animal: Animal) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(4.dp)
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
                modifier = Modifier.weight(1f)
            )
            Text(
                text = animal.espece,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

