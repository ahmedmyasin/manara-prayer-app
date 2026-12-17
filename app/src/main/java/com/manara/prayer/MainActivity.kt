package com.manara.prayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.manara.prayer.ui.HomeScreen
import com.manara.prayer.ui.ManaraTheme
import com.manara.prayer.ui.OnboardingScreen
import com.manara.prayer.ui.QiblaScreen
import com.manara.prayer.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Prefs(this)
        setContent {
            ManaraRoot(prefs)
        }
    }
}

@Composable
fun ManaraRoot(prefs: Prefs) {
    var refresh by remember { mutableIntStateOf(0) }
    val bump: () -> Unit = { refresh += 1 }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ManaraTheme(darkMode = prefs.darkMode) {
            var route by rememberSaveable {
                mutableStateOf(if (prefs.onboarded) "home" else "onboarding")
            }
            BackHandler(enabled = route == "qibla" || route == "settings") { route = "home" }
            when (route) {
                "onboarding" -> OnboardingScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onChange = bump,
                    onDone = { route = "home" }
                )
                "qibla" -> QiblaScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onOpenHome = { route = "home" },
                    onOpenSettings = { route = "settings" }
                )
                "settings" -> SettingsScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onChange = bump,
                    onOpenHome = { route = "home" },
                    onOpenQibla = { route = "qibla" }
                )
                else -> HomeScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onChange = bump,
                    onOpenQibla = { route = "qibla" },
                    onOpenSettings = { route = "settings" }
                )
            }
        }
    }
}
