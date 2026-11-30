package dev.kevin.kevlumen.domain.model

/** Pièce fixe d'un niveau, à sa place. */
data class LevelCell(
    val x: Int,
    val y: Int,
    val cell: Cell,
)

/** Une étape de la solution enregistrée : une pièce à poser, ou l'orientation d'une pièce fixe ([kind] nul). */
data class SolStep(
    val x: Int,
    val y: Int,
    val kind: PieceKind? = null,
    val o: Int = 0,
    val c: Int? = null,
)

/** Un niveau (données du jeu web, fabriquées par ses outils et vérifiées par le solveur). */
data class Level(
    val w: Int,
    val h: Int,
    val cells: List<LevelCell>,
    val tray: List<TrayPiece>,
    val sol: List<SolStep>,
    val solRot: List<SolStep>,
    val name: String,
    val hint: String,
) {
    val size: Int get() = w * h
}

/** Un chapitre : nom, premier niveau et fin exclue. */
data class Chapter(
    val name: String,
    val first: Int,
    val end: Int,
) {
    val levels: IntRange get() = first until end
}
