package ro.sentosa.app

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import ro.sentosa.app.designsystem.theme.SentosaTheme
import ro.sentosa.app.navigation.SentosaApp

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Romanian is the default, as on sentosaeurope.com, until the user switches.
        val prefs = getSharedPreferences("sentosa", MODE_PRIVATE)
        if (!prefs.getBoolean("language_chosen", false)) {
            prefs.edit().putBoolean("language_chosen", true).apply()
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ro"))
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(0xFF272727.toInt()),
        )
        val showIntro = savedInstanceState == null
        setContent {
            SentosaTheme {
                SentosaApp(container = (application as SentosaApplication).container, showIntro = showIntro)
            }
        }
    }
}

/** Switches between Romanian and English; the app redraws in the new language. */
fun toggleLanguage() {
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val next = if (current.startsWith("en")) "ro" else "en"
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next))
}
