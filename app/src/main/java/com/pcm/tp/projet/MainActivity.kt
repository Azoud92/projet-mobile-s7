package com.pcm.tp.projet

import AppPreferences
import android.content.Context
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RunCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pcm.tp.projet.data.Animal
import com.pcm.tp.projet.data.Espece
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.ui.theme.ProjetTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: AnimalViewModel
    private var imageUri by mutableStateOf<Uri?>(null)

    private lateinit var preferences: AppPreferences

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        imageUri = uri
    }
    private lateinit var activityViewModel: ActivityViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        preferences = (application as MyApplication).preferences

        enableEdgeToEdge()
        val application = application as MyApplication
        val animalDao = application.database.animalDao()
        val activityDao = application.database.activityDao()

        val viewModelFactory = AnimalViewModelFactory(animalDao)
        viewModel = ViewModelProvider(this, viewModelFactory)[AnimalViewModel::class.java]

        val activityViewModelFactory = ActivityViewModelFactory(activityDao)
        activityViewModel = ViewModelProvider(this, activityViewModelFactory)[ActivityViewModel::class.java]

        CoroutineScope(Dispatchers.Main).launch {
            viewModel.initEspeces()
            val especes = animalDao.getAllEspeces()
            activityViewModel.initDefaultActivityTypes(especes)
        }

        setContent {
            ProjetTheme(
                primaryColor = preferences.primaryColor,
                secondaryColor = preferences.secondaryColor
            ) {
                InitEcran(viewModel, pickImageLauncher, imageUri, activityViewModel) { imageUri = it }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setContent {
            ProjetTheme(
                primaryColor = preferences.primaryColor,
                secondaryColor = preferences.secondaryColor
            ) {
                InitEcran(viewModel, pickImageLauncher, imageUri, activityViewModel) { imageUri = it }
            }
        }
    }
}

