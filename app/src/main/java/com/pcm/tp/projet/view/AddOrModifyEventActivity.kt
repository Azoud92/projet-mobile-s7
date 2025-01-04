package com.pcm.tp.projet.view

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.pcm.tp.projet.MyApplication
import com.pcm.tp.projet.data.table.Activity
import com.pcm.tp.projet.data.table.ActivityType
import com.pcm.tp.projet.data.table.NullableActivityTypeSaver
import com.pcm.tp.projet.model.NotificationWorker
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.viewmodel.ActivityViewModel
import com.pcm.tp.projet.viewmodel.ActivityViewModelFactory
import com.pcm.tp.projet.viewmodel.AnimalViewModel
import com.pcm.tp.projet.viewmodel.AnimalViewModelFactory
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Activité d'ajout d'événements.
 * Permet d'ajouter des activités pour un animal à une date donnée.
 * @constructor Crée l'activité.
 */
class AddOrModifyEventActivity : ComponentActivity() {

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

        setContent {
            val activityId = intent.getIntExtra("activityId", -1) // Récupération de l'activité ID (-1 si non défini)
            val selectedDate = intent.getLongExtra("selectedDate", System.currentTimeMillis())
            val primaryColor = intent.getIntExtra("primaryColor", LocalCustomColors.current.primary.toArgb())
            val secondaryColor = intent.getIntExtra("secondaryColor", LocalCustomColors.current.secondary.toArgb())
            val globalNotifsEnabled = intent.getBooleanExtra("globalsNotifsEnabled", false)

            val animals by animalViewModel.animals.collectAsState(initial = emptyList())
            val especes by animalViewModel.especes.collectAsState(initial = emptyList())
            var animalsWithEspeces by remember { mutableStateOf(emptyList<Pair<Int, String>>()) }

            // Récupération de l'activité si activityId est valide
            val existingActivity by activityViewModel.getActivityByIdFlow(activityId).collectAsState(initial = null)

            LaunchedEffect(existingActivity, animals, especes) {
                if (existingActivity != null && animals.isNotEmpty() && especes.isNotEmpty()) {
                    // Préremplissage de l'animal sélectionné
                    val selectedAnimalId = existingActivity?.animalId
                    val animal = animals.find { it.id == selectedAnimalId }
                    val especeId = animal?.especeId

                    if (especeId != null) {
                        activityViewModel.getActivityTypesForEspece(especeId)
                    }
                }

                if (animals.isNotEmpty() && especes.isNotEmpty()) {
                    animalsWithEspeces = animals.map { animal ->
                        val espece = especes.find { it.id == animal.especeId }?.name ?: ""
                        animal.id to "${animal.nom} ($espece)"
                    }
                }
            }

            AddOrModifyEventScreen(
                selectedDate = selectedDate,
                animalsWithEspeces = animalsWithEspeces,
                onAnimalSelected = { animalId ->
                    val animal = animals.find { it.id == animalId }
                    val especeId = animal?.especeId
                    especeId?.let {
                        activityViewModel.getActivityTypesForEspece(it)
                    }
                },
                activityTypes = activityViewModel.activityTypes.collectAsState(initial = emptyList()).value,
                onConfirm = { activity, enableNotifications, selectedAnimal, selectedActivityType ->
                    activityViewModel.viewModelScope.launch {
                        val animalName = selectedAnimal?.second ?: "Animal"
                        val activityTypeName = selectedActivityType?.name ?: "Type d'activité"

                        existingActivity?.let {
                            activityViewModel.deleteActivity(
                                context = this@AddOrModifyEventActivity,
                                workManagerId = it.workManagerId,
                                activity = it
                            )
                        }

                        val notificationId = if (enableNotifications) {
                            scheduleNotification(
                                this@AddOrModifyEventActivity,
                                activity,
                                globalNotifsEnabled,
                                animalName,
                                activityTypeName
                            )
                        } else {
                            null
                        }

                        val updatedActivity = activity.copy(workManagerId = notificationId?.toString())

                        activityViewModel.addActivity(updatedActivity)
                        finish()
                    }
                },
                onCancel = {
                    finish()
                },
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                existingActivity = existingActivity,
                activityViewModel = activityViewModel,
                animalViewModel = animalViewModel,
                globalsNotifsEnabled = globalNotifsEnabled,
                onFinish = {
                    finish()
                }
            )
        }
    }
}

