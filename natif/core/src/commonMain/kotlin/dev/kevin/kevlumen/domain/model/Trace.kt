package dev.kevin.kevlumen.domain.model

/**
 * Segment de rayon, en cases : de ([x0], [y0]) à ([x1], [y1]), couleur [color],
 * distance parcourue au départ [d0] et à l'arrivée [d1] (sert à dévoiler les rayons au fil de l'eau).
 */
data class Segment(
    val x0: Double,
    val y0: Double,
    val x1: Double,
    val y1: Double,
    val color: Int,
    val d0: Double,
    val d1: Double,
)

/**
 * Rayons d'un plateau : segments, couleurs reçues par chaque cristal ([hits]), cases traversées ([lit])
 * et distance à laquelle chaque cristal est atteint ([arrival]). Ordre d'insertion identique au jeu web.
 */
data class Trace(
    val segments: List<Segment>,
    val hits: Map<Int, Int>,
    val lit: Set<Int>,
    val arrival: Map<Int, Int>,
) {
    /** Distance du point le plus lointain atteint par la lumière. */
    val maxDistance: Double get() = segments.maxOfOrNull { it.d1 } ?: 0.0
}

/** Ce que montre un indice : la pièce à poser ou tourner sur la case [i], ou la pièce à retirer. */
data class Hint(
    val i: Int,
    val kind: PieceKind? = null,
    val o: Int? = null,
    val c: Int? = null,
    val rot: Boolean = false,
    val remove: Boolean = false,
)
