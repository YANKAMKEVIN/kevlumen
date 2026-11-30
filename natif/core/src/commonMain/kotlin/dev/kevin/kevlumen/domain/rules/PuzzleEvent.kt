package dev.kevin.kevlumen.domain.rules

/** Ce qui vient de se passer dans une partie : l'interface en tire sons, vibrations et animations. */
sealed interface PuzzleEvent {
    data object Load : PuzzleEvent

    data class Place(
        val i: Int,
    ) : PuzzleEvent

    data class Pickup(
        val i: Int,
    ) : PuzzleEvent

    data object Return : PuzzleEvent

    data class Rotate(
        val i: Int,
    ) : PuzzleEvent

    /** Toucher une pièce qui ne tourne pas : petit recul. */
    data class Bump(
        val i: Int,
    ) : PuzzleEvent

    /** Annulation : cases dont la pièce réapparaît. */
    data class Undo(
        val restored: List<Int>,
    ) : PuzzleEvent
}
