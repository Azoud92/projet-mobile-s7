package com.pcm.tp.projet

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.pcm.tp.projet.data.Activity
import com.pcm.tp.projet.data.ActivityType
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Activité d'ajout d'événements.
 * Permet d'ajouter des activités pour un animal à une date donnée.
 * @constructor Crée l'activité.
 */
class AddEventActivity() : ComponentActivity() {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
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
            val selectedDate = intent.getLongExtra("selectedDate", System.currentTimeMillis())
            val primaryColor = intent.getIntExtra("primaryColor", LocalCustomColors.current.primary.toArgb())
            val secondaryColor = intent.getIntExtra("secondaryColor", LocalCustomColors.current.secondary.toArgb())
            val globalNotifsEnabled = intent.getBooleanExtra("globalsNotifsEnabled", false)

            val animals by animalViewModel.animals.collectAsState(initial = emptyList())
            val especes by animalViewModel.especes.collectAsState(initial = emptyList())
            val animalsWithEspeces = animals.map { animal ->
                val espece = especes.find { it.id == animal.especeId }?.name ?: ""
                animal.id to "${animal.nom} ($espece)"
            }
            AddEventScreen(
                selectedDate = selectedDate,
                animalsWithEspeces = animalsWithEspeces,
                onAnimalSelected = { animalId ->
                    val animal = animals.find { it.id == animalId }
                    val especeId = animal?.especeId
                    especeId?.let {
                        activityViewModel.getActivityTypeForEspece(it)
                    }
                },
                activityTypes = activityViewModel.activityTypes.collectAsState(initial = emptyList()).value,
                onConfirm = { activities, enableNotifications, selectedAnimal, selectedActivityType ->
                    activityViewModel.viewModelScope.launch {
                        val recurrenceGroupId = if (activities.any { it.schedule != "unique" }) {
                            activityDao.getMaxRecurrenceGroupId()?.plus(1) ?: 1
                        } else {
                            null
                        }

                        activities.forEach { activity ->
                            val activityWithGroup = activity.copy(recurrenceGroupId = recurrenceGroupId)
                            activityViewModel.addActivity(activityWithGroup)

                            if (enableNotifications) {
                                val animalName = selectedAnimal?.second ?: "Animal"
                                val activityTypeName = selectedActivityType?.name ?: "Type d'activité"
                                scheduleNotification(
                                    this@AddEventActivity,
                                    activityWithGroup,
                                    globalNotifsEnabled,
                                    animalName,
                                    activityTypeName
                                )
                            }
                        }
                        finish()
                    }
                },
                onCancel = {
                    finish()
                },
                primaryColor = primaryColor,
                secondaryColor = secondaryColor
            )

        }
    }
}

/**
 * Interface d'ajout d'événements. Permet de spécifier les informations d'une activité à ajouter.
 * @param selectedDate Date sélectionnée.
 * @param animalsWithEspeces Liste des animaux avec leur espèce.
 * @param onAnimalSelected Callback lorsqu'un animal est sélectionné.
 * @param activityTypes Liste des types d'activités.
 * @param onConfirm Callback lors de la confirmation de l'ajout.
 * @param onCancel Callback lors de l'annulation de l'ajout.
 * @param primaryColor Couleur primaire.
 * @param secondaryColor Couleur secondaire.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEventScreen(
    selectedDate: Long,
    animalsWithEspeces: List<Pair<Int, String>>,
    onAnimalSelected: (Int) -> Unit,
    activityTypes: List<ActivityType>,
    onConfirm: (List<Activity>, Boolean, Pair<Int, String>?, ActivityType?) -> Unit,
    onCancel: () -> Unit,
    primaryColor: Int,
    secondaryColor: Int
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    var eventName by remember { mutableStateOf("") }
    var enableNotifications by remember { mutableStateOf(true) }
    var schedule by remember { mutableStateOf("unique") }
    var startDate by remember { mutableLongStateOf(selectedDate) }
    var stopDate by remember { mutableStateOf<LocalDate?>(null) }
    var time by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableIntStateOf(60) }
    var selectedAnimal by remember { mutableStateOf(animalsWithEspeces.firstOrNull()) }
    var selectedActivityType by remember { mutableStateOf<ActivityType?>(null) }

    val periodicityOptions = listOf("unique", "quotidien", "hebdomadaire")
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (!it) {
            // TODO gérer le cas où l'utilisateur refuse l'envoi des notifications
        }
    }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(POST_NOTIFICATIONS)
        }
    }


    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Ajouter une activité", style = MaterialTheme.typography.titleLarge, color = Color(primaryColor)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(secondaryColor),
                )
            )
        },
        containerColor = Color(primaryColor),
        bottomBar = {
            // Boutons Annuler et Confirmer
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { onCancel() },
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
                        if (eventName.isNotBlank() && selectedAnimal != null && selectedActivityType != null) {
                            val activities = generateActivities(
                                eventName = eventName,
                                schedule = schedule,
                                startDate = startDate,
                                stopDate = stopDate,
                                time = time,
                                duration = duration.toLong(),
                                animalId = selectedAnimal!!.first,
                                activityTypeId = selectedActivityType!!.id
                            )
                            onConfirm(activities, enableNotifications, selectedAnimal, selectedActivityType)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(secondaryColor)
                    )
                ) {
                    Text("Confirmer", color = Color(primaryColor))
                }

            }
        }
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
                colors = TextFieldDefaults.textFieldColors(
                    containerColor = Color(secondaryColor).copy(alpha = 0.1f),
                    focusedIndicatorColor = Color(primaryColor),
                    unfocusedIndicatorColor = Color(secondaryColor),
                    focusedTextColor = Color(secondaryColor),
                    unfocusedTextColor = Color(secondaryColor)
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
                    onCheckedChange = { enableNotifications = it },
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
                        onSelection = { startDate = it },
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
                        onSelection = { time = it },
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
                colors = TextFieldDefaults.textFieldColors(
                    containerColor = Color(secondaryColor).copy(alpha = 0.1f),
                    focusedIndicatorColor = Color(primaryColor),
                    unfocusedIndicatorColor = Color(secondaryColor),
                    focusedTextColor = Color(secondaryColor),
                    unfocusedTextColor = Color(secondaryColor)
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
                    if (it == "unique") {
                        stopDate = null
                    }
                },
                primaryColor = Color(primaryColor),
                secondaryColor = Color(secondaryColor)
            )

            if (schedule != "unique") {
                Column (horizontalAlignment = Alignment.Start) {
                    // Date de fin (optionnelle)
                    val formattedStopDate = stopDate?.format(dateFormatter) ?: "Non définie"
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
                            selected = stopDate?.atStartOfDay(ZoneId.systemDefault())?.toInstant()
                                ?.toEpochMilli()
                                ?: System.currentTimeMillis(),
                            onSelection = { stop ->
                                stopDate = Instant.ofEpochMilli(stop)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                            },
                            primaryColor = Color(primaryColor),
                            secondaryColor = Color(secondaryColor)
                        )

                        if (stopDate != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { stopDate = null },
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
 * Génère une liste d'activités répétées à partir des informations spécifiées (pour les activités périodiques).
 * @param eventName Nom de l'activité.
 * @param schedule Périodicité de l'activité.
 * @param startDate Date de début de l'activité.
 * @param stopDate Date de fin de l'activité.
 * @param time Heure de l'activité.
 * @param animalId Identifiant de l'animal.
 * @param activityTypeId Identifiant du type d'activité.
 * @param recurrenceGroupId Identifiant du groupe de récurrence.
 * @return Liste des activités générées.
 */
