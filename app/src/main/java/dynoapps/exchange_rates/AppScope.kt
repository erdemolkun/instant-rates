package dynoapps.exchange_rates

import dynoapps.exchange_rates.util.launchLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

/**
 * Global access to [AppContainer.applicationScope] for code that doesn't get the scope through
 * its constructor yet. It is removed in part 4 of docs/plans/repositories-and-stateflow.md.
 */
object AppScope {

    /** Launches [block] in the application scope, logging [errorMessage] under [tag] if it fails. */
    fun launch(tag: String, errorMessage: String, block: suspend CoroutineScope.() -> Unit): Job =
        App.getInstance().container.applicationScope.launchLogging(tag, errorMessage, block)
}
