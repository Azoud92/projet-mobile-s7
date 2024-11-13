package com.pcm.tp.projet

import android.app.Application
import androidx.room.Room
import com.pcm.tp.projet.data.AppDB

class MyApplication : Application() {
    lateinit var database: AppDB
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            AppDB::class.java, "app_database"
        ).fallbackToDestructiveMigration().build()
    }
}