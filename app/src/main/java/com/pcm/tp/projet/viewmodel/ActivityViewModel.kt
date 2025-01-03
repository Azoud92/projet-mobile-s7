package com.pcm.tp.projet.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pcm.tp.projet.model.cancelWorkManagerTask
import com.pcm.tp.projet.data.table.Activity
import com.pcm.tp.projet.data.dao.ActivityDao
import com.pcm.tp.projet.data.table.ActivityType
import com.pcm.tp.projet.data.table.Espece
import com.pcm.tp.projet.data.table.EspeceActivityRelation
import com.pcm.tp.projet.view.scheduleNotification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * ViewModel concernant les activités.
 * Permet de récupérer les activités et les types d'activités.
 * Contient les fonctions d'ajout, suppression d'activités et de types d'activités.
 * @param activityDao DAO des activités.
 * @property activities Liste des activités.
 * @property activityTypes Liste des types d'activités.
 * @property especeActivityTypesAssociations Liste des associations entre les types d'activités et les espèces.
 * @constructor Crée le ViewModel.
 */
class ActivityViewModel(private val activityDao: ActivityDao) : ViewModel() {

    private val _activities = MutableStateFlow<List<Activity>>(emptyList())

    /**
     * Liste des activités.
     */
    val activities: StateFlow<List<Activity>> get() = _activities

    private val _activityTypes = MutableStateFlow<List<ActivityType>>(emptyList())

    /**
     * Liste des types d'activités.
     */
    val activityTypes: Flow<List<ActivityType>> = _activityTypes

    private val _especeActivityTypesAssociations = MutableStateFlow<List<EspeceActivityRelation>>(emptyList())

    /**
     * Liste des associations entre les types d'activités et les espèces.
     */
    val especeActivityTypesAssociations: Flow<List<EspeceActivityRelation>> = _especeActivityTypesAssociations

    /**
     * Initialise les activités et les types d'activités.
     */
    init {
        viewModelScope.launch {
            _activities.value = activityDao.getAllActivities()
            _activityTypes.value = activityDao.getAllActivityTypes()
            _especeActivityTypesAssociations.value = activityDao.getEspeceActivityTypesAssociations()
        }
    }

