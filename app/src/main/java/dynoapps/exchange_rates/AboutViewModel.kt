package dynoapps.exchange_rates

import androidx.lifecycle.ViewModel
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourcesRepository
import kotlinx.coroutines.flow.StateFlow

/** State of the about screen: every source the server lists, also those the user turned off. */
class AboutViewModel(sourcesRepository: SourcesRepository) : ViewModel() {

    val sources: StateFlow<List<CurrencySource>> = sourcesRepository.sources
}
