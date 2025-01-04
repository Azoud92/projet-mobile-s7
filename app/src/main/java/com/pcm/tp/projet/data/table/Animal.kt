package com.pcm.tp.projet.data.table

import androidx.compose.runtime.saveable.Saver
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Saver pour la classe Animal
 */
val nullableAnimalSaver = Saver<Animal?, Map<String, Any?>>(
    save = { animal ->
        animal?.let {
            mapOf(
                "id" to it.id,
                "nom" to it.nom,
                "especeId" to it.especeId,
                "dateNaissance" to it.dateNaissance,
                "photo" to it.photo
            )
        } ?: emptyMap()
    },
    restore = { map ->
        if (map.isNotEmpty()) {
            Animal(
                id = map["id"] as Int,
                nom = map["nom"] as String,
                especeId = map["especeId"] as Int,
                dateNaissance = map["dateNaissance"] as Long,
                photo = map["photo"] as String?
            )
        } else {
            null
        }
    }
)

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
