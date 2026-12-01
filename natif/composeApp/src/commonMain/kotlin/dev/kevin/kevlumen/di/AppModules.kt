package dev.kevin.kevlumen.di

import dev.kevin.kevlumen.data.repository.ProgressRepositoryImpl
import dev.kevin.kevlumen.domain.repository.ProgressRepository
import dev.kevin.kevlumen.domain.usecase.LoadLevelUseCase
import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.domain.usecase.RecordWinUseCase
import dev.kevin.kevlumen.domain.usecase.ResetProgressUseCase
import dev.kevin.kevlumen.domain.usecase.SavePartieUseCase
import dev.kevin.kevlumen.domain.usecase.SpendFreeHintUseCase
import dev.kevin.kevlumen.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kevlumen.presentation.AppController
import dev.kevin.kevlumen.presentation.feedback.GameFeedback
import dev.kevin.kevlumen.presentation.game.GameDeps
import dev.kevin.kevlumen.presentation.game.GameViewModel
import dev.kevin.kevlumen.presentation.levels.LevelsViewModel
import dev.kevin.kevlumen.presentation.navigation.AppNavigator
import dev.kevin.kevlumen.presentation.settings.SettingsViewModel
import dev.kevin.kevlumen.presentation.title.TitleViewModel
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { ResetProgressUseCase(get()) }
        factory { LoadLevelUseCase(get()) }
        factory { SavePartieUseCase(get()) }
        factory { RecordWinUseCase(get()) }
        factory { SpendFreeHintUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get(), get()) }
        factory { GameDeps(get(), get(), get(), get(), get(), get(), get(), get()) }
        viewModel { TitleViewModel(get(), get(), get()) }
        viewModel { LevelsViewModel(get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get(), get(), get()) }
        viewModel { (level: Int) -> GameViewModel(level, get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
