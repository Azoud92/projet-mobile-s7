package com.pcm.tp.projet.data.table

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Représente une entité de type d'activité (ex : "repas", "promenade", "toiletteur", ...)
 * @property id Identifiant de l'activité
 * @property name Nom de l'activité
 */
@Entity
data class ActivityType(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)