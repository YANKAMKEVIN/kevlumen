package dev.kevin.kevlumen

import androidx.compose.ui.window.ComposeUIViewController
import dev.kevin.kevlumen.di.appModules
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kit.ui.IosHaptics
import dev.kevin.kit.ui.IosSounds
import dev.kevin.kit.ui.IosStore
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.Foundation.NSBundle
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIViewController

/**
 * Point d'entrée iOS, appelé par la coquille SwiftUI. Argument de lancement des parcours automatisés :
 * `-rapide` (rayons et victoire instantanés).
 */
@Suppress("FunctionNaming")
fun MainViewController(): UIViewController {
    startGame()
    return ComposeUIViewController { App() }
}

private fun startGame() {
    if (KoinPlatform.getKoinOrNull() != null) return
    val args = NSProcessInfo.processInfo.arguments.map { it.toString() }
    val version =
        NSBundle.mainBundle.infoDictionary
            ?.get("CFBundleShortVersionString")
            ?.toString()
            .orEmpty()
    val config = AppConfig(fast = "-rapide" in args, version = version, systemReducedMotion = UIAccessibilityIsReduceMotionEnabled())
    val services = PlatformServices(IosStore(), IosHaptics(), IosSounds(), edgeSwipeBack = true)
    startKoin { modules(appModules(services, config)) }
}
