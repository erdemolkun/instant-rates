package dynoapps.exchange_rates.alarm

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dynoapps.exchange_rates.BaseActivity
import dynoapps.exchange_rates.ui.compose.setRatesContent
import javax.inject.Inject

@AndroidEntryPoint
class AlarmsActivity : BaseActivity() {

    private val viewModel: AlarmsViewModel by viewModels()

    @Inject lateinit var addAlarm: AddAlarmLauncher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setRatesContent(themeMode) {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            AlarmsScreen(
                items = state.items,
                alarmsEnabled = state.alarmsEnabled,
                onAlarmsEnabledChange = viewModel::setAlarmsEnabled,
                onAlarmEnabledChange = viewModel::setAlarmEnabled,
                onDelete = viewModel::deleteAlarm,
                // A saved alarm arrives through the repository, so nothing to do on save.
                onAdd = { addAlarm.show(this) },
                onBack = ::finish,
            )
        }
    }
}
