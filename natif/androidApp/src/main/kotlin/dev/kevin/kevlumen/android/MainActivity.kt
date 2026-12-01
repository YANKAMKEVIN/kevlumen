package dev.kevin.kevlumen.android

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.kevin.kevlumen.App
import dev.kevin.kevlumen.di.appModules
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kit.ui.AndroidHaptics
import dev.kevin.kit.ui.AndroidSounds
import dev.kevin.kit.ui.AndroidStore
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/** Coquille Android : écran de démarrage du système, bord à bord, puis le jeu partagé. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // Jeu sombre : barres du système transparentes à icônes claires, quel que soit le thème du téléphone.
        val dark = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        startGame(applicationContext, configFrom(applicationContext, intent))
        setContent { App() }
    }

    companion object {
        /** Mode rapide pour les parcours automatisés (animations instantanées). */
        const val EXTRA_FAST = "rapide"

        private const val STORE = "kevlumen"

        fun configFrom(
            context: Context,
            intent: Intent?,
        ): AppConfig =
            AppConfig(
                fast = intent?.getBooleanExtra(EXTRA_FAST, false) ?: false,
                version = BuildConfig.VERSION_NAME,
                systemReducedMotion = systemReducedMotion(context),
            )

        /** « Supprimer les animations » du système (échelle d'animation à zéro). */
        private fun systemReducedMotion(context: Context): Boolean =
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

        /** Démarre Koin une seule fois par processus (l'activité peut être recréée). */
        fun startGame(
            context: Context,
            config: AppConfig,
        ) {
            if (GlobalContext.getOrNull() != null) return
            val services =
                PlatformServices(AndroidStore(context, STORE), AndroidHaptics(context), AndroidSounds(context), edgeSwipeBack = false)
            startKoin { modules(appModules(services, config)) }
        }
    }
}
