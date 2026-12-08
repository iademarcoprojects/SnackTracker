package com.foodtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Milestone 1 placeholder: proves the build, signing and update pipeline.
 * It only shows the installed version so the owner can confirm each update landed.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PlaceholderScreen() }
    }
}

private data class Palette(
    val background: Color,
    val panel: Color,
    val border: Color,
    val title: Color,
    val headline: Color,
    val secondary: Color,
)

// Starting values from the spec's "Theme and visual style" section.
private val DarkPalette = Palette(
    background = Color(0xFF0E1A2B),
    panel = Color(0xFF13233A),
    border = Color(0xFF2A3B55),
    title = Color(0xFFF2B84B),
    headline = Color.White,
    secondary = Color(0xFF9FB0C8),
)
private val LightPalette = Palette(
    background = Color(0xFFF6F7F9),
    panel = Color.White,
    border = Color(0xFFDDE1E7),
    title = Color(0xFFA86B00),
    headline = Color(0xFF111418),
    secondary = Color(0xFF5A6472),
)

@Composable
private fun PlaceholderScreen() {
    val p = if (isSystemInDarkTheme()) DarkPalette else LightPalette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = p.panel,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "FOOD TRACKER",
                    color = p.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.5.sp,
                )
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    color = p.headline,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Build ${BuildConfig.VERSION_CODE}",
                    color = p.secondary,
                    fontSize = 16.sp,
                )
                Text(
                    text = "Setup check: if this number went up after an update, the update installed over the old app correctly.",
                    color = p.secondary,
                    fontSize = 16.sp,
                )
            }
        }
    }
}