/**
 * Interface d'ajout / modification d'événements. Permet de spécifier les informations d'une activité à ajouter / modifier.
 * @param selectedDate Date sélectionnée.
 * @param animalsWithEspeces Liste des animaux avec leur espèce.
 * @param onAnimalSelected Callback lorsqu'un animal est sélectionné.
 * @param activityTypes Liste des types d'activités.
 * @param onConfirm Callback lors de la confirmation de l'ajout / modification.
 * @param onCancel Callback lors de l'annulation de l'ajout / modification.
 * @param primaryColor Couleur primaire.
 * @param secondaryColor Couleur secondaire.
 * @param existingActivity Activité existante pour modification
 * @param activityViewModel ViewModel des activités.
 * @param animalViewModel ViewModel des animaux..
 * @param globalsNotifsEnabled Indique si les notifications globales sont activées.
 * @param onFinish Callback lors de la fin de l'ajout / modification.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrModifyEventScreen(
    selectedDate: Long,
    animalsWithEspeces: List<Pair<Int, String>>,
    onAnimalSelected: (Int) -> Unit,
    activityTypes: List<ActivityType>,
    onConfirm: (Activity, Boolean, Pair<Int, String>?, ActivityType?) -> Unit,
    onCancel: () -> Unit,
    primaryColor: Int,
    secondaryColor: Int,
    existingActivity: Activity? = null,
    activityViewModel: ActivityViewModel,
    animalViewModel: AnimalViewModel,
    globalsNotifsEnabled: Boolean,
    onFinish: () -> Unit
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    var eventName by rememberSaveable { mutableStateOf("") }
    var schedule by rememberSaveable { mutableStateOf("unique") }
    var startDate by rememberSaveable { mutableLongStateOf(selectedDate) }
    var stopDate by rememberSaveable { mutableLongStateOf(0L) }
    var time by rememberSaveable { mutableLongStateOf(0L) }
    var duration by rememberSaveable { mutableIntStateOf(0) }
    var selectedAnimal by rememberSaveable { mutableStateOf<Pair<Int, String>?>(null) }
    var selectedActivityType by rememberSaveable(stateSaver = NullableActivityTypeSaver) {
        mutableStateOf(null)
    }
    var isScheduleModified by rememberSaveable { mutableStateOf(false) }
    var isStartDateModified by rememberSaveable { mutableStateOf(false) }
    var isTimeModified by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(existingActivity, animalsWithEspeces, activityTypes) {
        if (existingActivity != null) {
            if (eventName.isBlank()) {
                eventName = existingActivity.name
            }
            if (!isScheduleModified) {
                schedule = existingActivity.schedule
            }
            if (!isStartDateModified) {
                startDate = existingActivity.startDate
            }
            if (stopDate == 0L) {
                stopDate = existingActivity.stopDate ?: 0L
            }
            if (!isTimeModified) {
                time = existingActivity.time
            }
            if (duration == 0) {
                duration = existingActivity.duration.toInt()
            }
            if (selectedAnimal == null) {
                selectedAnimal = animalsWithEspeces.find { it.first == existingActivity.animalId }
            }
            if (selectedActivityType == null) {
                selectedActivityType = activityTypes.find { it.id == existingActivity.activityType }
            }
        }
    }

    val periodicityOptions = listOf("unique", "quotidien", "hebdomadaire")
    val context = LocalContext.current

    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }

    val areNotificationsEnabled = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    var enableNotifications by remember {
        mutableStateOf(existingActivity?.workManagerId != null || areNotificationsEnabled)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        enableNotifications = isGranted
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingActivity != null) "Modifier une activité" else "Ajouter une activité",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(primaryColor)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(secondaryColor),
                )
            )
        },
        floatingActionButton = {
            if (existingActivity != null) {
                FloatingActionButton(
                    onClick = {
                        if (existingActivity.schedule != "unique") {
                            showDeleteOptionsMenu(
                                context = context,
                                onDeleteRecurrence = {
                                    activityViewModel.deleteActivityRecurrence(context, existingActivity.workManagerId, existingActivity.id)
                                    onFinish()
                                },
                                onDeleteDate = {
                                    deleteSingleDate(
                                        activity = existingActivity,
                                        selectedDate = it,
                                        activityViewModel = activityViewModel,
                                        animalViewModel = animalViewModel,
                                        context = context,
                                        globalsNotifsEnabled = globalsNotifsEnabled
                                    )
                                    onFinish()
                                },
                                activity = existingActivity
                            )
                        }
                        else {
                            activityViewModel.deleteActivity(context, existingActivity.workManagerId, existingActivity)
                            onFinish()
                        }
                    },
                    containerColor = Color(secondaryColor)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Supprimer l'activité",
                        tint = Color(primaryColor)
                    )
                }
            }
        },
        containerColor = Color(primaryColor),
        bottomBar = {
            // Boutons Annuler et Confirmer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(secondaryColor)
                    )
                ) {
                    Text("Annuler", color = Color(primaryColor))
                }

                Spacer(modifier = Modifier.width(16.dp))

                Button(
                    onClick = {
                        // Validation des champs
                        if (eventName.isBlank()) {
                            snackbarMessage = "Le nom de l'activité est requis."
                            snackbarVisible = true
                            return@Button
                        }
                        if (selectedAnimal == null) {
                            snackbarMessage = "Veuillez sélectionner un animal."
                            snackbarVisible = true
                            return@Button
                        }
                        if (selectedActivityType == null) {
                            snackbarMessage = "Veuillez sélectionner un type d'activité."
                            snackbarVisible = true
                            return@Button
                        }
                        if (duration <= 0) {
                            snackbarMessage = "La durée doit être supérieure à 0."
                            snackbarVisible = true
                            return@Button
                        }
                        if (stopDate != 0L && stopDate <= startDate) {
                            snackbarMessage = "La date de fin doit être après la date de début."
                            snackbarVisible = true
                            return@Button
                        }

                        val activity = Activity(
                            name = eventName,
                            schedule = schedule,
                            startDate = startDate,
                            stopDate = if (stopDate != 0L) stopDate else null,
                            time = time,
                            duration = duration.toLong(),
                            animalId = selectedAnimal!!.first,
                            activityType = selectedActivityType!!.id
                        )
                        onConfirm(activity, enableNotifications, selectedAnimal, selectedActivityType)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(secondaryColor)
                    )
                ) {
                    Text("Confirmer", color = Color(primaryColor))
                }

            }
        },
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Nom de l'activité
            TextField(
                value = eventName,
                onValueChange = { eventName = it },
                label = { Text("Nom de l'activité", color = Color(secondaryColor)) },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color(secondaryColor),
                    unfocusedTextColor = Color(secondaryColor),
                    focusedIndicatorColor = Color(primaryColor),
                    unfocusedIndicatorColor = Color(secondaryColor)
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Activer les notifications",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(secondaryColor)
                )
                Switch(
                    checked = enableNotifications,
                    onCheckedChange = { checked ->
                        if (checked && !areNotificationsEnabled) {
                            permissionLauncher.launch(POST_NOTIFICATIONS)
                        } else {
                            enableNotifications = checked
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(primaryColor),
                        uncheckedThumbColor = Color(secondaryColor)
                    )
                )
            }

            Row (
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column (horizontalAlignment = Alignment.CenterHorizontally) {
                    // Date de début
                    val formattedStartDate = Instant.ofEpochMilli(startDate)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .format(dateFormatter)
                    Text(
                        "Date de début : ",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(secondaryColor)
                    )
                    Text(
                        formattedStartDate,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(secondaryColor)
                    )
                    DatePickerButton(
                        context = context,
                        selected = startDate,
                        onSelection = {
                            startDate = it
                            isStartDateModified = true
                        },
                        primaryColor = Color(primaryColor),
                        secondaryColor = Color(secondaryColor)
                    )
                }

                // Heure sélectionnée
                val cal = Calendar.getInstance().apply { timeInMillis = time }
                val formattedTime = String.format(
                    Locale.getDefault(),
                    "%02d:%02d",
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Heure : $formattedTime",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(secondaryColor)
                    )
                    TimePickerButton(
                        context = context,
                        selectedTime = time,
                        onSelection = {
                            time = it
                            isTimeModified = true
                        },
                        primaryColor = Color(primaryColor),
                        secondaryColor = Color(secondaryColor)
                    )
                }
            }

            TextField(
                value = duration.toString(),
                onValueChange = { duration = it.toIntOrNull() ?: 0 },
                label = { Text("Durée (minutes)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color(secondaryColor),
                    unfocusedTextColor = Color(secondaryColor),
                    focusedIndicatorColor = Color(primaryColor),
                    unfocusedIndicatorColor = Color(secondaryColor)
                )
            )

            // Menu déroulant pour sélectionner un animal
            Text(
                "Sélectionner un animal",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(secondaryColor)
            )
            DropdownField(
                items = animalsWithEspeces.map { it.second },
                selected = selectedAnimal?.second ?: "Sélectionner un animal",
                onSelection = { selected ->
                    selectedAnimal = animalsWithEspeces.firstOrNull { it.second == selected }
                    selectedActivityType = null
                    selectedAnimal?.first?.let(onAnimalSelected)
                },
                primaryColor = Color(primaryColor),
                secondaryColor = Color(secondaryColor)
            )

            // Menu déroulant pour sélectionner un type d'activité
            Text(
                "Sélectionner un type d'activité",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(secondaryColor)
            )
            ActivityTypeDropdown(
                activityTypes = if (selectedAnimal != null) activityTypes else emptyList(),
                selected = selectedActivityType,
                onSelection = { selectedActivityType = it },
                primaryColor = Color(primaryColor),
                secondaryColor = Color(secondaryColor)
            )

            // Menu déroulant pour sélectionner la périodicité
            Text(
                "Périodicité",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(secondaryColor)
            )
            DropdownField(
                items = periodicityOptions,
                selected = schedule,
                onSelection = {
                    schedule = it
                    isScheduleModified = true
                    if (it == "unique") stopDate = 0L
                },
                primaryColor = Color(primaryColor),
                secondaryColor = Color(secondaryColor)
            )

            if (schedule != "unique") {
                Column (horizontalAlignment = Alignment.Start) {
                    // Date de fin (optionnelle)
                    val formattedStopDate = if (stopDate != 0L) {
                        Instant.ofEpochMilli(stopDate).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)
                    } else {
                        "Non définie"
                    }
                    Text(
                        "Date de fin de récurrence (facultatif) : ",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(secondaryColor)
                    )
                    Text(
                        formattedStopDate,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(secondaryColor)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DatePickerButton(
                            context = context,
                            selected = if (stopDate != 0L) stopDate else System.currentTimeMillis(),
                            onSelection = { stopDate = it },
                            primaryColor = Color(primaryColor),
                            secondaryColor = Color(secondaryColor)
                        )

                        if (stopDate != 0L) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { stopDate = 0L },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(secondaryColor))
                            ) {
                                Text("Supprimer la date de fin", color = Color(primaryColor))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Menu déroulant pour sélectionner une option.
 * @param items Liste des options.
 * @param selected Option sélectionnée.
 * @param onSelection Callback lorsqu'une option est sélectionnée.
 * @param primaryColor Couleur primaire.
 * @param secondaryColor Couleur secondaire.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownField(
    items: List<String>,
    selected: String,
    onSelection: (String) -> Unit,
    primaryColor: Color,
    secondaryColor: Color
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        TextField(
            value = selected,
            onValueChange = {},
            label = { Text("Sélectionnez une option", color = secondaryColor) },
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
                .clickable { expanded = true },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = secondaryColor.copy(alpha = 0.1f),
                unfocusedContainerColor = secondaryColor.copy(alpha = 0.1f),
                focusedIndicatorColor = primaryColor,
                unfocusedIndicatorColor = secondaryColor,
                focusedTextColor = secondaryColor,
                unfocusedTextColor = secondaryColor
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(secondaryColor)
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item, color = primaryColor) },
                    onClick = {
                        onSelection(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Bouton pour sélectionner une date (avec un picker).
 * @param context Contexte de l'application.
 * @param selected Date sélectionnée.
 * @param onSelection Callback lorsqu'une date est sélectionnée.
 * @param primaryColor Couleur primaire.
 * @param secondaryColor Couleur secondaire.
 */
