package com.pcm.tp.projet.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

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
     * Obtient le prochain identifiant unique pour un groupe de récurrence.
     * @return Le prochain recurrenceGroupId disponible.
     */
    @Query("SELECT MAX(recurrenceGroupId) FROM Activity")
    suspend fun getMaxRecurrenceGroupId(): Int?

    /**
     * Récupère toutes les activités associées à un recurrenceGroupId donné.
     * @param groupId L'identifiant du groupe de récurrence.
     * @return La liste des activités du groupe.
     */
    @Query("SELECT * FROM Activity WHERE recurrenceGroupId = :groupId")
    suspend fun getActivitiesByRecurrenceGroupId(groupId: Int): List<Activity>

    /**
     * Supprime toutes les activités associées à un groupe de récurrence donné.
     * @param groupId L'identifiant du groupe de récurrence.
     */
    @Query("DELETE FROM Activity WHERE recurrenceGroupId = :groupId")
    suspend fun deleteActivitiesByRecurrenceGroupId(groupId: Int)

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