fun generateActivities(
    eventName: String,
    schedule: String,
    startDate: Long,
    stopDate: LocalDate?,
    time: Long,
    duration: Long,
    animalId: Int,
    activityTypeId: Int,
    recurrenceGroupId: Int? = null
): List<Activity> {
    val startDateLocal = Instant.ofEpochMilli(startDate)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()

    // Par défaut si aucune date de fin n'est spécifiée, on planifie l'activité sur 20 ans
    val endDateLocal = stopDate ?: startDateLocal.plusYears(20)

    val activities = mutableListOf<Activity>()
    var currentDate = startDateLocal

    // On génère notre liste d'activités de la date de début à la fin
    while (!currentDate.isAfter(endDateLocal)) {
        activities.add(
            Activity(
                name = eventName,
                schedule = schedule,
                date = currentDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                duration = duration,
                time = time,
                animalId = animalId,
                activityType = activityTypeId,
                recurrenceGroupId = recurrenceGroupId
            )
        )
        currentDate = when (schedule) {
            "quotidien" -> currentDate.plusDays(1)
            "hebdomadaire" -> currentDate.plusWeeks(1)
            else -> endDateLocal.plusDays(1) // Pour les activités uniques on sort de la boucle après la première itération
        }
    }
    return activities
}

/**
 * Liste déroulante générique servant de base pour les menus déroulants.
 * @param items Liste des choix à afficher.
 * @param selected Élément sélectionné.
 * @param onSelection Callback lorsqu'un élément est sélectionné.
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
            colors = TextFieldDefaults.textFieldColors(
                containerColor = secondaryColor.copy(alpha = 0.1f),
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
            colors = TextFieldDefaults.textFieldColors(
                containerColor = secondaryColor.copy(alpha = 0.1f),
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

private fun scheduleNotification(
    context: Context,
    activity: Activity,
    globalsNotifsEnabled: Boolean,
    animalName: String,
    activityTypeName: String
) {
    val workManager = WorkManager.getInstance(context)

    val now = System.currentTimeMillis()
    val notificationTime = activity.date + activity.time
    val delay = notificationTime - now

    if (delay <= 0) return

    val data = workDataOf(
        "activityType" to activityTypeName,
        "animalName" to animalName,
        "activityName" to activity.name,
        "duration" to activity.duration,
        "globalsNotifsEnabled" to globalsNotifsEnabled
    )

    val notificationWorkRequest = OneTimeWorkRequestBuilder<NotificationWorker>()
        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
        .setInputData(data)
        .build()

    workManager.enqueue(notificationWorkRequest)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Preview
@Composable
fun AddEventScreenPreview() {
    AddEventScreen(
        selectedDate = System.currentTimeMillis(),
        animalsWithEspeces = listOf(1 to "Animal 1", 2 to "Animal 2"),
        onAnimalSelected = {},
        activityTypes = emptyList(),
        onConfirm = { _, _, _, _ -> },
        onCancel = {},
        primaryColor = Color(0xFF6200EE).toArgb(),
        secondaryColor = Color(0xFF3700B3).toArgb()
    )
}