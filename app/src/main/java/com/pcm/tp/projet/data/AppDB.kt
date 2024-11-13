package com.pcm.tp.projet.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Animal::class, Activite::class], version = 3)
abstract class AppDB : RoomDatabase() {
    abstract fun animalDao(): AnimalDao
    companion object {
        fun getDatabase(context: Context): AppDB {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDB::class.java,
                "app_database"
            ).build()
        }
    }
}
