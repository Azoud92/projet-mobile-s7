package com.pcm.tp.projet.data.table

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * Représente la relation entre une espèce et un type d'activité afin d'en faire l'association.
 * @param especeId L'identifiant de l'espèce.
 * @param activityTypeId L'identifiant du type d'activité.
 */
@Entity(
    primaryKeys = ["especeId", "activityTypeId"],
    foreignKeys = [
        ForeignKey(
            entity = Espece::class,
            parentColumns = ["id"],
            childColumns = ["especeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ActivityType::class,
            parentColumns = ["id"],
            childColumns = ["activityTypeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class EspeceActivityRelation(
    val especeId: Int,
    val activityTypeId: Int
)