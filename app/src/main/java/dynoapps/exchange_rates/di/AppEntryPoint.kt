package dynoapps.exchange_rates.di

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.provider.RateSource

/**
 * Singletons for code Hilt doesn't inject, such as the device tests. App code gets its
 * dependencies through constructors or `@Inject` fields instead.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppEntryPoint {
    fun alarmsRepository(): AlarmsRepository

    fun sourcesRepository(): SourcesRepository

    fun ratesRepository(): RatesRepository

    fun rateSources(): Set<@JvmSuppressWildcards RateSource>

    companion object {
        fun from(context: Context): AppEntryPoint =
            EntryPointAccessors.fromApplication(context.applicationContext, AppEntryPoint::class.java)
    }
}
