package com.pcm.tp.projet

import AppPreferences
import android.app.Application
import androidx.room.Room
import com.pcm.tp.projet.data.AppDB

class MyApplication : Application() {
    lateinit var database: AppDB
        private set

    lateinit var preferences: AppPreferences
        private set

    override fun onCreate() {
        super.onCreate()

        preferences = AppPreferences(this)

        database = Room.databaseBuilder(
            applicationContext,
            AppDB::class.java, "app_database"
        ).fallbackToDestructiveMigration().build()
    }
}