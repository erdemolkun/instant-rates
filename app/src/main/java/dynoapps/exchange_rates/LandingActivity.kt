package dynoapps.exchange_rates

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.core.content.ContextCompat
import dynoapps.exchange_rates.alarm.AlarmManager
import dynoapps.exchange_rates.data.RatesHolder
import dynoapps.exchange_rates.ui.compose.PickerDialog
import dynoapps.exchange_rates.ui.compose.PickerDialogs
import dynoapps.exchange_rates.ui.compose.setRatesContent
import dynoapps.exchange_rates.util.RateUtils

class LandingActivity : BaseServiceActivity() {

    private val viewModel: LandingViewModel by viewModels {
        viewModelFactory {
            initializer {
                LandingViewModel(
                    App.getInstance().container.sourcesRepository,
                    sellLabel = getString(R.string.sell),
                    buyLabel = getString(R.string.buy),
                )
            }
        }
    }

    // Alarm notifications are simply not shown when the permission is denied.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setRatesContent {
            var openDialog by rememberSaveable { mutableStateOf<PickerDialog?>(null) }
            val sources by viewModel.sources.collectAsStateWithLifecycle()
            val selectedInterval by viewModel.selectedIntervalIndex.collectAsStateWithLifecycle()
            LandingScreen(
                rows = viewModel.rows,
                intervalSelection = viewModel.intervalSelection,
                onCardClick = ::openChart,
                onCardLongClick = ::offerAlarm,
                onMenuClick = ::showNavigationSheet,
                onIntervalClick = { openDialog = PickerDialog.Interval },
                onSourcesClick = { openDialog = PickerDialog.Sources },
                onAddAlarmClick = { AlarmManager.addAlarmDialog(this) },
            )
            PickerDialogs(
                open = openDialog,
                sources = sources,
                intervalOptions = viewModel.intervalOptions,
                selectedInterval = selectedInterval,
                onSourcesApply = viewModel::setEnabledSources,
                onIntervalApply = viewModel::selectInterval,
                onClose = { openDialog = null },
            )
        }
        requestNotificationPermissionIfNeeded()
    }

    private fun openChart(rateType: Int) {
        startActivity(Intent(this, ChartActivity::class.java).putExtra(ChartActivity.EXTRA_RATE_TYPE, rateType))
    }

    /** Opens the add-alarm dialog prefilled with the card's source, rate and current value. */
    private fun offerAlarm(rateType: Int, card: RateCardState) {
        val rate = RateUtils.getRate(RatesHolder.getLatestEvent(card.sourceType)?.rates, rateType)
        AlarmManager.addAlarmDialog(
            activity = this,
            sourceType = card.sourceType,
            rateType = rate?.rateType ?: rateType,
            valueType = card.valueType,
            defaultValue = rate?.getValue(card.valueType),
        )
    }

    /** Alarm and background polling notifications need the runtime permission on Android 13+. */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
