package com.example

import android.app.Application
import com.example.data.db.KinbookDatabase
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.KinbookRepository

class KinbookApplication : Application() {
    val database: KinbookDatabase by lazy { KinbookDatabase.getInstance(this) }
    val repository: KinbookRepository by lazy { KinbookRepository(database.kinbookDao()) }
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
}
