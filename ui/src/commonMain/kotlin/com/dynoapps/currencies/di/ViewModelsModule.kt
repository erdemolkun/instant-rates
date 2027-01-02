package com.dynoapps.currencies.di

import com.dynoapps.currencies.AboutViewModel
import com.dynoapps.currencies.ChartViewModel
import com.dynoapps.currencies.LandingViewModel
import com.dynoapps.currencies.alarm.AddAlarmViewModel
import com.dynoapps.currencies.alarm.AlarmsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The screens' ViewModels, which the screens get with `koinViewModel()`. */
internal val viewModelsModule = module {
    viewModel { LandingViewModel(get(), get(), get(), get(), get()) }
    // The chart's rate type is a parameter: `koinViewModel { parametersOf(rateType) }`.
    viewModel { rateType -> ChartViewModel(get(), get(), get(), get(), rateType.get()) }
    viewModel { AlarmsViewModel(get(), get(), get(ApplicationScope), get(), get()) }
    viewModel { AddAlarmViewModel(get(), get(), get(ApplicationScope)) }
    viewModel { AboutViewModel(get()) }
}
