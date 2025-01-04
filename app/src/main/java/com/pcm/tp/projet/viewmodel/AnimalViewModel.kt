package com.pcm.tp.projet.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pcm.tp.projet.data.table.Animal
import com.pcm.tp.projet.data.dao.AnimalDao
import com.pcm.tp.projet.data.table.Espece
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel concernant les animaux.
 * Permet de récupérer les animaux et les espèces.
 * Contient les fonctions d'ajout et suppression d'animaux et d'espèces.
 * @param animalDao DAO des animaux.
 * @property animals Liste des animaux.
 * @property especes Liste des espèces.
 * @constructor Crée le ViewModel.
 */
class AnimalViewModel(private val animalDao: AnimalDao) : ViewModel() {

    private val _animals = MutableStateFlow<List<Animal>>(emptyList())

    /**
     * Liste des animaux.
     */
    val animals: Flow<List<Animal>> = _animals

    private val _especes = MutableStateFlow<List<Espece>>(emptyList())

    /**
     * Liste des espèces.
     */
    val especes: Flow<List<Espece>> = _especes

    /**
     * Initialise les animaux et les espèces.
     */
    init {
        viewModelScope.launch {
            _animals.value = animalDao.getAllAnimals()
            _especes.value = animalDao.getAllEspeces()
        }
    }

    /**
     * Ajoute un animal dans la base de données.
     * @param animal L'animal à ajouter.
     */
    fun addAnimal(animal: Animal) {
        viewModelScope.launch {
            animalDao.insertAnimal(animal)
            _animals.value = animalDao.getAllAnimals()
        }
    }

    /**
     * Supprime un animal de la base de données.
     * @param animal L'animal à supprimer.
     */
    fun deleteAnimal(animal: Animal) {
        viewModelScope.launch {
            animalDao.deleteAnimal(animal)
            _animals.value = animalDao.getAllAnimals()
        }
    }

    /**
     * Récupère le nom d'un animal.
     * @param animalId Identifiant de l'animal.
     * @return Le nom de l'animal.
     */
    suspend fun getAnimalName(animalId: Int): String {
        return animalDao.getAnimalName(animalId)
    }

    /**
     * Ajoute une espèce dans la base de données.
     * @param name Nom de l'espèce à ajouter.
     * @return L'identifiant de l'espèce ajoutée.
     */
    suspend fun addEspece(name: String): Int {
        val espece = Espece(name = name)
        val especeId = animalDao.insertEspece(espece).toInt()
        _especes.value = animalDao.getAllEspeces()
        return especeId
    }

    fun modifyEspece(especeId: Int, name: String) {
        viewModelScope.launch {
            animalDao.modifyEspece(especeId, name)
            _especes.value = animalDao.getAllEspeces()
        }
    }

    /**
     * Supprime une espèce de la base de données.
     * @param espece L'espèce à supprimer.
     */
    fun removeEspece(espece: Espece) {
        viewModelScope.launch {
            animalDao.removeEspece(espece)
            _especes.value = animalDao.getAllEspeces()
        }
    }

    /**
     * Initialise les espèces par défaut.
     */
    suspend fun initEspeces() {
        val defaultEspeces = listOf(
            Espece(name = "Chien"),
            Espece(name = "Chat"),
            Espece(name = "Hamster"),
            Espece(name = "Poisson"),
        )

        if (animalDao.getAllEspeces().isEmpty()) {
            animalDao.insertAllEspeces(defaultEspeces)
            _especes.value = animalDao.getAllEspeces()
        }
    }

    fun loadAnimals() {
        viewModelScope.launch {
            _animals.value = animalDao.getAllAnimals()
            _especes.value = animalDao.getAllEspeces()
        }
    }
}
