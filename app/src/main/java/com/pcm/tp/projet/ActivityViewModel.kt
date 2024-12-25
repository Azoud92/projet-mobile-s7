package com.pcm.tp.projet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pcm.tp.projet.data.Activity
import com.pcm.tp.projet.data.ActivityDao
import com.pcm.tp.projet.data.ActivityType
import com.pcm.tp.projet.data.Espece
import com.pcm.tp.projet.data.EspeceActivityRelation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel concernant les activités.
 * Permet de récupérer les activités et les types d'activités.
 * Contient les fonctions d'ajout, suppression d'activités et de types d'activités.
 * @param activityDao DAO des activités.
 * @property activities Liste des activités.
 * @property activityTypes Liste des types d'activités.
 * @constructor Crée le ViewModel.
 */
class ActivityViewModel(private val activityDao: ActivityDao) : ViewModel() {

    private val _activities = MutableStateFlow<List<Activity>>(emptyList())

    /**
     * Liste des activités.
     */
    val activities:  StateFlow<List<Activity>> get() = _activities

    private val _activityTypes = MutableStateFlow<List<ActivityType>>(emptyList())

    /**
     * Liste des types d'activités.
     */
    val activityTypes: Flow<List<ActivityType>> = _activityTypes

    /**
     * Initialise les activités et les types d'activités.
     */
    init {
        viewModelScope.launch {
            _activities.value = activityDao.getAllActivities()
            _activityTypes.value = activityDao.getAllActivityTypes()
        }
    }

    /**
     * Ajoute une activité dans la base de données.
     * @param activity L'activité à ajouter.
     */
    fun addActivity(activity: Activity) {
        viewModelScope.launch {
            activityDao.insertActivity(activity)
            _activities.value = activityDao.getAllActivities()
        }
    }

    /**
     * Supprime une activité de la base de données.
     * @param activity L'activité à supprimer.
     */
    fun deleteActivity(activity: Activity) {
        viewModelScope.launch {
            activityDao.deleteActivity(activity)
            _activities.value = activityDao.getAllActivities()
        }
    }

    /**
     * Supprime toutes les activités appartenant au même groupe de récurrence.
     * @param groupId L'identifiant du groupe de récurrence.
     */
    fun deleteAllActivitiesByRecurrenceGroupId(groupId: Int) {
        viewModelScope.launch {
            activityDao.deleteActivitiesByRecurrenceGroupId(groupId)
            _activities.value = activityDao.getAllActivities()
        }
    }

    /**
     * Récupère les types d'activités pour une espèce donnée.
     * @param especeId L'identifiant de l'espèce.
     */
    fun getActivityTypeForEspece(especeId: Int) {
        viewModelScope.launch {
            val types = activityDao.getActivityTypesForEspece(especeId)
            _activityTypes.value = types
        }
    }

    /**
     * Ajoute un type d'activité pour une espèce donnée.
     * @param activityType Le type d'activité à ajouter.
     * @param especeId L'identifiant de l'espèce.
     */
    fun addActivityTypeForEspece(activityType: ActivityType, especeId: Int) {
        viewModelScope.launch {
            val activityTypeId = activityDao.insertActivityType(activityType).toInt()
            activityDao.insertEspeceActivityRelation(EspeceActivityRelation(especeId, activityTypeId))
            _activityTypes.value = activityDao.getActivityTypesForEspece(especeId)
        }
    }

    /**
     * Ajoute un type d'activité pour plusieurs espèces.
     * @param activityType Le type d'activité à ajouter.
     * @param especeIds La liste des identifiants des espèces.
     */
    fun addActivityTypeForEspeces(activityType: ActivityType, especeIds: List<Int>) {
        viewModelScope.launch {
            val activityTypeId = activityDao.insertActivityType(activityType).toInt()
            especeIds.forEach { especeId ->
                activityDao.insertEspeceActivityRelation(EspeceActivityRelation(especeId, activityTypeId))
            }
            _activityTypes.value = especeIds.flatMap { activityDao.getActivityTypesForEspece(it) }.distinctBy { it.id }
        }
    }

    /**
     * Supprime un type d'activité pour une espèce donnée.
     * @param activityType Le type d'activité à supprimer.
     * @param especeId L'identifiant de l'espèce.
     */
    fun deleteActivityTypeForEspece(activityType: ActivityType, especeId: Int) {
        viewModelScope.launch {
            activityDao.deleteEspeceActivityRelation(especeId, activityType.id)
            val types = activityDao.getActivityTypesForEspece(especeId)
            _activityTypes.value = types
        }
    }

    /**
     * Supprime un type d'activité pour plusieurs espèces.
     * @param activityType Le type d'activité à supprimer.
     * @param especeIds La liste des identifiants des espèces.
     */
    fun deleteActivityTypeForEspeces(activityType: ActivityType, especeIds: List<Int>) {
        viewModelScope.launch {
            especeIds.forEach { especeId ->
                activityDao.deleteEspeceActivityRelation(especeId, activityType.id)
            }
            _activityTypes.value = especeIds.flatMap { activityDao.getActivityTypesForEspece(it) }.distinctBy { it.id }
        }
    }

    /**
     * Initialise les types d'activités par défaut pour les espèces.
     * @param especes La liste des espèces.
     */
    suspend fun initDefaultActivityTypes(especes: List<Espece>) {
        val defaultActivityTypes = listOf(
            ActivityType(name = "Donner à manger"),
            ActivityType(name = "Promenade"),
            ActivityType(name = "Aller au vétérinaire"),
            ActivityType(name = "Aller au coiffeur")
        )

        if (activityDao.getAllActivityTypes().isEmpty()) {
            val insertedActivityTypeIds = defaultActivityTypes.map { activityDao.insertActivityType(it).toInt() }

            val defaultRelations = mutableListOf<EspeceActivityRelation>()

            especes.forEach { espece ->
                // "Donner à manger" pour toutes les espèces
                defaultRelations.add(
                    EspeceActivityRelation(espece.id, insertedActivityTypeIds[0])
                )

                // Maintenant les activités spécifiques
                when (espece.name.lowercase()) {
                    "chien" -> {
                        defaultRelations.add(EspeceActivityRelation(espece.id, insertedActivityTypeIds[1])) // Promenade
                    }
                    "chat", "hamster" -> {
                        defaultRelations.add(EspeceActivityRelation(espece.id, insertedActivityTypeIds[2])) // Aller au vétérinaire
                    }
                }
            }

            // On insère le tout
            defaultRelations.forEach { activityDao.insertEspeceActivityRelation(it) }
        }
    }

    fun loadActivities() {
        viewModelScope.launch {
            delay(500)
            _activities.value = activityDao.getAllActivities()
        }
    }

}
