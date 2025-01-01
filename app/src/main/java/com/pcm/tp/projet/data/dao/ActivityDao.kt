package com.pcm.tp.projet.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pcm.tp.projet.data.table.Activity
import com.pcm.tp.projet.data.table.ActivityType
import com.pcm.tp.projet.data.table.EspeceActivityRelation
import java.time.LocalDate
import java.time.ZoneId

/**
 * DAO pour les activités (événements) des animaux.
 */
@Dao
interface ActivityDao {

    /**
     * Insère une activité dans la base de données.
     * @param activity L'activité à insérer.
     * @return L'identifiant de l'activité insérée.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: Activity)

    /**
     * Récupère toutes les activités entre deux dates spécifiques.
     * @param startDate La date de début (inclus).
     * @param endDate La date de fin (inclus).
     * @return La liste des activités correspondant à l'intervalle.
     */
    @Query("SELECT * FROM Activity WHERE startDate >= :startDate AND (stopDate IS NULL OR stopDate <= :endDate)")
    suspend fun getActivitiesBetweenDates(startDate: Long, endDate: Long): List<Activity>

    /**
     * Supprime une activité individuelle dans une plage récurrente en scindant l'activité.
     * @param activityId L'identifiant de l'activité à scinder.
     * @param dateToRemove La date de l'activité à supprimer.
     * @return La liste des activités créées suite à la suppression.
     */
    suspend fun removeIndividualActivity(activityId: Int, dateToRemove: Long): List<Activity> {
        val activity = getActivityById(activityId)
        val activities = mutableListOf<Activity>()

        if (activity != null) {
            val startDate = LocalDate.ofEpochDay(activity.startDate / (24 * 60 * 60 * 1000))
            val stopDate = activity.stopDate?.let { LocalDate.ofEpochDay(it / (24 * 60 * 60 * 1000)) } ?: LocalDate.MAX
            val dateToRemoveLocal = LocalDate.ofEpochDay(dateToRemove / (24 * 60 * 60 * 1000))

            when (dateToRemoveLocal) {
                in startDate.plusDays(1)..stopDate.minusDays(1) -> {
                    // Création d'une nouvelle activité après la date supprimée
                    val newActivity = activity.copy(
                        id = generateNewId(),
                        startDate = dateToRemoveLocal.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toEpochSecond() * 1000,
                        stopDate = if (stopDate == LocalDate.MAX) null else stopDate.atStartOfDay(ZoneId.systemDefault()).toEpochSecond() * 1000
                    ).let { newAct ->
                        if (newAct.startDate == newAct.stopDate) {
                            newAct.copy(schedule = "unique", stopDate = null)
                        } else newAct
                    }
                    insertActivity(newActivity)
                    activities.add(newActivity)

                    // Mise à jour de l'activité existante avant la date supprimée
                    val updatedActivity = activity.copy(
                        id = generateNewId(),
                        stopDate = dateToRemoveLocal.minusDays(1).atStartOfDay(ZoneId.systemDefault()).toEpochSecond() * 1000
                    ).let { updAct ->
                        if (updAct.startDate == updAct.stopDate) {
                            updAct.copy(schedule = "unique", stopDate = null)
                        } else updAct
                    }
                    insertActivity(updatedActivity)
                    activities.add(updatedActivity)
                }
                startDate -> {
                    // Déplacement du début de l'activité
                    val updatedActivity = activity.copy(
                        id = generateNewId(),
                        startDate = dateToRemoveLocal.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toEpochSecond() * 1000
                    ).let { updAct ->
                        if (updAct.startDate == updAct.stopDate) {
                            updAct.copy(schedule = "unique", stopDate = null)
                        } else updAct
                    }
                    insertActivity(updatedActivity)
                    activities.add(updatedActivity)
                }
                stopDate -> {
                    // Réduction de la fin de l'activité
                    val updatedActivity = activity.copy(
                        id = generateNewId(),
                        stopDate = dateToRemoveLocal.minusDays(1).atStartOfDay(ZoneId.systemDefault()).toEpochSecond() * 1000
                    ).let { updAct ->
                        if (updAct.startDate == updAct.stopDate) {
                            updAct.copy(schedule = "unique", stopDate = null)
                        } else updAct
                    }
                    insertActivity(updatedActivity)
                    activities.add(updatedActivity)
                }
            }

            // Suppression de l'activité d'origine
            deleteActivity(activity)
        }

        return activities
    }

