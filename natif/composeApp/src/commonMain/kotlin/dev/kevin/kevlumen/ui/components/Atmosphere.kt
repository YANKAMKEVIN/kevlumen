package dev.kevin.kevlumen.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.fond_aurore
import dev.kevin.kevlumen.resources.fond_filtres
import dev.kevin.kevlumen.resources.fond_ombres
import dev.kevin.kevlumen.resources.fond_prismes
import dev.kevin.kevlumen.resources.fond_reflets
import dev.kevin.kevlumen.resources.fond_separateurs
import dev.kevin.kevlumen.resources.titre
import dev.kevin.kevlumen.ui.board.Motes
import dev.kevin.kevlumen.ui.board.rememberFrameTime
import dev.kevin.kevlumen.ui.theme.LumenColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Fond peint de chaque chapitre, dans l'ordre des chapitres (src/app/art.ts). */
private val CHAPTER_ART: List<DrawableResource> =
    listOf(
        Res.drawable.fond_reflets,
        Res.drawable.fond_separateurs,
        Res.drawable.fond_filtres,
        Res.drawable.fond_prismes,
        Res.drawable.fond_ombres,
        Res.drawable.fond_aurore,
    )

/** Fond d'un chapitre : son visuel peint, assombri sur les bords (src/view/background.ts), et ses poussières lumineuses. */
@Composable
fun ChapterBackdrop(
    chapter: Int,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(LumenColors.Night)) {
        Image(
            painterResource(CHAPTER_ART[chapter.coerceIn(0, CHAPTER_ART.lastIndex)]),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    0.3f to Color(0x5905040B),
                    1f to Color(0x9905040B),
                ),
            ),
        )
        MotesLayer()
    }
}

/** Affiche peinte de l'écran titre, voilée de nuit comme sur le jeu web. */
@Composable
fun TitleBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(LumenColors.Night)) {
        Image(
            painterResource(Res.drawable.titre),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x550A0818), Color(0xAA0A0818)))))
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(0f to Color(0x000A0818), 0.75f to Color(0xCC0A0818))))
    }
}

/** Poussières lumineuses qui montent dans tout l'écran (absentes en effets réduits). */
@Composable
fun MotesLayer(modifier: Modifier = Modifier) {
    if (LocalReducedFx.current) return
    val motes = remember { Motes() }
    val u = LocalDensity.current.density
    val step = remember { FloatArray(1) }
    val time = rememberFrameTime { dt, _ -> step[0] = dt }
    Canvas(modifier.fillMaxSize()) {
        val t = time.floatValue
        with(motes) { drawMotes(step[0], t, size.width, size.height, u) }
    }
}
