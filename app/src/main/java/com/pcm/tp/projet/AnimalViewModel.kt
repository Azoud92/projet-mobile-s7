package com.pcm.tp.projet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pcm.tp.projet.data.Animal
import com.pcm.tp.projet.data.AnimalDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class AnimalViewModel(private val animalDao: AnimalDao) : ViewModel() {
    private val _animals = MutableStateFlow<List<Animal>>(emptyList())
    val animals: Flow<List<Animal>> = _animals

    init {
        viewModelScope.launch {
            _animals.value = animalDao.getAllAnimals()
        }
    }

    fun addAnimal(animal: Animal) {
        viewModelScope.launch {
            animalDao.insertAnimal(animal)
            _animals.value = animalDao.getAllAnimals()
        }
    }

    fun deleteAnimal(animal: Animal) {
        viewModelScope.launch {
            animalDao.deleteAnimal(animal)
            _animals.value = animalDao.getAllAnimals()
        }
    }

}
