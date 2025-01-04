package com.pcm.tp.projet.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.pcm.tp.projet.data.dao.ActivityDao
import com.pcm.tp.projet.data.dao.AnimalDao
import com.pcm.tp.projet.data.table.Activity
import com.pcm.tp.projet.data.table.ActivityType
import com.pcm.tp.projet.data.table.Animal
import com.pcm.tp.projet.data.table.Espece
import com.pcm.tp.projet.data.table.EspeceActivityRelation

/**
 * Permet de créer la base de données de l'application.
 * La classe contient les entités Espece, Animal, Activity, ActivityType et EspeceActivityRelation.
 * Elle contient aussi les DAO AnimalDao et ActivityDao.
 */
@Database(entities = [Espece::class, Animal::class, Activity::class, ActivityType::class, EspeceActivityRelation::class], version = 4)
abstract class AppDB : RoomDatabase() {

    /**
     * Retourne le DAO des animaux.
     */
    abstract fun animalDao(): AnimalDao

    /**
     * Retourne le DAO d'activités.
     */
    abstract fun activityDao(): ActivityDao

    companion object {
        @Suppress("unused")
        fun getDatabase(context: Context): AppDB {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDB::class.java,
                "app_database"
            ).build()
        }
    }
}
