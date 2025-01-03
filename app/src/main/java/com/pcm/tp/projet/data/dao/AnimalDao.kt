package com.pcm.tp.projet.data.dao

import androidx.room.*
import com.pcm.tp.projet.data.table.Animal
import com.pcm.tp.projet.data.table.Espece

/**
 * DAO pour les animaux.
 * Permet de définir les requêtes SQL pour les animaux.
 */
@Dao
interface AnimalDao {
    /**
     * Insère un animal dans la base de données.
     * @param animal l'animal à insérer
     * @return l'identifiant de l'animal inséré
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnimal(animal: Animal): Long

    /**
     * Récupère tous les animaux de la base de données.
     * @return la liste des animaux
     */
    @Query("SELECT * FROM Animal")
    suspend fun getAllAnimals(): List<Animal>

    /**
     * Supprime un animal de la base de données.
     * @param animal l'animal à supprimer
     */
    @Delete
    suspend fun deleteAnimal(animal: Animal)

    /**
     * Récupère le nom d'un animal à partir de son identifiant.
     * @param animalId l'identifiant de l'animal
     * @return le nom de l'animal
     */
    suspend fun getAnimalName(animalId: Int): String {
        return getAllAnimals().find { it.id == animalId }?.nom ?: ""
    }

    /**
     * Récupère le nom d'une espèce à partir de son identifiant.
     * @param especeId l'identifiant de l'espèce
     * @return le nom de l'espèce
     */
    suspend fun getEspeceName(especeId: Int): String {
        return getAllEspeces().find { it.id == especeId }?.name ?: ""
    }

    /**
     * Insère une espèce dans la base de données.
     * @param espece l'espèce à insérer
     * @return l'identifiant de l'espèce insérée
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEspece(espece: Espece): Long

    /**
     * Insère toutes les espèces spécifiées dans la base de données.
     * @param especes la liste des espèces à insérer
     * @return la liste des identifiants des espèces insérées
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllEspeces(especes: List<Espece>): List<Long>

    /**
     * Supprime une espèce de la base de données.
     * @param espece l'espèce à supprimer
     */
    @Delete
    suspend fun removeEspece(espece: Espece)

    /**
     * Modifie le nom d'une espèce.
     * @param especeId l'identifiant de l'espèce
     * @param name le nouveau nom de l'espèce
     */
    @Query("UPDATE Espece SET name = :name WHERE id = :especeId")
    suspend fun modifyEspece(especeId: Int, name: String)

    /**
     * Récupère toutes les espèces de la base de données.
     * @return la liste des espèces
     */
    @Query("SELECT * FROM Espece")
    suspend fun getAllEspeces(): List<Espece>
}