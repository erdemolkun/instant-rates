package dynoapps.exchange_rates.di

import org.koin.core.qualifier.named

/**
 * Names the app-wide [kotlinx.coroutines.CoroutineScope] for work that must outlive a screen, such
 * as writing an alarm. It lives as long as the process and runs on the main thread.
 */
val ApplicationScope = named("applicationScope")
