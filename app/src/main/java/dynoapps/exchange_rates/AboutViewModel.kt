package dynoapps.exchange_rates

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourcesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** State of the about screen: every source the server lists, also those the user turned off. */
@HiltViewModel
class AboutViewModel @Inject constructor(sourcesRepository: SourcesRepository) : ViewModel() {

    val sources: StateFlow<List<CurrencySource>> = sourcesRepository.sources
}
