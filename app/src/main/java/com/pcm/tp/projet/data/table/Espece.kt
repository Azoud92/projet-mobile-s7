package com.pcm.tp.projet.data.table

import androidx.compose.runtime.saveable.Saver
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Saver pour la classe Espece
 */
val nullableEspeceSaver = Saver<Espece?, Map<String, Any>>(
    save = { espece ->
        espece?.let {
            mapOf(
                "id" to it.id,
                "name" to it.name
            )
        } ?: emptyMap()
    },
    restore = { map ->
        if (map.isNotEmpty()) {
            Espece(
                id = map["id"] as Int,
                name = map["name"] as String
            )
        } else {
            null
        }
    }
)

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
