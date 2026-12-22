package com.example.data

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.repository.NoteRepository
import com.example.data.repository.SettingsRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val noteRepository: NoteRepository by lazy { NoteRepository(database.noteDao()) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
}
