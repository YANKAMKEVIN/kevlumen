package dev.kevin.kevlumen.domain.levels

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.Chapter
import dev.kevin.kevlumen.domain.model.Level
import dev.kevin.kevlumen.domain.model.LevelCell
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.SolStep
import dev.kevin.kevlumen.domain.model.TrayPiece

/** Les niveaux et les chapitres du jeu. */
object Levels {
    val ALL: List<Level> get() = LEVEL_DATA
    val CHAPTERS: List<Chapter> get() = CHAPTER_DATA
    val COUNT: Int get() = LEVEL_DATA.size

    fun level(index: Int): Level = LEVEL_DATA[index.coerceIn(0, LEVEL_DATA.lastIndex)]

    /** Chapitre d'un niveau (le premier si hors limites). */
    fun chapterOf(level: Int): Int = CHAPTER_DATA.indexOfFirst { level in it.levels }.coerceAtLeast(0)

    fun isLast(level: Int): Boolean = level == LEVEL_DATA.lastIndex
}

internal fun cell(
    kind: PieceKind,
    x: Int,
    y: Int,
    o: Int? = null,
    c: Int? = null,
    d: Int? = null,
    rot: Boolean = false,
) = LevelCell(x, y, Cell(kind, o, c, d, fixed = true, rot = rot))

internal fun piece(
    kind: PieceKind,
    c: Int? = null,
) = TrayPiece(kind, c)

internal fun step(
    x: Int,
    y: Int,
    kind: PieceKind,
    o: Int,
    c: Int? = null,
) = SolStep(x, y, kind, o, c)

internal fun turn(
    x: Int,
    y: Int,
    o: Int,
) = SolStep(x, y, null, o)
