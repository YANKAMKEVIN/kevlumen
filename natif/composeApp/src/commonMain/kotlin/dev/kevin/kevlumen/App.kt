package dev.kevin.kevlumen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kevlumen.presentation.AppController
import dev.kevin.kevlumen.presentation.navigation.AppNavigator
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.ui.components.LocalReducedFx
import dev.kevin.kevlumen.ui.components.LocalUiFeedback
import dev.kevin.kevlumen.ui.navigation.AppNavHost
import dev.kevin.kevlumen.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kit.ui.PlatformServices
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
    config: AppConfig = koinInject(),
) {
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    val reducedFx by controller.reducedFx.collectAsStateWithLifecycle(config.systemReducedMotion)
    LumenTheme {
        CompositionLocalProvider(
            LocalUiFeedback provides controller::uiTap,
            LocalEdgeSwipeBack provides services.edgeSwipeBack,
            LocalReducedFx provides reducedFx,
        ) {
            AppNavHost(navigator)
        }
    }
}
