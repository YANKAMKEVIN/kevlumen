package dev.kevin.kevlumen.presentation

/** Réglages de lancement. Les parcours automatisés lancent le jeu en mode rapide. */
data class AppConfig(
    /** Rayons dévoilés d'un coup et aucune attente artificielle (écran de victoire immédiat). */
    val fast: Boolean = false,
    val version: String = "",
    /** « Réduire les animations » du système : valeur par défaut du réglage « effets réduits ». */
    val systemReducedMotion: Boolean = false,
)
