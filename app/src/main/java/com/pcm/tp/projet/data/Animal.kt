package com.pcm.tp.projet.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Animal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nom: String,
    val espece: String,
    val dateNaissance: Long,
    val photo: String?
)
