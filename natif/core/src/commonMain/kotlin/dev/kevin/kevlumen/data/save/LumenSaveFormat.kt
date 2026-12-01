package dev.kevin.kevlumen.data.save

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PartieSave
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.Rewards
import dev.kevin.kevlumen.domain.model.Settings
import dev.kevin.kevlumen.domain.model.Streak
import dev.kevin.kevlumen.domain.progress.RewardRules
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.math.floor

/**
 * Format de sauvegarde de KevLumen, repris du jeu web (src/engine/save.ts) :
 * v1 `{ version, done, snd }`, v2 `{ version, done, settings: { sound } }`,
 * v3 `{ version, done, settings: { sound, reducedFx }, parties }` (format du jeu web),
 * v4 (natif) : v3 + `settings.music`, `settings.sfx` et `settings.haptics`,
 * v5 (natif) : v4 + `settings.colorMarks`, `rewards: { freeHints, chests }` et `streak: { day, count, best }`.
 *
 * Mêmes règles que le web : la version doit être un entier connu ; les niveaux réussis et les réglages
 * sont vérifiés strictement (au moindre écart, la sauvegarde est refusée et le jeu repart de la copie de
 * secours, sinon de zéro) ; une partie en cours illisible est écartée seule, et des récompenses ou une série
 * illisibles repartent de zéro sans toucher aux niveaux réussis.
 */
object LumenSaveFormat : SaveFormat<Progress> {
    override val version = 5

    /** Version du format du jeu web. */
    const val WEB_VERSION = 3

    override val migrations: Map<Int, (JsonObject) -> JsonObject> =
        mapOf(
            1 to { d ->
                requireVersion(d, 1)
                val sound = (d["snd"] as? JsonPrimitive)?.takeIf { !it.isString }?.content
                JsonObject(
                    d - "snd" + ("settings" to JsonObject(mapOf("sound" to JsonPrimitive(sound != "false")))),
                )
            },
            2 to { d ->
                requireVersion(d, 2)
                val settings = (d["settings"] as? JsonObject) ?: JsonObject(emptyMap())
                JsonObject(d + ("settings" to JsonObject(settings + ("reducedFx" to JsonNull))) + ("parties" to JsonObject(emptyMap())))
            },
            3 to { d ->
                requireVersion(d, 3)
                val settings = d["settings"] as? JsonObject
                if (settings == null) {
                    d
                } else {
                    val defaults = Settings()
                    JsonObject(
                        d + (
                            "settings" to
                                JsonObject(
                                    settings + ("music" to JsonPrimitive(defaults.music)) + ("sfx" to JsonPrimitive(defaults.sfx)) +
                                        ("haptics" to JsonPrimitive(defaults.haptics)),
                                )
                        ),
                    )
                }
            },
            4 to { d ->
                requireVersion(d, 4)
                val settings = d["settings"] as? JsonObject
                val marked = settings?.let { JsonObject(it + ("colorMarks" to JsonPrimitive(true))) }
                val withMarks = if (marked == null) d else JsonObject(d + ("settings" to marked))
                JsonObject(withMarks + ("rewards" to rewardsJson(Rewards())) + ("streak" to streakJson(Streak())))
            },
        )

    override fun default() = Progress()

    /** Refuse une version qui n'est pas exactement l'entier attendu (« 3 », 2.5 ou absente). */
    private fun requireVersion(
        d: JsonObject,
        v: Int,
    ) {
        require(Lenient.integer(d["version"]) == v.toLong()) { "Version illisible" }
    }

    override fun sanitize(raw: JsonObject): Progress {
        requireVersion(raw, version)
        val settings = raw["settings"] as? JsonObject ?: throw IllegalArgumentException("Réglages absents")
        val sound = strictBool(settings["sound"])
        val fx = settings["reducedFx"]
        val reducedFx = if (fx == null || fx is JsonNull) null else strictBool(fx)
        val music = Lenient.number(settings["music"])?.takeIf { it in 0.0..1.0 } ?: throw IllegalArgumentException("Musique")
        val sfx = Lenient.number(settings["sfx"])?.takeIf { it in 0.0..1.0 } ?: throw IllegalArgumentException("Effets")
        val done = raw["done"] as? JsonObject ?: throw IllegalArgumentException("Niveaux absents")
        val parties = raw["parties"] as? JsonObject
        return Progress(
            done = done.entries.associate { (k, v) -> levelKey(k) to intIn(v, 1, 3) }.sortedByKey(),
            settings = Settings(sound, reducedFx, music, sfx, strictBool(settings["haptics"]), strictBool(settings["colorMarks"])),
            parties =
                parties
                    ?.entries
                    ?.mapNotNull { (k, v) -> partie(k, v) }
                    ?.toMap()
                    ?.sortedByKey() ?: emptyMap(),
            rewards = runCatching { rewards(raw["rewards"]) }.getOrDefault(Rewards()),
            streak = runCatching { streak(raw["streak"]) }.getOrDefault(Streak()),
        )
    }

    private fun rewards(e: JsonElement?): Rewards {
        val o = e as? JsonObject ?: throw IllegalArgumentException("Récompenses")
        return Rewards(
            freeHints = intIn(o["freeHints"], 0, RewardRules.MAX_FREE_HINTS.toLong()),
            chests = intIn(o["chests"], 0, MAX_CHESTS),
        )
    }

    private fun streak(e: JsonElement?): Streak {
        val o = e as? JsonObject ?: throw IllegalArgumentException("Série")
        val day = o["day"]
        val lastDay = if (day == null || day is JsonNull) null else intIn(day, 0, MAX_DAY).toLong()
        val count = intIn(o["count"], 0, MAX_STREAK)
        val best = intIn(o["best"], 0, MAX_STREAK)
        require((lastDay == null) == (count == 0) && best >= count) { "Série incohérente" }
        return Streak(lastDay, count, best)
    }

