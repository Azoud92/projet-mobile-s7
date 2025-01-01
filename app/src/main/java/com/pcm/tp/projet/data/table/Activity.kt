package com.pcm.tp.projet.data.table

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Représente une entité d'activité (i.e. un événement) associée à un animal et un type d'activité.
 * @property id Identifiant de l'activité
 * @property name Nom de l'activité
 * @property schedule Périodicité de l'activité ("quotidien", "hebdomadaire", "unique")
 * @property startDate Date de début de l'activité
 * @property stopDate Date de fin de l'activité (si récurrente)
 * @property time Heure de l'activité
 * @property duration Durée de l'activité en minutes
 * @property animalId Identifiant de l'animal concerné par l'activité
 * @property activityType Identifiant du type d'activité
 * @property workManagerId Identifiant de l'instance de WorkManager associée à l'activité
 */
@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Animal::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ActivityType::class,
            parentColumns = ["id"],
            childColumns = ["activityType"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Activity (
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val schedule: String,
    val startDate: Long,
    val stopDate: Long? = null,
    val time: Long,
    val duration: Long,
    val animalId: Int,
    val activityType: Int,
    val workManagerId: String? = null
)