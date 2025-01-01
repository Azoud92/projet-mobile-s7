package com.pcm.tp.projet.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pcm.tp.projet.data.dao.AnimalDao

/**
 * Factory pour créer le ViewModel de l'animal.
 * @param animalDao DAO des animaux.
 * @constructor Crée la factory.
 * @property animalDao DAO des animaux.
 */
class AnimalViewModelFactory(private val animalDao: AnimalDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AnimalViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AnimalViewModel(animalDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}