@Composable
fun DatePickerButton(
    context: Context,
    selected: Long,
    onSelection: (Long) -> Unit,
    primaryColor: Color,
    secondaryColor: Color
) {
    val calendar = Calendar.getInstance().apply { timeInMillis = selected }
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)
    val day = calendar.get(Calendar.DAY_OF_MONTH)

    val datePickerDialog = android.app.DatePickerDialog(
        context,
        { _, selectedYear, selectedMonth, selectedDay ->
            calendar.set(selectedYear, selectedMonth, selectedDay)
            onSelection(calendar.timeInMillis)
        },
        year,
        month,
        day
    )

    Button(
        onClick = { datePickerDialog.show() },
        colors = ButtonDefaults.buttonColors(
            containerColor = secondaryColor
        )
    ){
        Text("Sélectionner la date", color = primaryColor)
    }
}

/**
 * Bouton pour sélectionner l'heure (avec un picker).
 * @param context Contexte de l'application.
 * @param selectedTime Heure sélectionnée.
 * @param onSelection Callback lorsqu'une heure est sélectionnée.
 * @param primaryColor Couleur primaire.
 * @param secondaryColor Couleur secondaire.
 */
@Composable
fun TimePickerButton(
    context: Context,
    selectedTime: Long,
    onSelection: (Long) -> Unit,
    primaryColor: Color,
    secondaryColor: Color
) {
    val cal = Calendar.getInstance().apply {
        timeInMillis = selectedTime
    }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)

    val timePickerDialog = android.app.TimePickerDialog(
        context,
        { _, selectedHour, selectedMinute ->
            cal.set(Calendar.HOUR_OF_DAY, selectedHour)
            cal.set(Calendar.MINUTE, selectedMinute)
            onSelection(cal.timeInMillis)
        },
        hour,
        minute,
        true
    )

    Button(
        onClick = { timePickerDialog.show() },
        colors = ButtonDefaults.buttonColors(
            containerColor = secondaryColor
        )
    ) {
        Text("Sélectionner l'heure", color = primaryColor)
    }
}

