package dev.kevin.kevlumen.domain.model

/** Réglages. [reducedFx] nul : suivre le réglage « animations réduites » du système. */
data class Settings(
    /** Son et musique (bouton de la barre du haut, comme le jeu web). */
    val sound: Boolean = true,
    val reducedFx: Boolean? = null,
    /** Volumes (0..1) et vibrations : réglages propres aux applis natives. */
    val music: Double = 0.5,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
)

/**
 * Partie en cours d'un niveau : pièces posées depuis la réserve (case, clé de réserve, orientation),
 * orientation des pièces fixes orientables (case, orientation), coups joués, indices utilisés.
 */
data class PartieSave(
    val placed: List<Placed>,
    val rot: List<Turned>,
    val moves: Int,
    val hints: Int,
) {
    data class Placed(
        val i: Int,
        val key: String,
        val o: Int,
    )

    data class Turned(
        val i: Int,
        val o: Int,
    )
}

/** Progression du joueur : meilleures étoiles par niveau, réglages, parties en cours. */
data class Progress(
    val done: Map<Int, Int> = emptyMap(),
    val settings: Settings = Settings(),
    val parties: Map<Int, PartieSave> = emptyMap(),
)
