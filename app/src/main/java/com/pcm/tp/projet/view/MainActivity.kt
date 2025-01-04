package com.pcm.tp.projet.view

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RunCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pcm.tp.projet.MyApplication
import com.pcm.tp.projet.model.AppPreferences
import com.pcm.tp.projet.ui.theme.LocalCustomColors
import com.pcm.tp.projet.ui.theme.ProjetTheme
import com.pcm.tp.projet.viewmodel.ActivityViewModel
import com.pcm.tp.projet.viewmodel.ActivityViewModelFactory
import com.pcm.tp.projet.viewmodel.AnimalViewModel
import com.pcm.tp.projet.viewmodel.AnimalViewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Activité principale de l'application
 * @property viewModel ViewModel des animaux
 * @property imageUri Uri de l'image sélectionnée
 * @property preferences Gestion des préférences de l'application
 * @property pickImageLauncher Lanceur de l'activité de sélection d'image
 * @property activityViewModel ViewModel des activités
 */
class MainActivity : ComponentActivity() {
    private lateinit var viewModel: AnimalViewModel
    private var imageUri by mutableStateOf<Uri?>(null)

    private lateinit var preferences: AppPreferences

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        imageUri = uri
    }
    private lateinit var activityViewModel: ActivityViewModel

    /**
     * Création de l'activité
     * @param savedInstanceState Etat de l'activité
     */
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
                InitApp(viewModel, pickImageLauncher, imageUri, activityViewModel) { imageUri = it }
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
                InitApp(viewModel, pickImageLauncher, imageUri, activityViewModel) { imageUri = it }
            }
        }
    }
}

/**
 * Ecran principal de l'application
 * @param viewModel ViewModel des animaux
 * @param pickImageLauncher Lanceur de l'activité de sélection d'image
 * @param imageUri Uri de l'image sélectionnée
 * @param activityViewModel ViewModel des activités
 * @param setImageUri Fonction de modification de l'Uri de l'image
 */
@Composable
fun InitApp(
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
                viewModel.loadAnimals()
                activityViewModel.loadActivities()
                AnimalsScreen(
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
                activityViewModel.loadActivities()
                AnimalDetailsScreen(
                    animalId = animalId,
                    viewModel = viewModel,
                    activityViewModel = activityViewModel,
                    onBack = { navController.popBackStack() },
                    globalsNotifsEnabled = preferences.notificationsEnabled
                )
            }
        }
    }
}

/**
 * Barre de navigation de l'application
 * @param navController Contrôleur de navigation
 */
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