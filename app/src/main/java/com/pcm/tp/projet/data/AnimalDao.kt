package com.pcm.tp.projet.data

import androidx.room.*

@Dao
interface AnimalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnimal(animal: Animal): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivite(activite: Activite): Long

    @Transaction
    @Query("SELECT * FROM Animal WHERE id = :animalId")
    suspend fun getAnimalWithActivities(animalId: Int): List<AnimalWithActivities>

    @Query("SELECT * FROM Animal")
    suspend fun getAllAnimals(): List<Animal>

    @Delete
    suspend fun deleteAnimal(animal: Animal)
}

data class AnimalWithActivities(
    @Embedded val animal: Animal,
    @Relation(
        parentColumn = "id",
        entityColumn = "animalId"
    )
    val activities: List<Activite>
)
