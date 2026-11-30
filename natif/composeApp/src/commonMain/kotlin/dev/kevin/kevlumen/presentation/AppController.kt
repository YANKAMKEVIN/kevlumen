package dev.kevin.kevlumen.presentation

import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.presentation.feedback.GameFeedback
import dev.kevin.kevlumen.presentation.feedback.Sounds
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Vie de l'appli hors écrans : charge la banque de sons, suit l'ambiance au gré des réglages,
 * coupe le son quand l'appli passe en arrière-plan, et sait si les effets sont réduits.
 */
class AppController(
    private val observeProgress: ObserveProgressUseCase,
    private val feedback: GameFeedback,
    private val sounds: SoundPlayer,
    private val config: AppConfig,
) {
    var isLoaded: Boolean = false
        private set

    /** Charge les sons (un fichier illisible est ignoré : le jeu reste jouable en silence). */
    suspend fun loadSounds(read: suspend (path: String) -> ByteArray) {
        val bank = LinkedHashMap<String, ByteArray>()
        for (name in Sounds.ALL) {
            try {
                bank[name] = read(soundPath(name))
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                println("Son introuvable : $name (${e.message})")
            }
        }
        sounds.load(bank)
        isLoaded = true
    }

    /** Lance l'ambiance et la suit (son coupé, volume) ; suspend tant que l'appli vit. */
    suspend fun followMusic() {
        observeProgress()
            .map { it.settings.sound to it.settings.music }
            .distinctUntilChanged()
            .collect { feedback.music() }
    }

    /** Effets réduits : le réglage du joueur, sinon celui du système. */
    val reducedFx: Flow<Boolean> =
        observeProgress().map { it.settings.reducedFx ?: config.systemReducedMotion }.distinctUntilChanged()

    fun onBackground(background: Boolean) = feedback.suspend(background)

    fun uiTap() = feedback.ui()

    companion object {
        fun soundPath(name: String) = "files/sons/$name.wav"
    }
}
