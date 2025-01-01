package com.pcm.tp.projet.data.table

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Représente une entité d'animal.
 * @param id Identifiant de l'animal.
 * @param nom Nom de l'animal.
 * @param especeId Identifiant de l'espèce de l'animal.
 * @param dateNaissance Date de naissance de l'animal.
 * @param photo Chemin de la photo de l'animal.
 */
@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Espece::class,
            parentColumns = ["id"],
            childColumns = ["especeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Animal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nom: String,
    val especeId: Int,
    val dateNaissance: Long,
    val photo: String?
)
