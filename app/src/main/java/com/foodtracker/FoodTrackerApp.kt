package com.foodtracker

import android.app.Application
import com.foodtracker.data.AppDatabase
import com.foodtracker.data.CountsRepository
import com.foodtracker.data.SettingsRepository

/** Holds the app-wide database and settings, created once on first use. */
class FoodTrackerApp : Application() {
    val database by lazy { AppDatabase.create(this) }
    val counts by lazy { CountsRepository(database.dayCounts()) }
    val settings by lazy { SettingsRepository(this) }
}
