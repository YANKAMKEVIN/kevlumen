package dev.kevin.kevlumen.presentation.game

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.Hint
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.TraySlot
import dev.kevin.kevlumen.domain.progress.ChestProgress
import dev.kevin.kevlumen.domain.progress.Performance
import dev.kevin.kevlumen.domain.rules.HintReason

/** D'où vient la pièce tenue en main. */
enum class DragFrom { TRAY, BOARD }

/** Pièce tenue en main : sorte, couleur, orientation (un prisme se tourne vers le rayon survolé). */
data class HeldPiece(
    val kind: PieceKind,
    val c: Int?,
    val o: Int,
    val from: DragFrom,
    val slot: Int,
)

/**
 * Écran de victoire. [titleIndex] : titre parmi les titres de victoire, ou -1 pour le dernier niveau ;
 * [performance] : ce que le joueur a réussi (phrase sous le titre) ; [chest] : prochain coffre (nul s'il
 * n'y en a plus), [chestOpened] : un coffre vient de s'ouvrir ; [hintsGained] : indices offerts gagnés ;
 * [streak] : série quotidienne, [streakExtended] : elle vient de gagner un jour.
 */
data class WinInfo(
    val titleIndex: Int,
    val stars: Int,
    val moves: Int,
    val hints: Int,
    val last: Boolean,
    val performance: Performance = Performance.UNAIDED,
    val chest: ChestProgress? = null,
    val chestOpened: Boolean = false,
    val hintsGained: Int = 0,
    val streak: Int = 0,
    val streakExtended: Boolean = false,
)

/**
 * Indice affiché ; [serial] change à chaque appui (l'indice est alors remontré). [reason] : le cristal
 * que l'indice sert et ce qui lui manque ; [free] : indice offert, qui n'a pas coûté d'étoile.
 */
data class ShownHint(
    val hint: Hint,
    val serial: Int,
    val reason: HintReason? = null,
    val free: Boolean = false,
)

data class GameUiState(
    val index: Int,
    val name: String,
    val levelHint: String,
    val w: Int,
    val h: Int,
    val chapter: Int,
    val grid: List<Cell?>,
    val tray: List<TraySlot>,
    val moves: Int = 0,
    val hints: Int = 0,
    val won: Boolean = false,
    /** Partie reprise là où le joueur l'avait laissée. */
    val resumed: Boolean = false,
    val drag: HeldPiece? = null,
    /** Case survolée par la pièce tenue (-1 : aucune). */
    val hover: Int = -1,
    /** Pile choisie d'un toucher, à poser d'un toucher sur une case libre (-1 : aucune). */
    val selected: Int = -1,
    val hint: ShownHint? = null,
    val win: WinInfo? = null,
    val sound: Boolean = true,
    val reducedFx: Boolean = false,
    /** Symboles de couleur sur les cristaux, les sources, les filtres et les rayons. */
    val colorMarks: Boolean = true,
    /** Indices offerts en réserve (ils ne coûtent pas d'étoile). */
    val freeHints: Int = 0,
    /** Le joueur a commencé à jouer : la bulle d'aide s'efface à demi (sauf aux trois premiers niveaux). */
    val touched: Boolean = false,
    /** Change à chaque modification du plateau (pour redessiner). */
    val version: Int = 0,
)
