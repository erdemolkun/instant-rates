package dynoapps.exchange_rates.di

import javax.inject.Qualifier

/**
 * The app-wide [kotlinx.coroutines.CoroutineScope] for work that must outlive a screen, such as
 * writing an alarm. It lives as long as the process and runs on the main thread.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