/**
 * Menu déroulant pour sélectionner un type d'activité.
 * @param activityTypes Liste des types d'activités.
 * @param selected Type d'activité sélectionné.
 * @param onSelection Callback lorsqu'un type d'activité est sélectionné.
 * @param primaryColor Couleur primaire.
 * @param secondaryColor Couleur secondaire.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityTypeDropdown(
    activityTypes: List<ActivityType>,
    selected: ActivityType?,
    onSelection: (ActivityType) -> Unit,
    primaryColor: Color,
    secondaryColor: Color
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },

    ) {
        TextField(
            value = selected?.name ?: "Sélectionner un type d'activité",
            onValueChange = {},
            label = { Text("Type d'activité", color = secondaryColor) },
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
                .clickable { expanded = true },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = secondaryColor.copy(alpha = 0.1f),
                unfocusedContainerColor = secondaryColor.copy(alpha = 0.1f),
                focusedIndicatorColor = primaryColor,
                unfocusedIndicatorColor = secondaryColor,
                focusedTextColor = secondaryColor,
                unfocusedTextColor = secondaryColor
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(secondaryColor)
        ) {
            activityTypes.forEach { activityType ->
                DropdownMenuItem(
                    text = { Text(activityType.name, color = primaryColor) },
                    onClick = {
                        onSelection(activityType)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Planifie une notification pour une activité.
 * @param context Contexte de l'application.
 * @param activity Activité à planifier.
 * @param globalsNotifsEnabled Indique si les notifications globales sont activées.
 * @param animalName Nom de l'animal.
 * @param activityTypeName Nom du type d'activité.
 * @return Identifiant de la notification planifiée.
 */
