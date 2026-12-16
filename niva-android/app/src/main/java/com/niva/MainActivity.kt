package com.niva

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.niva.ui.NivaAppRoot
import com.niva.ui.NivaViewModel

class MainActivity : ComponentActivity() {
    private val vm: NivaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val savedMode = getSharedPreferences("niva_prefs", Context.MODE_PRIVATE)
            .getString("theme_mode_v2", "dimmed") ?: "dimmed"
        applyThemeChrome(savedMode)
        setContent {
            NivaAppRoot(
                vm = vm,
                onThemeModeChanged = { mode -> applyThemeChrome(mode) }
            )
        }
    }

    private fun applyThemeChrome(mode: String) {
        val bgColor = when (mode) {
            "light" -> 0xFFF4EFE6.toInt()
            "oled" -> 0xFF000000.toInt()
            "dusk" -> 0xFF131416.toInt()
            "espresso" -> 0xFF161412.toInt()
            else -> 0xFF0C0C0B.toInt()
        }
        window.decorView.setBackgroundColor(bgColor)
        val style = if (mode == "light") {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val umm = getSystemService(UiModeManager::class.java)
            val wantNight = mode != "light"
            val curNightMask = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val curIsNight = curNightMask == Configuration.UI_MODE_NIGHT_YES
            if (curIsNight != wantNight) {
                val nightMode = if (wantNight) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
                umm?.setApplicationNightMode(nightMode)
            }
        }
    }
}
