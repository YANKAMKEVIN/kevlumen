package dev.kevin.kevlumen.domain.model

/**
 * Sortes de pièces, avec le code du jeu web.
 * Couleurs : bits additifs rouge = 1, vert = 2, bleu = 4 (3 jaune, 5 magenta, 6 cyan, 7 blanc).
 * Directions : 0 droite, 1 bas, 2 gauche, 3 haut.
 */
enum class PieceKind(
    val code: String,
) {
    SRC("src"),
    CRYS("crys"),
    DARK("dark"),
    WALL("wall"),
    MIR("mir"),
    SPL("spl"),
    PRI("pri"),
    FLT("flt"),
    ;

    /** Nombre d'orientations distinctes : 2 pour un miroir ou un séparateur, 4 pour un prisme, 1 sinon. */
    val orientations: Int
        get() =
            when (this) {
                MIR, SPL -> 2
                PRI -> 4
                else -> 1
            }

    val isRotatable: Boolean get() = orientations > 1

    companion object {
        fun fromCode(code: String?): PieceKind? = entries.firstOrNull { it.code == code }
    }
}

/**
 * Une pièce posée sur une case (données pures, sans animation).
 * [o] : orientation (miroir et séparateur : 0 « / », 1 « \ » ; prisme : direction d'entrée 0..3),
 * [c] : couleur, [d] : direction d'une source, [fixed] : fait partie du niveau, [rot] : pièce fixe orientable.
 */
data class Cell(
    val kind: PieceKind,
    val o: Int? = null,
    val c: Int? = null,
    val d: Int? = null,
    val fixed: Boolean = false,
    val rot: Boolean = false,
)

/** Pièce de la réserve : une sorte et, pour un filtre, sa couleur. */
data class TrayPiece(
    val kind: PieceKind,
    val c: Int? = null,
) {
    /** Clé de réserve : les filtres sont rangés par couleur (« flt3 »), les autres par sorte. */
    val key: String get() = pieceKey(kind, c)
}

fun pieceKey(
    kind: PieceKind,
    c: Int?,
): String = if (kind == PieceKind.FLT) "flt$c" else kind.code

/** Pile de la réserve, regroupée par sorte (les filtres par couleur) ; [n] pièces restantes. */
data class TraySlot(
    val kind: PieceKind,
    val c: Int?,
    val n: Int,
    val key: String,
)
