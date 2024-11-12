package com.pcm.tp.projet

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.pcm.tp.projet.data.Animal
import com.pcm.tp.projet.ui.theme.ProjetTheme

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: AnimalViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val application = application as MyApplication
        val animalDao = application.database.animalDao()
        val viewModelFactory = AnimalViewModelFactory(animalDao)
        viewModel = ViewModelProvider(this, viewModelFactory).get(AnimalViewModel::class.java)
        setContent {
            ProjetTheme {
                InitEcran(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setContent {
            ProjetTheme {
                InitEcran(viewModel)
            }
        }
    }
}




@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranAccueil(viewModel: AnimalViewModel, context : Context, backgroundColor: Color, fontSize: Float) {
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
        },
        topBar = {
            TopAppBar(
                title = { Text("Mes Animaux") },
                actions = {
                    IconButton(onClick = {
                        context.startActivity(Intent(context, SettingsActivity::class.java))
                    }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(backgroundColor)
                .padding(16.dp)
        ) {
            Text("Mes Animaux", style = MaterialTheme.typography.headlineMedium)

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(animaux) { animal ->
                    AnimalItem(animal = animal, onDelete = { viewModel.deleteAnimal(it) }, fontSize = fontSize)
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
    val especes = listOf("Chien", "Chat", "Hamster", "Poisson", "Autre")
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
fun AnimalItem(animal: Animal, onDelete: (Animal) -> Unit, fontSize: Float) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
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
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSize.sp),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = animal.espece,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = fontSize.sp),
                modifier = Modifier.padding(end = 8.dp)
            )
            IconButton(onClick = { onDelete(animal) }) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer")
            }
        }
    }
}

@Composable
fun InitEcran(viewModel: AnimalViewModel) {
    var backgroundColor by remember { mutableStateOf(Color.White) }
    var fontSize by remember { mutableStateOf(16f) }

    val sharedPreferences = LocalContext.current.getSharedPreferences("settings", Context.MODE_PRIVATE)
    backgroundColor = Color(sharedPreferences.getInt("backgroundColor", Color.White.toArgb()))
    fontSize = sharedPreferences.getFloat("fontSize", 16f)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        EcranAccueil(viewModel, LocalContext.current, backgroundColor, fontSize)
    }
}

