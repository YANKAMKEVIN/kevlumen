package dev.kevin.kevlumen.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (tokens) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents (reprises de style.css). */
object Dimens {
    /** Boutons à icône : jamais moins de 44 dp de côté (cible tactile). */
    val iconButton = 48.dp
    val iconButtonSmall = 44.dp
    val icon = 20.dp
    val iconRadius = 14.dp
    val buttonMinWidth = 220.dp
    val buttonHeight = 50.dp

    /** Bouton principal : au moins 240 × 52 dp, sous le pouce. */
    val mainButtonMinWidth = 240.dp
    val mainButtonHeight = 56.dp
    val mainButtonCompact = 52.dp
    val chipHeight = 44.dp
    val levelCell = 70.dp
    val levelRadius = 18.dp
    val cardRadius = 24.dp
    val tipRadius = 14.dp
    val contentMaxWidth = 620.dp
    val cardMaxWidth = 560.dp
    val tipMaxWidth = 560.dp
    val helpIcon = 52.dp
    val starWin = 40.dp
    val chestBarHeight = 10.dp
    val chestBarWidth = 220.dp
    val chestIcon = 26.dp
    val hintBadge = 18.dp
    val hintBubbleMaxWidth = 420.dp
    val star = 11.dp
    val border = 1.dp
    val edgeSwipe = 24.dp
    val compactWidth = 440.dp
}
