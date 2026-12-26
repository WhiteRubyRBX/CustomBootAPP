package com.whiteruby.customboot

import com.whiteruby.customboot.data.TermsAcceptanceStore

import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider

/*
 * Inicia o aplicativo e prepara a janela do Android.
 * O estado e a navegação das telas ficam em CustomBootApp.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val prefs = getSharedPreferences("customboot-ui", MODE_PRIVATE)
        val workflow = ViewModelProvider(this)[MediaWorkflowViewModel::class.java]
        setContent {
            CustomBootApp(
                introWasSeen = prefs.getBoolean("intro_seen", false),
                blackIntroWasSeen = prefs.getBoolean("black_intro_seen", false),
                themeInitial = prefs.getString("theme", "dark") ?: "dark",
                motionInitial = prefs.getBoolean("reduce_motion", false),
                saveIntro = { prefs.edit().putBoolean("intro_seen", true).apply() },
                saveBlackIntro = { prefs.edit().putBoolean("black_intro_seen", true).apply() },
                saveTheme = { prefs.edit().putString("theme", it).apply() },
                saveMotion = { prefs.edit().putBoolean("reduce_motion", it).apply() },
                termsStore = TermsAcceptanceStore(applicationContext),
                workflow = workflow
            )
        }
    }
}