    /**
     * Rafraîchit les données.
     * Met à jour les types d'activités et les associations entre les types d'activités et les espèces.
     */
    fun refreshData() {
        viewModelScope.launch {
            val updatedActivityTypes = activityDao.getAllActivityTypes()
            val updatedEspeceActivityRelations = activityDao.getEspeceActivityTypesAssociations()
            _activityTypes.value = updatedActivityTypes
            _especeActivityTypesAssociations.value = updatedEspeceActivityRelations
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
     * Supprime une activité individuelle dans une plage récurrente.
     * @param context Le contexte de l'application.
     * @param workManagerId L'identifiant du workManager associé.
     * @param globalsNotifsEnabled Indique si les notifications globales sont activées.
     * @param animalName Le nom de l'animal.
     * @param activityId L'identifiant de l'activité de la plage récurrente.
     * @param dateToRemove La date de l'activité à supprimer.
     */
    fun removeIndividualActivity(
        context: Context,
        workManagerId: String?,
        globalsNotifsEnabled: Boolean,
        animalName: String,
        activityId: Int,
        dateToRemove: Long
    ) {
        viewModelScope.launch {
            workManagerId?.let { cancelWorkManagerTask(context, workManagerId) }
            val activities = activityDao.removeIndividualActivity(activityId, dateToRemove)
            _activities.value = activityDao.getAllActivities()
            activities.forEach { activity ->
                if (!activity.workManagerId.isNullOrEmpty()) {
                    val activityTypeName = getActivityTypeName(activity.activityType)

                    val notificationId =
                        scheduleNotification(
                            context,
                            activity,
                            globalsNotifsEnabled,
                            animalName,
                            activityTypeName
                        )
                    val updatedActivity = activity.copy(workManagerId = notificationId?.toString())
                    activityDao.insertActivity(updatedActivity)
                }
            }
        }
    }

    /**
     * Supprime toutes les activités d'une plage récurrente.
     * @param context Le contexte de l'application.
     * @param workManagerId L'identifiant du workManager associé.
     * @param activityId L'identifiant de l'activité récurrente.
     */
    fun deleteActivityRecurrence(context: Context, workManagerId: String?, activityId: Int) {
        viewModelScope.launch {
            workManagerId?.let { cancelWorkManagerTask(context, workManagerId) }
            activityDao.deleteActivityRecurrence(activityId)
            _activities.value = activityDao.getAllActivities()
        }
    }

    /**
     * Supprime une activité de la base de données.
     * @param context Le contexte de l'application.
     * @param workManagerId L'identifiant du workManager associé.
     * @param activity L'activité à supprimer.
     */
    fun deleteActivity(context: Context, workManagerId: String?, activity: Activity) {
        viewModelScope.launch {
            workManagerId?.let { cancelWorkManagerTask(context, workManagerId) }
            activityDao.deleteActivity(activity)
            _activities.value = activityDao.getAllActivities()
        }
    }

    /**
     * Récupère le nom du type d'activité à partir de son identifiant.
     * @param activityTypeId L'identifiant du type d'activité.
     * @return Le nom du type d'activité.
     */
    suspend fun getActivityTypeName(activityTypeId: Int): String {
        return activityDao.getActivityTypeName(activityTypeId)
    }

    /**
     * Récupère une activité par son identifiant.
     * @param activityId L'identifiant de l'activité.
     * @return L'activité correspondante, ou null si aucune activité n'a cet identifiant.
     */
    fun getActivityByIdFlow(activityId: Int): Flow<Activity?> {
        return flow {
            val activity = activityDao.getActivityById(activityId)
            emit(activity)
        }.flowOn(Dispatchers.IO)
    }

    /**
     * Récupère les types d'activités pour une espèce donnée.
     * @param especeId L'identifiant de l'espèce.
     */
    fun getActivityTypesForEspece(especeId: Int) {
        viewModelScope.launch {
            val types = activityDao.getActivityTypesForEspece(especeId)
            _activityTypes.value = types
        }
    }

    /**
     * Récupère les associations entre les types d'activités et les espèces.
     * @return La liste des associations.
     */
    fun getEspeceActivityTypesAssociations() {
        viewModelScope.launch {
            val associations = activityDao.getEspeceActivityTypesAssociations()
            _especeActivityTypesAssociations.value = associations
        }
    }

    /**
     * Ajoute ou modifie un type d'activité et met à jour ses relations avec les espèces.
     * @param activityType Le type d'activité à ajouter ou modifier.
     * @param especeIds La liste des identifiants des espèces associées.
     */
    suspend fun saveOrUpdateActivityType(activityType: ActivityType, especeIds: List<Int>) {
        val activityTypeId = activityDao.insertActivityType(activityType).toInt()

        activityDao.getEspeceActivityTypesAssociations()
            .filter { it.activityTypeId == activityTypeId }
            .forEach {
                activityDao.deleteEspeceActivityRelation(it.especeId, activityTypeId)
            }

        especeIds.forEach { especeId ->
            activityDao.insertEspeceActivityRelation(EspeceActivityRelation(especeId, activityTypeId))
        }

        _activityTypes.value = activityDao.getAllActivityTypes()
    }

    /**
     * Supprime un type d'activité de la base de données.
     * @param activityType Le type d'activité à supprimer.
     */
    fun deleteActivityType(activityType: ActivityType) {
        viewModelScope.launch {
            activityDao.deleteActivityType(activityType)
            _activityTypes.value = activityDao.getAllActivityTypes()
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

    /**
     * Charge les activités.
     */
    fun loadActivities() {
        viewModelScope.launch {
            delay(500)
            _activities.value = activityDao.getAllActivities()
        }
    }
}
