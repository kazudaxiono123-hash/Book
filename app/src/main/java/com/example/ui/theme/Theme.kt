package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFFE8E2D9),       // Bone white accent
    onPrimary = Color(0xFF2C1810),
    secondary = Color(0xFF8C7A6B),     // Soft dark slate sand
    onSecondary = Color(0xFF141619),
    background = Color(0xFF141619),
    surface = Color(0xFF1E2124),
    onBackground = Color(0xFFE4E6EA),
    onSurface = Color(0xFFE4E6EA)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Color(0xFF2C1810),       // Deep rich espresso
    onPrimary = Color(0xFFFFFFFF),       // Clear white text on primary
    primaryContainer = Color(0xFFF1E9E0), // Soft cream/sand tag background
    onPrimaryContainer = Color(0xFF5D4037),
    secondary = Color(0xFF5D4037),     // Soft warm cocoa
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFFBF9F6),    // Elegant warm bone paper background
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1D1B1E),
    onSurface = Color(0xFF1D1B1E)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is disabled by default to preserve the exact Professional Polish brand design
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
