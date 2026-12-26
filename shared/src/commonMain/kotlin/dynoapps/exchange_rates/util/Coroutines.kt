package dynoapps.exchange_rates.util

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Launches [block] in this scope, logging [errorMessage] under [tag] if it fails. */
fun CoroutineScope.launchLogging(tag: String, errorMessage: String, block: suspend CoroutineScope.() -> Unit): Job =
    launch(CoroutineExceptionHandler { _, throwable -> Logger.withTag(tag).e(throwable) { errorMessage } }, block = block)
