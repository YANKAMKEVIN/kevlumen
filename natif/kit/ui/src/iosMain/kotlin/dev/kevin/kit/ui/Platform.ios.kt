package dev.kevin.kit.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.UIKit.UIApplication
import kotlin.math.floor

/** Sur iOS, il n'y a pas de bouton retour : le glisser depuis le bord ([edgeSwipeBack]) en tient lieu. */
@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) = Unit

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        UIApplication.sharedApplication.idleTimerDisabled = true
        onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}

/** La barre d'état et l'indicateur d'accueil sont réglés par la coquille SwiftUI (iosApp). */
@Composable
actual fun ImmersiveMode() = Unit

actual fun localEpochDay(): Long {
    val now = NSDate()
    val offset = NSCalendar.currentCalendar.timeZone.secondsFromGMTForDate(now)
    return floor((now.timeIntervalSinceReferenceDate + REFERENCE_TO_UNIX + offset.toDouble()) / DAY_SECONDS).toLong()
}

/** Secondes entre le 1er janvier 1970 et la date de référence d'Apple (1er janvier 2001). */
private const val REFERENCE_TO_UNIX = 978_307_200.0
private const val DAY_SECONDS = 86_400.0