    private fun rewardsJson(r: Rewards): JsonObject =
        buildJsonObject {
            put("freeHints", r.freeHints)
            put("chests", r.chests)
        }

    private fun streakJson(s: Streak): JsonObject =
        buildJsonObject {
            put("day", s.lastDay?.let(::JsonPrimitive) ?: JsonNull)
            put("count", s.count)
            put("best", s.best)
        }

    private const val MAX_CHESTS = 1000L

    /** Jours depuis 1970 : jusqu'à l'an 2200 environ. */
    private const val MAX_DAY = 84_000L
    private const val MAX_STREAK = 100_000L

    private fun strictBool(e: JsonElement?): Boolean {
        val p = e as? JsonPrimitive
        require(p != null && !p.isString && (p.content == "true" || p.content == "false")) { "Booléen attendu" }
        return p.content == "true"
    }

    private fun intIn(
        e: JsonElement?,
        lo: Long,
        hi: Long,
    ): Int {
        val v = Lenient.integer(e)
        require(v != null && v in lo..hi) { "Entier hors limites" }
        return v.toInt()
    }

    private val DIGITS = Regex("^\\d+$")

    /** Clé de niveau : chiffres seulement, entre 0 et 29. */
    private fun levelKey(k: String): Int {
        val n = if (DIGITS.matches(k)) k.toIntOrNull() else null
        require(n != null && n in 0 until Levels.COUNT) { "Niveau inconnu" }
        return n
    }

    private fun partie(
        k: String,
        v: JsonElement,
    ): Pair<Int, PartieSave>? = runCatching { levelKey(k) to parsePartie(v) }.getOrNull()

    /** Plus grande case possible (plateaux de 9 × 9 au plus ; marge large). */
    private const val MAX_CELL_INDEX = 255L
    private val PIECE_KEY = Regex("^(mir|spl|pri|flt[1-7])$")

    /** Forme d'une partie en cours (la cohérence avec le niveau est vérifiée par Puzzle.restore). */
    @Suppress("ThrowsCount")
    fun parsePartie(v: JsonElement?): PartieSave {
        val o = v as? JsonObject ?: throw IllegalArgumentException("Partie illisible")
        val placed = o["placed"] as? JsonArray ?: throw IllegalArgumentException("placed")
        val rot = o["rot"] as? JsonArray ?: throw IllegalArgumentException("rot")
        val moves = intIn(o["moves"], 0, 1_000_000)
        val hints = intIn(o["hints"], 0, 10_000)
        return PartieSave(
            placed =
                placed.map { p ->
                    val t = p as? JsonArray
                    require(t != null && t.size == 3) { "Pièce" }
                    val key = (t[1] as? JsonPrimitive)?.takeIf { it.isString }?.content
                    require(key != null && PIECE_KEY.matches(key)) { "Clé" }
                    PartieSave.Placed(intIn(t[0], 0, MAX_CELL_INDEX), key, intIn(t[2], 0, 3))
                },
            rot =
                rot.map { r ->
                    val t = r as? JsonArray
                    require(t != null && t.size == 2) { "Rotation" }
                    PartieSave.Turned(intIn(t[0], 0, MAX_CELL_INDEX), intIn(t[1], 0, 3))
                },
            moves = moves,
            hints = hints,
        )
    }

    /** Une partie en cours bien formée ? (même règle que `isValidPartie` du jeu web). */
    fun isValidPartie(v: JsonElement?): Boolean = runCatching { parsePartie(v) }.isSuccess

    override fun encode(data: Progress): String = toJson(data, web = false).toString()

    /**
     * Sauvegarde en JSON, mêmes champs et même ordre que le jeu web ; [web] : format v3 du jeu web
     * (sans les réglages propres aux applis natives).
     */
    fun toJson(
        p: Progress,
        web: Boolean,
    ): JsonObject =
        buildJsonObject {
            put("version", if (web) WEB_VERSION else version)
            putJsonObject("done") { p.done.sortedByKey().forEach { (k, v) -> put(k.toString(), v) } }
            putJsonObject("settings") {
                put("sound", p.settings.sound)
                put("reducedFx", p.settings.reducedFx?.let(::JsonPrimitive) ?: JsonNull)
                if (!web) {
                    num("music", p.settings.music)
                    num("sfx", p.settings.sfx)
                    put("haptics", p.settings.haptics)
                    put("colorMarks", p.settings.colorMarks)
                }
            }
            putJsonObject("parties") {
                p.parties.sortedByKey().forEach { (k, s) ->
                    putJsonObject(k.toString()) {
                        putJsonArray("placed") {
                            s.placed.forEach {
                                addJsonArray {
                                    add(it.i)
                                    add(it.key)
                                    add(it.o)
                                }
                            }
                        }
                        putJsonArray("rot") {
                            s.rot.forEach {
                                addJsonArray {
                                    add(it.i)
                                    add(it.o)
                                }
                            }
                        }
                        put("moves", s.moves)
                        put("hints", s.hints)
                    }
                }
            }
            if (!web) {
                put("rewards", rewardsJson(p.rewards))
                put("streak", streakJson(p.streak))
            }
        }

    /** Même ordre de clés partout (multiplateforme : pas de TreeMap hors JVM). */
    private fun <V> Map<Int, V>.sortedByKey(): Map<Int, V> = entries.sortedBy { it.key }.associate { it.key to it.value }

    private fun JsonObjectBuilder.num(
        key: String,
        v: Double,
    ) {
        if (v == floor(v)) put(key, v.toLong()) else put(key, v)
    }
}
