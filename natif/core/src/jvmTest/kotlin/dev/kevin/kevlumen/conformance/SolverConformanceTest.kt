package dev.kevin.kevlumen.conformance

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.solver.SolveResult
import dev.kevin.kevlumen.domain.solver.Solver
import dev.kevin.kevlumen.domain.solver.Strategy
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.putJsonArray
import kotlin.test.Test
import kotlin.test.assertEquals

/** Solveur : mêmes états visités et même solution que le jeu web, dans les deux ordres de décision. */
class SolverConformanceTest {
    private val fx = Fixtures.load("solveur")

    private fun solutionJson(r: SolveResult): JsonElement =
        r.solution?.let { s ->
            buildJsonObject {
                putJsonArray("place") { s.place.forEach { add(solStepJson(it, withKind = true)) } }
                putJsonArray("rotate") { s.rotate.forEach { add(solStepJson(it, withKind = false)) } }
            }
        } ?: JsonNull

    @Test
    fun `solve avec chaque strategie`() {
        for (e in fx["runs"]!!.arr) {
            val o = e.obj
            val li = o["level"]!!.i
            val strategy = if (o["strategy"]!!.jsonPrimitive.content == "far") Strategy.FAR else Strategy.NEAR
            val r = Solver.solve(Levels.ALL[li], maxNodes = 200_000, strategy = strategy)
            val what = "niveau $li ($strategy)"
            assertEquals(o["nodes"]!!.i, r.nodes, what)
            assertEquals(o["aborted"]!!.b, r.aborted, what)
            assertEquals(canon(o["solution"]), canon(solutionJson(r)), what)
        }
    }

    @Test
    fun `solveAny trouve une solution a chaque niveau`() {
        for (e in fx["any"]!!.arr) {
            val o = e.obj
            val li = o["level"]!!.i
            val r = Solver.solveAny(Levels.ALL[li])
            assertEquals(o["nodes"]!!.i, r.nodes, "niveau $li")
            assertEquals(o["aborted"]!!.b, r.aborted, "niveau $li")
            assertEquals(canon(o["solution"]), canon(solutionJson(r)), "niveau $li")
            val s = requireNotNull(r.solution)
            assertEquals(true, Solver.checkSolution(Levels.ALL[li], s.place, s.rotate), "niveau $li")
        }
    }

    @Test
    fun `verification d'une solution`() {
        for (e in fx["checks"]!!.arr) {
            val o = e.obj
            val place = o["place"]!!.arr.map { it.solStep() }
            val rotate = o["rotate"]!!.arr.map { it.solStep() }
            assertEquals(o["ok"]!!.b, Solver.checkSolution(Levels.ALL[0], place, rotate), o.toString())
        }
    }

    @Test
    fun `la solution enregistree de chaque niveau gagne`() {
        Levels.ALL.forEachIndexed { i, l -> assertEquals(true, Solver.checkSolution(l, l.sol, l.solRot), "niveau $i") }
    }
}
