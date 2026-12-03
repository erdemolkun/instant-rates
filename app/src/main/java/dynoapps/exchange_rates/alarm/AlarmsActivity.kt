package dynoapps.exchange_rates.alarm

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dynoapps.exchange_rates.appContainer
import dynoapps.exchange_rates.BaseActivity
import dynoapps.exchange_rates.ui.compose.setRatesContent

class AlarmsActivity : BaseActivity() {

    private val viewModel: AlarmsViewModel by viewModels {
        viewModelFactory {
            initializer {
                val container = appContainer
                AlarmsViewModel(container.alarmsRepository, container.sourcesRepository, container.applicationScope)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setRatesContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            AlarmsScreen(
                items = state.items,
                alarmsEnabled = state.alarmsEnabled,
                onAlarmsEnabledChange = viewModel::setAlarmsEnabled,
                onAlarmEnabledChange = viewModel::setAlarmEnabled,
                onDelete = viewModel::deleteAlarm,
                // A saved alarm arrives through the repository, so nothing to do on save.
                onAdd = { AlarmManager.addAlarmDialog(this) },
                onBack = ::finish,
            )
        }
    }
}
