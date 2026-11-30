package dev.kevin.kevlumen.presentation.feedback

import dev.kevin.kevlumen.domain.model.Settings
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (rendue depuis le synthé du jeu web, voir natif/outils/sons.ts). */
object Sounds {
    const val CRYSTAL_NOTES = 8
    const val AMBIENCE = "ambiance"
    const val ROTATE = "pivot"
    const val PICK = "prise"
    const val PLACE = "pose"
    const val BACK = "retour"
    const val HINT = "indice"
    const val DARK = "ombre"
    const val WIN = "victoire"

    /** Note de cristal : la gamme monte à chaque cristal allumé. */
    fun crystal(order: Int) = "cristal_${order % CRYSTAL_NOTES}"

    val ALL: List<String> = listOf(AMBIENCE, ROTATE, PICK, PLACE, BACK, HINT, DARK, WIN) + (0 until CRYSTAL_NOTES).map(::crystal)
}

/** Sons et vibrations du jeu, selon les réglages (le bouton son de la barre coupe tout, comme le jeu web). */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> Settings,
) {
    private val sfx: Float get() = settings().let { if (it.sound) it.sfx.toFloat() else 0f }
    private val hapticsOn: Boolean get() = settings().haptics

    private fun play(name: String) {
        val v = sfx
        if (v > 0f) sounds.play(name, v)
    }

    fun rotate() {
        play(Sounds.ROTATE)
        if (hapticsOn) haptics.tick()
    }

    fun pick() {
        play(Sounds.PICK)
        if (hapticsOn) haptics.tick()
    }

    fun place() {
        play(Sounds.PLACE)
        if (hapticsOn) haptics.click()
    }

    fun back() {
        play(Sounds.BACK)
        if (hapticsOn) haptics.tick()
    }

    fun hint() = play(Sounds.HINT)

    /** Un cristal s'allume : cloche de la gamme, plus aiguë à chaque cristal. */
    fun crystal(order: Int) {
        play(Sounds.crystal(order))
        if (hapticsOn) haptics.click()
    }

    /** Un cristal d'ombre est touché par la lumière. */
    fun dark() {
        play(Sounds.DARK)
        if (hapticsOn) haptics.failure()
    }

    fun win() {
        play(Sounds.WIN)
        if (hapticsOn) haptics.success()
    }

    /** Bouton d'interface : un simple effleurement (les boutons du jeu web sont muets). */
    fun ui() {
        if (hapticsOn) haptics.tick()
    }

    /** Nappe d'ambiance (coupée si le son est coupé ou le volume nul). */
    fun music() {
        val s = settings()
        val v = if (s.sound) s.music.toFloat() else 0f
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.AMBIENCE, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)
}