@Composable
fun InitEcran(
    viewModel: AnimalViewModel,
    pickImageLauncher: ActivityResultLauncher<String>,
    imageUri: Uri?,
    activityViewModel: ActivityViewModel,
    setImageUri: (Uri?) -> Unit
) {
    val context = LocalContext.current
    val preferences = (context.applicationContext as MyApplication).preferences

    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            NavBar(navController)
        }
    ) { paddingValues ->
        NavHost(navController, startDestination = "Animaux", modifier = Modifier.padding(paddingValues)) {
            composable("Animaux") {
                activityViewModel.loadActivities()
                EcranAccueil(
                    viewModel = viewModel,
                    pickImageLauncher = pickImageLauncher,
                    imageUri = imageUri,
                    setImageUri = setImageUri,
                    navController = navController
                )
            }
            composable("Activités") {
                activityViewModel.loadActivities()
                ActivitiesScreen(preferences, activityViewModel.activities.collectAsState().value)
            }
            composable("Paramètres") {
                SettingsScreen(preferences)
            }
            composable("AnimalDetails/{animalId}") { backStackEntry ->
                val animalId = backStackEntry.arguments?.getString("animalId")?.toInt() ?: -1
                AnimalDetailsScreen(
                    animalId = animalId,
                    viewModel = viewModel,
                    activityViewModel = activityViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}


@Composable
fun NavBar(navController: NavHostController) {
    val customColors = LocalCustomColors.current
    val tabs = listOf(
        "Animaux" to Icons.Default.Pets,
        "Activités" to Icons.Default.RunCircle,
        "Paramètres" to Icons.Default.Settings
    )
    NavigationBar(
        containerColor = customColors.secondary,
        contentColor = customColors.primary
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        tabs.forEach { (text, icon) ->
            NavigationBarItem(
                icon = { Icon(icon, contentDescription = text) },
                label = { Text(text, color = customColors.primary) },
                selected = currentRoute == text,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = customColors.secondary,
                    unselectedIconColor = customColors.primary,
                    indicatorColor = customColors.primary
                ),
                onClick = {
                    navController.navigate(text) {
                        launchSingleTop = true
                        popUpTo("Animaux")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranAccueil(
    viewModel: AnimalViewModel,
    pickImageLauncher: ActivityResultLauncher<String>,
    imageUri: Uri?,
    setImageUri: (Uri?) -> Unit,
    navController: NavHostController
) {
    val customColors = LocalCustomColors.current

    val animaux by viewModel.animals.collectAsState(initial = emptyList())
    val especes by viewModel.especes.collectAsState(initial = emptyList())
    var showDialog by remember { mutableStateOf(false) }

    fun resetImageUri() {
        setImageUri(null)
    }

    if (showDialog) {
        AnimalInputDialog(
            onDismiss = { showDialog = false },
            onAdd = { nom, especeId, dateNaissance, photoPath ->
                val newAnimal = Animal(
                    nom = nom,
                    especeId = especeId,
                    dateNaissance = dateNaissance,
                    photo = photoPath
                )
                viewModel.addAnimal(newAnimal)
                showDialog = false
            },
            onAddEspece = { especeName ->
                viewModel.addEspece(especeName)
            },
            pickImageLauncher = pickImageLauncher,
            imageUri = imageUri,
            resetImageUri = ::resetImageUri,
            availableEspeces = especes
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
                title = { Text("Gestion Des Animaux") }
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
            Text("Mes Animaux", style = MaterialTheme.typography.headlineMedium, color = customColors.secondary)

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(animaux) { animal ->
                    val especeName = especes.find { it.id == animal.especeId }?.name ?: "Espèce inconnue"
                    AnimalItem(
                        animal = animal,
                        especeName = especeName,
                        onDelete = { viewModel.deleteAnimal(it) },
                        onClick = { navController.navigate("AnimalDetails/${animal.id}") }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalInputDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Int, Long, String?) -> Unit,
    onAddEspece: suspend (String) -> Int,
    pickImageLauncher: ActivityResultLauncher<String>,
    imageUri: Uri?,
    resetImageUri: () -> Unit,
    availableEspeces: List<Espece>
) {
    var nom by remember { mutableStateOf("") }
    var especeId by remember { mutableStateOf<Int?>(null) }
    var customEspece by remember { mutableStateOf("") }
    var isCustomEspece by remember { mutableStateOf(false) }
    var dateNaissance by remember { mutableStateOf<Long?>(null) }
    var dateNaissanceString by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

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
                "Ajouter un Animal",
                color = customColors.primary,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(modifier = Modifier.padding(16.dp)) {
                // Champ Nom
                TextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Nom", color = customColors.primary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.textFieldColors(
                        containerColor = customColors.secondary.copy(alpha = 0.1f),
                        focusedIndicatorColor = customColors.primary,
                        unfocusedIndicatorColor = customColors.primary,
                        cursorColor = customColors.primary,
                        focusedTextColor = customColors.primary,
                        unfocusedTextColor = customColors.primary,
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
                        colors = TextFieldDefaults.textFieldColors(
                            containerColor = customColors.secondary.copy(alpha = 0.1f),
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
                        colors = TextFieldDefaults.textFieldColors(
                            containerColor = customColors.secondary.copy(alpha = 0.1f),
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
                    val calendrier = Calendar.getInstance().apply { timeInMillis = date }
                    dateNaissanceString = "${calendrier.get(Calendar.DAY_OF_MONTH)}/${calendrier.get(Calendar.MONTH) + 1}/${calendrier.get(Calendar.YEAR)}"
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
                imageUri?.let {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .background(customColors.secondary.copy(alpha = 0.3f))
                            .padding(8.dp)
                    ) {
                        val source = ImageDecoder.createSource(context.contentResolver, it)
                        val bitmap = ImageDecoder.decodeBitmap(source)
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Aperçu de l'image",
                            modifier = Modifier
                                .fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        if (nom.isNotBlank() && (especeId != null || customEspece.isNotBlank()) && dateNaissance != null) {
                            val finalEspeceId = if (isCustomEspece) {
                                onAddEspece(customEspece)
                            } else {
                                especeId!!
                            }
                            val photoFileName = imageUri?.let {
                                saveImg(context, it, "${nom}_${System.currentTimeMillis()}.jpg")
                            }
                            withContext(Dispatchers.Main) {
                                onAdd(nom, finalEspeceId, dateNaissance!!, photoFileName)
                                resetImageUri()
                                onDismiss()
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = customColors.primary)
            ) {
                Text("Ajouter", color = customColors.secondary)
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


@Composable
fun DatePickerButton(context: Context, onDateSelected: (Long) -> Unit) {
    val calendrier = Calendar.getInstance()
    val annee = calendrier.get(Calendar.YEAR)
    val mois = calendrier.get(Calendar.MONTH)
    val jour = calendrier.get(Calendar.DAY_OF_MONTH)

    val customColors = LocalCustomColors.current

    val datePickerDialog = remember {
        android.app.DatePickerDialog(context, { _, selectedYear, selectedMonth, selectedDay ->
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

@Composable
fun AnimalItem(
    animal: Animal,
    especeName: String,
    onDelete: (Animal) -> Unit,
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
            IconButton(onClick = { onDelete(animal) }) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer", tint = customColors.primary)
            }
        }
    }
}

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

