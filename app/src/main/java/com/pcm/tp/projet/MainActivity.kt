package com.pcm.tp.projet

import android.content.Context
import android.content.Intent
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.pcm.tp.projet.data.Animal
import com.pcm.tp.projet.ui.theme.ProjetTheme
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: AnimalViewModel
    private var imageUri by mutableStateOf<Uri?>(null)

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        imageUri = uri
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val application = application as MyApplication
        val animalDao = application.database.animalDao()
        val viewModelFactory = AnimalViewModelFactory(animalDao)
        viewModel = ViewModelProvider(this, viewModelFactory).get(AnimalViewModel::class.java)
        setContent {
            ProjetTheme {
                InitEcran(viewModel, pickImageLauncher, imageUri, { imageUri = it })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setContent {
            ProjetTheme {
                InitEcran(viewModel, pickImageLauncher, imageUri, { imageUri = it })
            }
        }
    }
}

@Composable
fun InitEcran(viewModel: AnimalViewModel, pickImageLauncher: ActivityResultLauncher<String>, imageUri: Uri?, setImageUri: (Uri?) -> Unit) {
    var backgroundColor by remember { mutableStateOf(Color.White) }
    var fontSize by remember { mutableStateOf(16f) }

    val sharedPreferences = LocalContext.current.getSharedPreferences("settings", Context.MODE_PRIVATE)
    backgroundColor = Color(sharedPreferences.getInt("backgroundColor", Color.White.toArgb()))
    fontSize = sharedPreferences.getFloat("fontSize", 16f)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        EcranAccueil(viewModel, LocalContext.current, backgroundColor, fontSize, pickImageLauncher, imageUri, setImageUri)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranAccueil(viewModel: AnimalViewModel, context : Context, backgroundColor: Color, fontSize: Float, pickImageLauncher: ActivityResultLauncher<String>, imageUri: Uri?, setImageUri: (Uri?) -> Unit) {
    val animaux by viewModel.animals.collectAsState(initial = emptyList())
    var showDialog by remember { mutableStateOf(false) }

    fun resetImageUri() {
        setImageUri(null)
    }

    if (showDialog) {
        AnimalInputDialog(
            onDismiss = { showDialog = false },
            onAdd = { nom, espece, dateNaissance ->
                val newAnimal = Animal(nom = nom, espece = espece, dateNaissance = dateNaissance, photo = imageUri?.toString())
                viewModel.addAnimal(newAnimal)
                showDialog = false
            },
            pickImageLauncher = pickImageLauncher,
            imageUri = imageUri,
            resetImageUri = ::resetImageUri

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
fun AnimalInputDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Long) -> Unit,
    pickImageLauncher: ActivityResultLauncher<String>,
    imageUri: Uri?,
    resetImageUri: () -> Unit
) {
    var nom by remember { mutableStateOf("") }
    var espece by remember { mutableStateOf("") }
    var customEspece by remember { mutableStateOf("") }
    var dateNaissance by remember { mutableStateOf<Long?>(null) }
    var dateNaissanceString by remember { mutableStateOf("") }
    val especes = listOf("Chien", "Chat", "Hamster", "Poisson", "Autre")
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = {
            resetImageUri()
            onDismiss()
        },
        title = { Text("Ajouter un Animal") },
        text = {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                TextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Nom") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = customEspece,
                        onValueChange = { customEspece = it },
                        label = { Text("Autre espèce") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                Text("Date de Naissance")
                DatePickerButton(context) { date ->
                    dateNaissance = date
                    val calendrier = Calendar.getInstance().apply { timeInMillis = date }
                    dateNaissanceString = "${calendrier.get(Calendar.DAY_OF_MONTH)}/${calendrier.get(Calendar.MONTH) + 1}/${calendrier.get(Calendar.YEAR)}"
                }
                if (dateNaissanceString.isNotEmpty()) {
                    Text("Date sélectionnée: $dateNaissanceString")
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Photo")
                Button(onClick = { pickImageLauncher.launch("image/*") }) {
                    Text("Sélectionner une photo")
                }
                imageUri?.let {
                    Spacer(modifier = Modifier.height(16.dp))
                    val source = ImageDecoder.createSource(context.contentResolver, it)
                    val bitmap = ImageDecoder.decodeBitmap(source)
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Aperçu de l'image",
                        modifier = Modifier
                            .size(100.dp)
                            .padding(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val finalEspece = if (espece == "Autre" && customEspece.isNotBlank()) customEspece else espece
                if (nom.isNotBlank() && finalEspece.isNotBlank() && dateNaissance != null) {
                    onAdd(nom, finalEspece, dateNaissance!!)
                    resetImageUri()
                }
            }) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            Button(onClick = {
                resetImageUri()
                onDismiss()
            }) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun DatePickerButton(context: Context, onDateSelected: (Long) -> Unit) {
    val calendrier = Calendar.getInstance()
    val annee = calendrier.get(Calendar.YEAR)
    val mois = calendrier.get(Calendar.MONTH)
    val jour = calendrier.get(Calendar.DAY_OF_MONTH)

    val datePickerDialog = remember {
        android.app.DatePickerDialog(context, { _, selectedYear, selectedMonth, selectedDay ->
            calendrier.set(selectedYear, selectedMonth, selectedDay)
            onDateSelected(calendrier.timeInMillis)
        }, annee, mois, jour).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }
    }

    Button(onClick = { datePickerDialog.show() }) {
        Text("Sélectionner la date")
    }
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



