package com.pcm.tp.projet.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Animal::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Activite(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nom: String,
    val horaire: String, // "quotidien", "hebdomadaire", "unique"
    val animalId: Int
)