    /**
     * Génère un nouvel identifiant pour une activité.
     * @return Le nouvel identifiant.
     */
    @Query("SELECT COALESCE(MAX(id), 0) + 1 FROM Activity")
    suspend fun generateNewId(): Int

    /**
     * Supprime toutes les activités d'une plage récurrente.
     * @param activityId L'identifiant de l'activité de la plage récurrente.
     */
    @Query("DELETE FROM Activity WHERE id = :activityId")
    suspend fun deleteActivityRecurrence(activityId: Int)

    /**
     * Récupère une activité par son identifiant.
     * @param id L'identifiant de l'activité.
     * @return L'activité correspondante, ou null si aucune activité n'a cet identifiant.
     */
    @Query("SELECT * FROM Activity WHERE id = :id")
    suspend fun getActivityById(id: Int): Activity?

    /**
     * Récupère toutes les activités de la base de données.
     * @return La liste des activités.
     */
    @Query("SELECT * FROM Activity")
    suspend fun getAllActivities(): List<Activity>

    /**
     * Supprime une activité de la base de données.
     * @param activity L'activité à supprimer.
     */
    @Delete
    suspend fun deleteActivity(activity: Activity)

    /**
     * Récupère tous les types d'activités (ex. : promenade, repas, etc.) de la base de données.
     * @return La liste des types d'activités.
     */
    @Query("SELECT * FROM ActivityType")
    suspend fun getAllActivityTypes(): List<ActivityType>

    /**
     * Récupère le nom d'un type d'activité à partir de son identifiant.
     * @param activityTypeId L'identifiant du type d'activité.
     * @return Le nom du type d'activité.
     */
    suspend fun getActivityTypeName(activityTypeId: Int): String {
        return getAllActivityTypes().find { it.id == activityTypeId }?.name ?: ""
    }

    /**
     * Récupère les types d'activités (ex. : promenade, repas, etc.) pour une espèce donnée.
     * @param especeId L'identifiant de l'espèce.
     * @return La liste des types d'activités pour l'espèce donnée.
     */
    @Query("""
        SELECT ActivityType.*
        FROM ActivityType
        INNER JOIN EspeceActivityRelation
        ON ActivityType.id = EspeceActivityRelation.activityTypeId
        WHERE EspeceActivityRelation.especeId = :especeId
    """)
    suspend fun getActivityTypesForEspece(especeId: Int): List<ActivityType>

    /**
     * Insère un type d'activité dans la base de données.
     * @param activityType Le type d'activité à insérer.
     * @return L'identifiant du type d'activité inséré.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityType(activityType: ActivityType): Long

    /**
     * Insère une relation entre une espèce et un type d'activité dans la base de données.
     * @param especeActivityRelation La relation à insérer.
     * @return L'identifiant de la relation insérée.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEspeceActivityRelation(especeActivityRelation: EspeceActivityRelation): Long

    /**
     * Supprime une relation entre une espèce et un type d'activité de la base de données.
     * @param especeId L'identifiant de l'espèce.
     * @param activityTypeId L'identifiant du type d'activité.
     * @return L'identifiant de la relation supprimée.
     */
    @Query("DELETE FROM EspeceActivityRelation WHERE especeId = :especeId AND activityTypeId = :activityTypeId")
    suspend fun deleteEspeceActivityRelation(especeId: Int, activityTypeId: Int)
}