package dev.kevin.kevlumen.ui

import dev.kevin.kevlumen.ui.board.ColorMarks
import dev.kevin.kevlumen.ui.board.RayColors
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Lisibilité des sept couleurs de lumière : écart de couleur (ΔE, CIE 1976) entre toutes les paires, en
 * vision normale puis en simulant la protanopie, la deutéranopie et la tritanopie (matrices de Viénot,
 * Brettel et Mollon, 1999). En dessous de 10, deux couleurs se confondent : ces paires existent (vert et
 * cyan en tritanopie), donc chaque couleur doit aussi se lire par ses symboles.
 */
class ColorVisionTest {
    private val colors = 1..7

    private fun linear(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun lab(l: DoubleArray): DoubleArray {
        val x = (0.4124 * l[0] + 0.3576 * l[1] + 0.1805 * l[2]) / 0.95047
        val y = 0.2126 * l[0] + 0.7152 * l[1] + 0.0722 * l[2]
        val z = (0.0193 * l[0] + 0.1192 * l[1] + 0.9505 * l[2]) / 1.08883

        fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
        return doubleArrayOf(116 * f(y) - 16, 500 * (f(x) - f(y)), 200 * (f(y) - f(z)))
    }

    private fun seen(
        c: Int,
        m: Array<DoubleArray>,
    ): DoubleArray {
        val l = RayColors.rgb(c).map(::linear)
        return lab(DoubleArray(3) { i -> (m[i][0] * l[0] + m[i][1] * l[1] + m[i][2] * l[2]).coerceIn(0.0, 1.0) })
    }

    private fun deltaE(
        a: Int,
        b: Int,
        m: Array<DoubleArray>,
    ): Double {
        val p = seen(a, m)
        val q = seen(b, m)
        return sqrt((p[0] - q[0]).pow(2) + (p[1] - q[1]).pow(2) + (p[2] - q[2]).pow(2))
    }

    private fun pairs() = colors.flatMap { a -> colors.filter { it > a }.map { b -> a to b } }

    @Test
    fun `en vision normale les sept couleurs sont bien separees`() {
        val closest = pairs().minOf { (a, b) -> deltaE(a, b, NORMAL) }
        assertTrue(closest >= 40.0, "écart minimal $closest")
    }

    @Test
    fun `les couleurs qui se confondent pour un daltonien ont des symboles differents`() {
        var confusable = 0
        for ((name, m) in SIMULATIONS) {
            for ((a, b) in pairs()) {
                if (deltaE(a, b, m) >= CONFUSION) continue
                confusable++
                assertTrue(ColorMarks.signature(a) != ColorMarks.signature(b), "$name : couleurs $a et $b sans symbole distinct")
            }
        }
        assertTrue(confusable > 0, "la palette seule ne suffit pas : le contrôle doit rester utile")
    }

    @Test
    fun `chaque couleur a une signature de symboles unique`() {
        assertEquals(7, colors.map(ColorMarks::signature).toSet().size)
        assertEquals("T", ColorMarks.signature(1))
        assertEquals("C", ColorMarks.signature(2))
        assertEquals("R", ColorMarks.signature(4))
        assertEquals("TC", ColorMarks.signature(3))
        assertEquals("TCR", ColorMarks.signature(7))
        assertEquals(listOf(1, 4), ColorMarks.parts(5))
        assertEquals(emptyList(), ColorMarks.parts(0))
    }

    private companion object {
        /** Sous cet écart, deux couleurs sont trop proches pour porter seules une règle du jeu. */
        const val CONFUSION = 20.0
        val NORMAL = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        val SIMULATIONS =
            mapOf(
                "protanopie" to
                    arrayOf(
                        doubleArrayOf(0.11238, 0.88762, 0.0),
                        doubleArrayOf(0.11238, 0.88762, 0.0),
                        doubleArrayOf(0.00401, -0.00401, 1.0),
                    ),
                "deutéranopie" to
                    arrayOf(
                        doubleArrayOf(0.29275, 0.70725, 0.0),
                        doubleArrayOf(0.29275, 0.70725, 0.0),
                        doubleArrayOf(-0.02234, 0.02234, 1.0),
                    ),
                "tritanopie" to
                    arrayOf(
                        doubleArrayOf(1.0, 0.14461, -0.14461),
                        doubleArrayOf(0.0, 0.85924, 0.14076),
                        doubleArrayOf(0.0, 0.85924, 0.14076),
                    ),
            )
    }
}
