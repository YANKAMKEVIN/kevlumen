package dev.kevin.kevlumen.presentation

import dev.kevin.kit.ui.localEpochDay

/** Réglages de lancement. Les parcours automatisés lancent le jeu en mode rapide. */
data class AppConfig(
    /** Rayons dévoilés d'un coup et aucune attente artificielle (écran de victoire immédiat). */
    val fast: Boolean = false,
    val version: String = "",
    /** « Réduire les animations » du système : valeur par défaut du réglage « effets réduits ». */
    val systemReducedMotion: Boolean = false,
    /** Jour courant à l'heure locale, en jours depuis 1970 (série quotidienne) ; fixé dans les tests. */
    val today: () -> Long = ::localEpochDay,
)
