package dev.kevin.kevlumen.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icônes au trait du jeu web (index.html), sans dépendance. */
object LumenIcons {
    val Levels: ImageVector by lazy {
        stroke(
            "niveaux",
            "M5.5 4h3A1.5 1.5 0 0 1 10 5.5v3A1.5 1.5 0 0 1 8.5 10h-3A1.5 1.5 0 0 1 4 8.5v-3A1.5 1.5 0 0 1 5.5 4z",
            "M15.5 4h3A1.5 1.5 0 0 1 20 5.5v3A1.5 1.5 0 0 1 18.5 10h-3A1.5 1.5 0 0 1 14 8.5v-3A1.5 1.5 0 0 1 15.5 4z",
            "M5.5 14h3A1.5 1.5 0 0 1 10 15.5v3A1.5 1.5 0 0 1 8.5 20h-3A1.5 1.5 0 0 1 4 18.5v-3A1.5 1.5 0 0 1 5.5 14z",
            "M15.5 14h3A1.5 1.5 0 0 1 20 15.5v3A1.5 1.5 0 0 1 18.5 20h-3A1.5 1.5 0 0 1 14 18.5v-3A1.5 1.5 0 0 1 15.5 14z",
        )
    }
    val Undo: ImageVector by lazy { stroke("annuler", "M9 14L4 9l5 -5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11") }
    val Restart: ImageVector by lazy { stroke("recommencer", "M3 12a9 9 0 1 0 3 -6.7L3 8", "M3 3v5h5") }
    val Hint: ImageVector by lazy {
        stroke("indice", "M9 18h6M10 21h4", "M12 3a6 6 0 0 0 -3.6 10.8c.7 .5 1.1 1.3 1.1 2.2h5c0 -.9 .4 -1.7 1.1 -2.2A6 6 0 0 0 12 3z")
    }
    val SoundOn: ImageVector by lazy { stroke("son", "M11 5L6 9H3v6h3l5 4z", "M15.5 8.5a5 5 0 0 1 0 7M18.5 5.5a9 9 0 0 1 0 13") }
    val SoundOff: ImageVector by lazy { stroke("muet", "M11 5L6 9H3v6h3l5 4z", "M22 9l-6 6M16 9l6 6") }
    val Back: ImageVector by lazy { stroke("retour", "M15 18l-6 -6 6 -6") }
    val Lock: ImageVector by lazy {
        stroke("verrou", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2H7a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z", "M8 11V8a4 4 0 0 1 8 0v3")
    }
    val Settings: ImageVector by lazy {
        stroke(
            "reglages",
            "M4 7h10M18 7h2M4 17h4M12 17h8",
            "M16 5a2 2 0 1 1 0 4 2 2 0 0 1 0 -4zM10 15a2 2 0 1 1 0 4 2 2 0 0 1 0 -4z",
        )
    }

    val Help: ImageVector by lazy {
        stroke("aide", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0 -18z", "M9.6 9.4a2.5 2.5 0 1 1 4 2c-.9 .6 -1.6 1.2 -1.6 2.3", "M12 17h.01")
    }
    val Chest: ImageVector by lazy {
        stroke(
            "coffre",
            "M4 10h16v8.5a1.5 1.5 0 0 1 -1.5 1.5h-13A1.5 1.5 0 0 1 4 18.5z",
            "M4 10V8.5A4.5 4.5 0 0 1 8.5 4h7A4.5 4.5 0 0 1 20 8.5V10",
            "M12 12.5v3",
        )
    }
    val Flame: ImageVector by lazy {
        stroke(
            "serie",
            "M12 3c.5 3.2 4.5 5 4.5 9.5a4.5 4.5 0 0 1 -9 0c0 -1.8 .9 -3 1.8 -4 .3 1.4 1.2 2.2 2 2.2 -.8 -2.2 -.3 -5.2 .7 -7.7z",
        )
    }

    /** Étoile pleine (couleur donnée par la teinte de l'icône). */
    val Star: ImageVector by lazy {
        ImageVector
            .Builder("etoile", 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = addPathNodes("M12 2.5l2.9 6.1 6.6 .8 -4.9 4.6 1.3 6.6L12 17.3l-5.9 3.3 1.3 -6.6 -4.9 -4.6 6.6 -.8z"),
                fill = SolidColor(Color.White),
            ).build()
    }

    private fun stroke(
        name: String,
        vararg paths: String,
    ): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
}
