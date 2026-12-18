package com.manara.prayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.manara.prayer.ui.HomeScreen
import com.manara.prayer.ui.ManaraTheme
import com.manara.prayer.ui.OnboardingScreen
import com.manara.prayer.ui.QiblaScreen
import com.manara.prayer.ui.SettingsScreen
import com.manara.prayer.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var updateRelease by remember { mutableStateOf<Updater.Release?>(null) }
    var updateMessage by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val found = withContext(Dispatchers.IO) { Updater.checkForUpdate(context) }
        if (found != null) updateRelease = found
    }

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

    val release = updateRelease
    if (release != null) {
        AlertDialog(
            onDismissRequest = { if (!downloading) updateRelease = null },
            title = { Text("فيه تحديث جديد v" + release.version) },
            text = {
                Text(
                    if (updateMessage.isEmpty()) "نزّل التحديث وثبّته من هنا على طول."
                    else updateMessage
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = {
                        if (!Updater.canInstall(context)) {
                            Updater.openInstallPermission(context)
                            updateMessage = "اسمح للتطبيق يثبّت التحديث من الإعدادات، وبعدين اضغط تحديث تاني"
                            return@TextButton
                        }
                        downloading = true
                        updateMessage = "جاري التنزيل..."
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                Updater.download(context, release.apkUrl)
                            }
                            downloading = false
                            if (file != null) {
                                updateMessage = "خلص التنزيل، كمل التثبيت"
                                Updater.install(context, file)
                            } else {
                                updateMessage = "التنزيل ماكمّلش، جرّب تاني"
                            }
                        }
                    }
                ) {
                    Text(if (downloading) "جاري..." else "تحديث")
                }
            },
            dismissButton = {
                TextButton(onClick = { updateRelease = null }) { Text("لاحقًا") }
            }
        )
    }
}
