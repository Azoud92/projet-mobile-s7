package com.pcm.tp.projet.data.table

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Représente une entité d'espèce d'animal (ex: chien, chat, etc.)
 * @property id Identifiant de l'espèce
 * @property name Nom de l'espèce
 */
@Entity
data class Espece(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)
