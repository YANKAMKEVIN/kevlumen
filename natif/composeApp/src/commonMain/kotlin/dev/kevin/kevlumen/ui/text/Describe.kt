package dev.kevin.kevlumen.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.cell_empty
import dev.kevin.kevlumen.resources.cell_piece
import dev.kevin.kevlumen.resources.cell_pos
import dev.kevin.kevlumen.resources.color_fem
import dev.kevin.kevlumen.resources.color_masc
import dev.kevin.kevlumen.resources.crystal_off
import dev.kevin.kevlumen.resources.crystal_on
import dev.kevin.kevlumen.resources.dark_hit
import dev.kevin.kevlumen.resources.dark_ok
import dev.kevin.kevlumen.resources.fixed_rotatable
import dev.kevin.kevlumen.resources.from_dir
import dev.kevin.kevlumen.resources.movable
import dev.kevin.kevlumen.resources.piece_crys
import dev.kevin.kevlumen.resources.piece_dark
import dev.kevin.kevlumen.resources.piece_flt
import dev.kevin.kevlumen.resources.piece_mir
import dev.kevin.kevlumen.resources.piece_pri
import dev.kevin.kevlumen.resources.piece_spl
import dev.kevin.kevlumen.resources.piece_src
import dev.kevin.kevlumen.resources.piece_wall
import dev.kevin.kevlumen.resources.prism_from
import dev.kevin.kevlumen.resources.source_toward
import dev.kevin.kevlumen.resources.tilt_backslash
import dev.kevin.kevlumen.resources.tilt_slash
import dev.kevin.kevlumen.resources.toward_dir
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * Mots pour décrire le plateau aux lecteurs d'écran (portage de src/view/describe.ts), lus une fois
 * dans les ressources puis assemblés sans Compose.
 */
@Immutable
data class BoardWords(
    val masc: List<String>,
    val fem: List<String>,
    val from: List<String>,
    val toward: List<String>,
    val src: String,
    val crys: String,
    val dark: String,
    val wall: String,
    val mir: String,
    val spl: String,
    val pri: String,
    val flt: String,
    val slash: String,
    val backslash: String,
    val prismFrom: String,
    val sourceToward: String,
    val on: String,
    val off: String,
    val darkHit: String,
    val darkOk: String,
    val fixedRot: String,
    val movable: String,
    val pos: String,
    val empty: String,
    val piece: String,
) {
    /** Nom d'une sorte de pièce, avec sa couleur. */
    fun name(
        kind: PieceKind,
        c: Int?,
    ): String {
        val col = (c ?: WHITE).coerceIn(0, WHITE)
        return when (kind) {
            PieceKind.SRC -> src.fill(fem.getOrElse(col) { "" })
            PieceKind.CRYS -> crys.fill(masc.getOrElse(col) { "" })
            PieceKind.DARK -> dark
            PieceKind.WALL -> wall
            PieceKind.MIR -> mir
            PieceKind.SPL -> spl
            PieceKind.PRI -> pri
            PieceKind.FLT -> flt.fill(masc.getOrElse(col) { "" })
        }
    }

    /** Orientation lisible d'une pièce, ou "" si elle n'en a pas. */
    fun orientation(g: Cell): String =
        when (g.kind) {
            PieceKind.MIR, PieceKind.SPL -> if ((g.o ?: 0) != 0) backslash else slash
            PieceKind.PRI -> prismFrom.fill(from.getOrElse(g.o ?: 0) { "" })
            PieceKind.SRC -> sourceToward.fill(toward.getOrElse(g.d ?: 0) { "" })
            else -> ""
        }

    /** Description complète d'une case : position, pièce, orientation, état d'un cristal. */
    fun cell(
        g: Cell?,
        i: Int,
        w: Int,
        got: Int,
    ): String {
        val p = pos.fill((i % w + 1).toString(), (i / w + 1).toString())
        if (g == null) return empty.fill(p)
        val parts = mutableListOf(name(g.kind, g.c))
        orientation(g).takeIf { it.isNotEmpty() }?.let(parts::add)
        if (g.kind == PieceKind.CRYS) parts += if (got == g.c) on else off
        if (g.kind == PieceKind.DARK) parts += if (got != 0) darkHit else darkOk
        if (g.fixed && g.rot) {
            parts += fixedRot
        } else if (!g.fixed && g.kind != PieceKind.WALL) {
            parts += movable
        }
        return piece.fill(p, parts.joinToString(", "))
    }

    private companion object {
        const val WHITE = 7
    }
}

/** Remplit les marqueurs %1$s / %1$d d'un texte déjà lu dans les ressources. */
fun String.fill(vararg args: String): String {
    var out = this
    args.forEachIndexed { k, a ->
        out = out.replace("%${k + 1}\$s", a).replace("%${k + 1}\$d", a)
    }
    return out
}

@Composable
fun rememberBoardWords(): BoardWords =
    BoardWords(
        masc = stringArrayResource(Res.array.color_masc),
        fem = stringArrayResource(Res.array.color_fem),
        from = stringArrayResource(Res.array.from_dir),
        toward = stringArrayResource(Res.array.toward_dir),
        src = stringResource(Res.string.piece_src),
        crys = stringResource(Res.string.piece_crys),
        dark = stringResource(Res.string.piece_dark),
        wall = stringResource(Res.string.piece_wall),
        mir = stringResource(Res.string.piece_mir),
        spl = stringResource(Res.string.piece_spl),
        pri = stringResource(Res.string.piece_pri),
        flt = stringResource(Res.string.piece_flt),
        slash = stringResource(Res.string.tilt_slash),
        backslash = stringResource(Res.string.tilt_backslash),
        prismFrom = stringResource(Res.string.prism_from),
        sourceToward = stringResource(Res.string.source_toward),
        on = stringResource(Res.string.crystal_on),
        off = stringResource(Res.string.crystal_off),
        darkHit = stringResource(Res.string.dark_hit),
        darkOk = stringResource(Res.string.dark_ok),
        fixedRot = stringResource(Res.string.fixed_rotatable),
        movable = stringResource(Res.string.movable),
        pos = stringResource(Res.string.cell_pos),
        empty = stringResource(Res.string.cell_empty),
        piece = stringResource(Res.string.cell_piece),
    )
