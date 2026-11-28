package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.BackupEngine
import com.example.data.SafFileManager
import com.example.data.SaveRepository
import com.example.data.SettingsRepository
import com.example.data.local.AppDatabase

class Fm21EditorApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var saveRepository: SaveRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "fm21_touch_editor.db"
        ).fallbackToDestructiveMigration(true).build()

        settingsRepository = SettingsRepository(applicationContext)
        saveRepository = SaveRepository(
            safFileManager = SafFileManager(applicationContext),
            backupEngine = BackupEngine(applicationContext),
            historyDao = database.historyDao()
        )
    }
}
