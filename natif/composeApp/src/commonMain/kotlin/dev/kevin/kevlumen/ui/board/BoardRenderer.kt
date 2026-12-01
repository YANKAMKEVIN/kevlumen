package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.presentation.board.BoardLayout
import dev.kevin.kevlumen.presentation.game.BoardActions
import dev.kevin.kevlumen.presentation.game.GameUiState
import kotlin.random.Random

/** Pièce tenue sous le doigt : position (px) et décalage vers le haut pour la voir. */
class HeldPointer {
    var x = 0f
    var y = 0f
    var lift = 0f
}

/**
 * Une image du plateau (portage de drawPlay, src/view/frame.ts) : plateau, rayons, pièces animées,
 * fantôme d'indice, réserve, pièce tenue et éclats. Gardé d'une image à l'autre.
 */
class BoardRenderer(
    random: Random = Random.Default,
) {
    val anims = PieceAnims()
    val beams = BeamPainter()
    val particles = Particles(random)
    private val rnd = random
    private val lit = HashSet<Int>()
    private var wonAt = -1f

    /** Avance d'une image : animations, éclats des cristaux qui s'allument, feu d'artifice de victoire. */
    @Suppress("LongParameterList", "CyclomaticComplexMethod", "ComplexCondition")
    fun step(
        dt: Float,
        t: Float,
        state: GameUiState,
        actions: BoardActions,
        lay: BoardLayout,
        k: Float,
    ) {
        val scene = actions.scene
        val grid = state.grid
        particles.reduced = state.reducedFx
        anims.sync(grid)
        actions.takePops().forEach { anims.popIn(it, grid.getOrNull(it)) }
        actions.takeBumps().forEach(anims::bump)
        if (scene.ok.size == grid.size) {
            for (i in grid.indices) {
                val g = grid[i] ?: continue
                if (g.kind != PieceKind.CRYS) continue
                val ok = scene.ok[i]
                val cx = lay.cellCenterX(i) * k
                val cy = lay.cellCenterY(i) * k
                if (ok && lit.add(i)) {
                    particles.burst(cx, cy, g.c ?: WHITE, CRYSTAL_BURST, CRYSTAL_SPEED, k)
                    anims.flash(i)
                }
                if (!ok) lit.remove(i)
                if (ok && !state.reducedFx &&
                    rnd.nextFloat() < dt * SPARKLE_RATE
                ) {
                    particles.sparkle(cx, cy, lay.cs * k * .3f, g.c ?: WHITE, k)
                }
            }
        }
        anims.step(dt) { i -> if (grid.getOrNull(i)?.kind == PieceKind.CRYS && scene.ok.getOrElse(i) { false }) 1f else 0f }
        if (state.won && wonAt < 0) wonAt = t
        if (!state.won) wonAt = -1f
        if (state.won && !state.reducedFx && t - wonAt < WIN_FIREWORKS && rnd.nextFloat() < .5f && lit.isNotEmpty()) {
            val i = lit.elementAt(rnd.nextInt(lit.size))
            particles.burst(lay.cellCenterX(i) * k, lay.cellCenterY(i) * k, WIN_COLORS[rnd.nextInt(WIN_COLORS.size)], 4, WIN_SPEED, k)
        }
    }

    /** Burst à la pose d'une pièce. */
    fun placed(
        i: Int,
        c: Int?,
        lay: BoardLayout,
        k: Float,
    ) = particles.burst(lay.cellCenterX(i) * k, lay.cellCenterY(i) * k, c ?: WHITE, PLACE_BURST, 1f, k)

    @Suppress("LongParameterList", "LongMethod")
    fun DrawScope.drawFrame(
        dt: Float,
        t: Float,
        state: GameUiState,
        actions: BoardActions,
        lay: BoardLayout,
        held: HeldPointer,
        k: Float,
        digits: (Int) -> TextLayoutResult,
    ) {
        val scene = actions.scene
        val cs = lay.cs * k
        val grid = state.grid
        val drag = state.drag
        drawBoard(lay, if (drag != null) state.hover else -1, k)
        beams.layout(scene.trace, lay.ox * k, lay.oy * k, cs, scene.reveal)
        with(beams) { draw(cs, t, state.colorMarks) }
        for (i in grid.indices) {
            val g = grid[i] ?: continue
            val x = lay.cellCenterX(i) * k
            val y = lay.cellCenterY(i) * k
            val look = PieceLook(g.kind, g.c, anims.angle.getOrElse(i) { 0f }, anims.pop.getOrElse(i) { 0f })
            val opts =
                if (g.kind == PieceKind.CRYS || g.kind == PieceKind.DARK) {
                    PieceOpts(
                        lit = anims.light.getOrElse(i) { 0f },
                        got = scene.got.getOrElse(i) { 0 },
                        ok = scene.ok.getOrElse(i) { false },
                        marks = state.colorMarks,
                    )
                } else {
                    PieceOpts(ring = g.fixed && g.rot, base = !g.fixed, marks = state.colorMarks)
                }
            drawPiece(look, x, y, cs, opts, t, k)
        }
        state.hint?.let { h ->
            h.reason?.let { r -> drawHintTarget(lay.cellCenterX(r.crystal) * k, lay.cellCenterY(r.crystal) * k, cs, t, k) }
            drawHint(h.hint, lay.cellCenterX(h.hint.i) * k, lay.cellCenterY(h.hint.i) * k, cs, t, k, state.colorMarks)
        }
        drawTray(lay, state.tray, t, state.selected, k, digits, state.colorMarks)
        with(particles) { drawParticles(dt) }
        if (drag != null) {
            val hx = held.x
            val hy = held.y - held.lift
            heldShadow(hx, hy, cs)
            withAlpha(HELD_ALPHA, Rect(hx - cs, hy - cs, hx + cs, hy + cs)) {
                val opts = PieceOpts(base = true, marks = state.colorMarks)
                drawPiece(PieceLook(drag.kind, drag.c, angleFor(drag.kind, drag.o)), hx, hy, cs * HELD_SCALE, opts, t, k)
            }
        }
    }

    private companion object {
        const val WHITE = 7
        const val CRYSTAL_BURST = 26
        const val CRYSTAL_SPEED = 1.2f
        const val PLACE_BURST = 8
        const val SPARKLE_RATE = 6f
        const val WIN_FIREWORKS = 1.2f
        const val WIN_SPEED = 1.6f
        const val HELD_ALPHA = .92f
        const val HELD_SCALE = 1.08f
        val WIN_COLORS = intArrayOf(1, 2, 4, 3, 5, 6, 7)
    }
}
