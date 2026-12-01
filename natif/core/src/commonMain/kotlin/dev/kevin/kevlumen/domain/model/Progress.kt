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
    /** Symboles de couleur (triangle rouge, carré vert, rond bleu) sur les cristaux, les sources et les rayons. */
    val colorMarks: Boolean = true,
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

/**
 * Récompenses : indices offerts en réserve (ils ne coûtent pas d'étoile) et coffres déjà ouverts
 * (un coffre tous les dix niveaux réussis).
 */
data class Rewards(
    val freeHints: Int = 0,
    val chests: Int = 0,
)

/**
 * Série quotidienne : dernier jour où un niveau a été réussi ([lastDay], en jours depuis 1970, heure
 * locale ; nul si jamais), jours d'affilée en cours et meilleure série.
 */
data class Streak(
    val lastDay: Long? = null,
    val count: Int = 0,
    val best: Int = 0,
)

/** Progression du joueur : meilleures étoiles par niveau, réglages, parties en cours, récompenses, série. */
data class Progress(
    val done: Map<Int, Int> = emptyMap(),
    val settings: Settings = Settings(),
    val parties: Map<Int, PartieSave> = emptyMap(),
    val rewards: Rewards = Rewards(),
    val streak: Streak = Streak(),
)
