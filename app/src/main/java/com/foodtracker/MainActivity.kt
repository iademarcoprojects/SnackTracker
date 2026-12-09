package com.foodtracker

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.foodtracker.ui.FoodTrackerTheme
import com.foodtracker.ui.HomeScreen
import com.foodtracker.ui.HomeViewModel
import com.foodtracker.ui.SettingsScreen
import com.foodtracker.widget.WidgetUpdates

class MainActivity : ComponentActivity() {
    private val vm: HomeViewModel by viewModels { HomeViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoodTrackerTheme {
                var showSettings by rememberSaveable { mutableStateOf(false) }
                if (showSettings) {
                    SettingsScreen(vm, onBack = { showSettings = false }, onAddWidget = ::addWidget)
                } else {
                    HomeScreen(vm, onOpenSettings = { showSettings = true })
                }
            }
        }
        if (savedInstanceState == null) handleShortcut(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcut(intent)
    }

    /** The "Add widget" entry in the app icon's long-press menu. */
    private fun handleShortcut(intent: Intent?) {
        if (intent?.action == ACTION_ADD_WIDGET) addWidget()
    }

    private fun addWidget() {
        if (!WidgetUpdates.requestPin(this)) {
            Toast.makeText(
                this,
                "Your home screen doesn't support adding widgets from apps. Long-press the home screen, tap Widgets, and find Food Tracker.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    companion object {
        const val ACTION_ADD_WIDGET = "com.foodtracker.action.ADD_WIDGET"
    }
}
