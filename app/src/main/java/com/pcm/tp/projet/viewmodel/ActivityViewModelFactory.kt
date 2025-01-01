package com.pcm.tp.projet.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pcm.tp.projet.data.dao.ActivityDao

/**
 * Factory pour créer le ViewModel de l'activité.
 * @param activityDao DAO des activités.
 * @constructor Crée la factory.
 * @property activityDao DAO des activités.
 */
class ActivityViewModelFactory(private val activityDao: ActivityDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ActivityViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ActivityViewModel(activityDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}