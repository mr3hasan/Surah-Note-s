package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppFontOption
import com.example.data.local.AppThemePreset
import com.example.data.local.ReaderPreferences
import com.example.ui.navigation.AdhyayNavHost
import com.example.ui.theme.AdhyayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = remember { ReaderPreferences(applicationContext) }
            val themePreset by preferences.appThemePreset.collectAsStateWithLifecycle(initialValue = AppThemePreset.CLASSIC)
            val fontOption by preferences.appFontOption.collectAsStateWithLifecycle(initialValue = AppFontOption.HIND_SILIGURI)
            val fontSizeSp by preferences.fontSizeSp.collectAsStateWithLifecycle(initialValue = 18)

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !themePreset.isDark
                    controller.isAppearanceLightNavigationBars = !themePreset.isDark
                }
            }

            AdhyayTheme(
                themePreset = themePreset,
                fontOption = fontOption,
                fontSizeSp = fontSizeSp,
            ) {
                AdhyayNavHost(preferences = preferences)
            }
        }
    }
}
