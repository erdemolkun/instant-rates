package dynoapps.exchange_rates.di

import dynoapps.exchange_rates.AboutViewModel
import dynoapps.exchange_rates.ChartViewModel
import dynoapps.exchange_rates.LandingViewModel
import dynoapps.exchange_rates.alarm.AddAlarmViewModel
import dynoapps.exchange_rates.alarm.AlarmsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The screens' ViewModels, which the screens get with `koinViewModel()`. */
val viewModelsModule = module {
    viewModel { LandingViewModel(get(), get(), get(), get(), get()) }
    // The chart's route is a parameter: `koinViewModel { parametersOf(route) }`.
    viewModel { route -> ChartViewModel(get(), get(), get(), get(), route.get()) }
    viewModel { AlarmsViewModel(get(), get(), get(ApplicationScope), get(), get()) }
    viewModel { AddAlarmViewModel(get(), get(), get(ApplicationScope)) }
    viewModel { AboutViewModel(get()) }
}
