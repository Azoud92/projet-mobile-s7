package com.pcm.tp.projet.data

import androidx.room.*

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
     * Récupère toutes les espèces de la base de données.
     * @return la liste des espèces
     */
    @Query("SELECT * FROM Espece")
    suspend fun getAllEspeces(): List<Espece>
}