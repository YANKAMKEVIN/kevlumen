package dev.kevin.kevlumen.ui.board

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Boucle d'affichage : appelle [onFrame] à chaque image avec le pas de temps (plafonné à 50 ms, comme
 * le jeu web) et renvoie le temps écoulé, que les dessins lisent pour se redessiner seuls (sans
 * recomposer l'écran). Animation infinie : suspendue dans les tests d'interface, qui n'attendent pas.
 */
@Composable
fun rememberFrameTime(onFrame: (dt: Float, t: Float) -> Unit = { _, _ -> }): MutableFloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val callback = rememberUpdatedState(onFrame)
    LaunchedEffect(Unit) {
        var last = -1L
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                val dt = if (last < 0) 0f else ((now - last) / NANOS).coerceIn(0f, MAX_DT)
                last = now
                val t = time.floatValue + dt
                callback.value(dt, t)
                time.floatValue = t
            }
        }
    }
    return time
}

private const val NANOS = 1_000_000_000f
private const val MAX_DT = 0.05f
