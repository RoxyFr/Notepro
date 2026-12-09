package fr.notepro.app

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import java.util.Locale
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import fr.notepro.app.ui.NoteproRoot
import fr.notepro.app.ui.theme.NoteproTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("route")?.let { vm.openRoute.value = it }
    }

    /** Interface forcée en français (sélecteurs de date/heure compris). */
    override fun attachBaseContext(base: Context) {
        Locale.setDefault(Locale.FRANCE)
        val config = Configuration(base.resources.configuration).apply { setLocale(Locale.FRANCE) }
        super.attachBaseContext(base.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !vm.ready.value }
        fr.notepro.app.notif.Notifier.createChannels(this)
        if (savedInstanceState == null) intent?.getStringExtra("route")?.let { vm.openRoute.value = it }
        setContent {
            val profile by vm.profile.collectAsState()
            NoteproTheme(profile.themeMode) {
              androidx.compose.runtime.CompositionLocalProvider(fr.notepro.app.ui.theme.LocalProfile provides profile) {
                val dark = fr.notepro.app.ui.theme.IsDark
                LaunchedEffect(dark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = if (dark) SystemBarStyle.dark(Color.parseColor("#1C1C1C"))
                            else SystemBarStyle.light(Color.WHITE, Color.WHITE),
                    )
                }
                NoteproRoot(vm)
              }
            }
        }
    }
}
