package dev.kevin.kevlumen.ui.theme

import androidx.compose.ui.graphics.Color

/** Palette du jeu web (style.css) : nuit violette profonde, verre sombre, encre lavande, or des étoiles. */
object LumenColors {
    val Night = Color(0xFF07060F)
    val Night2 = Color(0xFF0A0818)
    val Ink = Color(0xFFEFEAFF)
    val Dim = Color(0x9EEFEAFF)
    val Faint = Color(0x59EFEAFF)
    val Accent = Color(0xFFB9A8FF)

    /** Verre des boutons et de la bulle d'aide (opaque sur mobile, comme l'appli Android web). */
    val Glass = Color(0xDB16122C)
    val GlassLight = Color(0x12FFFFFF)

    /** Verre presque opaque de la bulle d'indice, posée par-dessus le plateau : le texte y reste lisible. */
    val HintGlass = Color(0xF216122C)
    val Line = Color(0x1FFFFFFF)
    val LineStrong = Color(0x38FFFFFF)
    val Card = Color(0xBF1C1638)
    val Gold = Color(0xFFFFD36B)
    val Current = Color(0xB37DFFB0)
    val Danger = Color(0xFFFF7A8C)
    val Scrim = Color(0xD107060F)

    /** Dégradé du titre « KevLumen » (rouge, or, vert, cyan, violet). */
    val TitleGradient =
        listOf(Color(0xFFFF5F7E), Color(0xFFFFD36B), Color(0xFF7DFFB0), Color(0xFF6FD8FF), Color(0xFFB88BFF))

    /**
     * Couleur d'action, la seule du jeu : l'or du bouton principal (« avancer »). Le texte posé dessus
     * est la nuit du fond ([OnAction]), pour un contraste très supérieur à 4,5:1.
     */
    val Action = Color(0xFFFFD36B)
    val ActionFill = listOf(Color(0xFFFFE39A), Color(0xFFFFC24D))
    val ActionEdge = Color(0x99FFFFFF)
    val OnAction = Color(0xFF07060F)
}
