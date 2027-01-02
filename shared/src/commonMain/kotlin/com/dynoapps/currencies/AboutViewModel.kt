package com.dynoapps.currencies

import androidx.lifecycle.ViewModel
import com.dynoapps.currencies.data.CurrencySource
import com.dynoapps.currencies.data.SourcesRepository
import kotlinx.coroutines.flow.StateFlow

/** State of the about screen: every source the server lists, also those the user turned off. */
class AboutViewModel(sourcesRepository: SourcesRepository) : ViewModel() {

    val sources: StateFlow<List<CurrencySource>> = sourcesRepository.sources
}