fun scheduleNotification(
    context: Context,
    activity: Activity,
    globalsNotifsEnabled: Boolean,
    animalName: String,
    activityTypeName: String
): UUID? {
    val workManager = WorkManager.getInstance(context)

    val now = System.currentTimeMillis()
    val startTime = activity.startDate + activity.time

    if (startTime < now) return null

    val data = workDataOf(
        "activityType" to activityTypeName,
        "animalName" to animalName,
        "activityName" to activity.name,
        "duration" to activity.duration,
        "stopDate" to (activity.stopDate ?: 0L),
        "globalsNotifsEnabled" to globalsNotifsEnabled
    )

    return when (activity.schedule) {
        "unique" -> {
            val delay = startTime - now
            val request = OneTimeWorkRequestBuilder<NotificationWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()
            workManager.enqueue(request)
            request.id
        }
        "quotidien" -> {
            val intervalMillis = TimeUnit.DAYS.toMillis(1)
            createPeriodicNotification(workManager, startTime, intervalMillis, data)
        }
        "hebdomadaire" -> {
            val intervalMillis = TimeUnit.DAYS.toMillis(7)
            createPeriodicNotification(workManager, startTime, intervalMillis, data)
        }
        else -> null
    }
}

/**
 * Crée une notification périodique.
 * @param workManager Gestionnaire de tâches.
 * @param startTime Date de début.
 * @param intervalMillis Intervalle de répétition.
 * @param data Données de la notification.
 * @return Identifiant de la notification planifiée.
 */
private fun createPeriodicNotification(
    workManager: WorkManager,
    startTime: Long,
    intervalMillis: Long,
    data: Data
): UUID? {
    val delay = startTime - System.currentTimeMillis()
    if (delay <= 0) return null

    val request = PeriodicWorkRequestBuilder<NotificationWorker>(
        intervalMillis,
        TimeUnit.MILLISECONDS
    )
        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
        .setInputData(data)
        .build()

    workManager.enqueue(request)
    return request.id
}