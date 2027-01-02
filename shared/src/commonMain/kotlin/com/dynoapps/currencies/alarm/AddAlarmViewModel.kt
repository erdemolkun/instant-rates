package com.dynoapps.currencies.alarm

import androidx.lifecycle.ViewModel
import com.dynoapps.currencies.data.CurrencySource
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.data.SourcesRepository
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import com.dynoapps.currencies.util.launchLogging
import kotlinx.coroutines.CoroutineScope

/** The enabled sources for the add-alarm dialog, and saving the alarm the user enters. */
class AddAlarmViewModel(
    private val sourcesRepository: SourcesRepository,
    private val alarmsRepository: AlarmsRepository,
    private val applicationScope: CoroutineScope,
) : ViewModel() {

    fun enabledSources(): List<CurrencySource> = sourcesRepository.sources.value.filter { it.isEnabled }

    /** Saves the alarm. The saved alarm reaches screens through [AlarmsRepository.alarms]. */
    fun add(value: Float, isAbove: Boolean, source: SourceType, rateType: RateType, valueType: ValueType?) {
        val alarm = Alarm(value = value, isAbove = isAbove, source = source, rateType = rateType, valueType = valueType)
        // In the app scope, so the write finishes even if the screen closes.
        applicationScope.launchLogging(TAG, "Saving alarm failed") { alarmsRepository.add(alarm) }
    }

    private companion object {
        const val TAG = "AddAlarm"
    }
}
