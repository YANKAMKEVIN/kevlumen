package dev.kevin.kevlumen.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/** Effleurement d'un bouton d'interface (fourni par l'appli, muet dans les aperçus). */
val LocalUiFeedback = staticCompositionLocalOf<() -> Unit> { {} }

/** Effets réduits (réglage du joueur, sinon du système) : moins d'éclats, pas d'animations décoratives. */
val LocalReducedFx = staticCompositionLocalOf { false }
