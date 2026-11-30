package dev.kevin.kevlumen.presentation.game

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Trace

/**
 * Ce que montre le plateau à chaque image, hors de Compose (portage de src/view/state.ts) :
 * les rayons affichés (ceux du plateau, ou l'aperçu pendant un glisser), leur apparition
 * progressive depuis les sources, et l'état de chaque cristal selon les rayons déjà dévoilés.
 */
class BoardScene {
    var trace: Trace = EMPTY
        private set

    /** Distance jusqu'où les rayons sont dévoilés. */
    var reveal: Double = REVEAL_DONE
        private set

    private var maxDist = 0.0

    /** Couleur reçue par chaque cristal (0 : rien, ou rayon pas encore arrivé). */
    var got: IntArray = IntArray(0)
        private set

    /** Cristal satisfait (sa couleur exacte ; cristal d'ombre : dans le noir). */
    var ok: BooleanArray = BooleanArray(0)
        private set

    val revealed: Boolean get() = reveal >= REVEAL_DONE / DONE_DIV

    /**
     * Affiche de nouveaux rayons : seule la partie qui a changé est redévoilée, depuis l'endroit où elle
     * diverge des anciens rayons ([initial] : tout est redévoilé depuis les sources).
     */
    fun show(
        nt: Trace,
        initial: Boolean = false,
    ) {
        var div = REVEAL_DONE
        if (!initial && trace !== EMPTY) {
            val old = trace.segments.toHashSet()
            for (s in nt.segments) if (s !in old) div = minOf(div, s.d0)
        } else {
            div = 0.0
        }
        if (div < reveal) reveal = div
        trace = nt
        maxDist = nt.maxDistance
    }

    /** Dévoile tout d'un coup (mode rapide). */
    fun revealAll() {
        reveal = REVEAL_DONE
    }

    /** Avance l'apparition des rayons de [dt] secondes ; vrai quand tout est dévoilé. */
    fun step(dt: Double): Boolean {
        if (!revealed) {
            reveal += dt * REVEAL_SPEED
            if (reveal > maxDist + 1) reveal = REVEAL_DONE
        }
        return revealed
    }

    /** État des cristaux du plateau selon les rayons déjà dévoilés. */
    fun updateCrystals(grid: List<Cell?>) {
        if (got.size != grid.size) {
            got = IntArray(grid.size)
            ok = BooleanArray(grid.size)
        }
        for (i in grid.indices) {
            val g = grid[i]
            if (g == null || (g.kind != PieceKind.CRYS && g.kind != PieceKind.DARK)) {
                got[i] = 0
                ok[i] = false
                continue
            }
            val d = trace.arrival[i]
            val c = if (d != null && d <= reveal + EPS) trace.hits[i] ?: 0 else 0
            got[i] = c
            ok[i] = if (g.kind == PieceKind.CRYS) c == g.c else c == 0
        }
    }

    companion object {
        /** Vitesse d'apparition des rayons (cases par seconde). */
        const val REVEAL_SPEED = 16.0
        const val REVEAL_DONE = 1e9
        private const val DONE_DIV = 10
        private const val EPS = 1e-6
        val EMPTY = Trace(emptyList(), emptyMap(), emptySet(), emptyMap())
    }
}
