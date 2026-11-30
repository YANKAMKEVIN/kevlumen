package dev.kevin.kevlumen.presentation.board

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Une pile de la réserve à l'écran : centre, côté, numéro de pile. */
data class SlotBox(
    val x: Float,
    val y: Float,
    val s: Float,
    val i: Int,
)

/** Cadre de la réserve : en bas, ou à droite ([vert]) sur un écran large. */
data class TrayBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val vert: Boolean,
)

/**
 * Mise en page du plateau et de la réserve (portage de src/view/layout.ts), en points d'écran
 * (dp). [cs] : côté d'une case, ([ox], [oy]) : coin du plateau.
 */
data class BoardLayout(
    val cs: Float,
    val ox: Float,
    val oy: Float,
    val tray: TrayBox,
    val slots: List<SlotBox>,
    val w: Int,
    val h: Int,
) {
    /** Case sous le point, ou -1. */
    fun cellAt(
        px: Float,
        py: Float,
    ): Int {
        val x = floor((px - ox) / cs).toInt()
        val y = floor((py - oy) / cs).toInt()
        return if (x < 0 || y < 0 || x >= w || y >= h) -1 else y * w + x
    }

    /** Pile de la réserve sous le point (avec une marge pour le doigt), ou null. */
    fun slotAt(
        px: Float,
        py: Float,
    ): SlotBox? = slots.firstOrNull { abs(px - it.x) < it.s / 2 + SLOT_MARGIN && abs(py - it.y) < it.s / 2 + SLOT_MARGIN }

    fun cellCenterX(i: Int): Float = ox + ((i % w) + HALF) * cs

    fun cellCenterY(i: Int): Float = oy + ((i / w) + HALF) * cs

    companion object {
        const val PAD = 14f
        const val TRAY_SIDE = 110f
        const val TRAY_BOTTOM = 112f
        const val MAX_CELL = 104f
        const val MIN_CELL = 28f
        private const val MIN_TOP = 72f
        private const val HUD_GAP = 6f
        private const val TIP_GAP = 10f
        private const val WIDE_RATIO = 1.2f
        private const val SLOT_MIN = 52f
        private const val SLOT_MAX = 74f
        private const val SLOT_RATIO = 0.95f
        private const val SLOT_GAP = 12f
        private const val SLOT_RAISE = 4f
        private const val SLOT_MARGIN = 6f
        private const val HALF = 0.5f

        /** Écran large : la réserve passe à droite. */
        fun isWide(
            vw: Float,
            vh: Float,
        ): Boolean = vw > vh * WIDE_RATIO

        /** « depuis le bas » n'est vrai que si la réserve est en bas (sinon elle est à droite). */
        fun hintFor(
            text: String,
            vw: Float,
            vh: Float,
        ): String = if (isWide(vw, vh)) text.replace("depuis le bas", "depuis la droite") else text

        /**
         * Plateau de [w] × [h] cases et [slots] piles dans un écran [vw] × [vh] ; le plateau commence sous
         * la barre du haut ([hudBottom]) et sous la bulle d'aide ([tipBottom], 0 si absente).
         */
        @Suppress("LongParameterList")
        fun compute(
            vw: Float,
            vh: Float,
            hudBottom: Float,
            tipBottom: Float,
            w: Int,
            h: Int,
            slots: Int,
        ): BoardLayout {
            val top = max(max(MIN_TOP, ceil(hudBottom) + HUD_GAP), if (tipBottom > 0f) ceil(tipBottom) + TIP_GAP else 0f)
            val vert = isWide(vw, vh)
            val tw = if (vert) TRAY_SIDE else vw
            val th = if (vert) vh else TRAY_BOTTOM
            val aw = vw - PAD * 2 - (if (vert) tw else 0f)
            val ah = vh - top - PAD - (if (vert) 0f else th)
            val cs = max(floor(min(min(aw / w, ah / h), MAX_CELL)), MIN_CELL)
            val tray = TrayBox(if (vert) vw - tw else 0f, if (vert) 0f else vh - th, tw, th, vert)
            return BoardLayout(
                cs = cs,
                ox = (PAD + (aw - cs * w) / 2).roundToInt().toFloat(),
                oy = (top + (ah - cs * h) / 2).roundToInt().toFloat(),
                tray = tray,
                slots = layoutSlots(tray, slots, cs, vw, vh),
                w = w,
                h = h,
            )
        }

        private fun layoutSlots(
            t: TrayBox,
            n: Int,
            cs: Float,
            vw: Float,
            vh: Float,
        ): List<SlotBox> {
            val sz = min(SLOT_MAX, max(SLOT_MIN, cs * SLOT_RATIO))
            val total = n * sz + (n - 1) * SLOT_GAP
            return (0 until n).map { i ->
                if (t.vert) {
                    SlotBox(t.x + t.w / 2, vh / 2 - total / 2 + sz / 2 + i * (sz + SLOT_GAP), sz, i)
                } else {
                    SlotBox(vw / 2 - total / 2 + sz / 2 + i * (sz + SLOT_GAP), t.y + t.h / 2 - SLOT_RAISE, sz, i)
                }
            }
        }
    }
}
