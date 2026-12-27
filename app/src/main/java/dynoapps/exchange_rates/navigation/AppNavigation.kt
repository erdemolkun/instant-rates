package dynoapps.exchange_rates.navigation

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import co.touchlab.kermit.Logger
import dynoapps.exchange_rates.AboutScreen
import dynoapps.exchange_rates.AboutViewModel
import dynoapps.exchange_rates.BuildConfig
import dynoapps.exchange_rates.ChartModel
import dynoapps.exchange_rates.ChartScreen
import dynoapps.exchange_rates.ChartViewModel
import dynoapps.exchange_rates.LandingScreen
import dynoapps.exchange_rates.LandingViewModel
import dynoapps.exchange_rates.NavigationBottomSheet
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.RateChart
import dynoapps.exchange_rates.ThemeDialog
import dynoapps.exchange_rates.alarm.AddAlarmHost
import dynoapps.exchange_rates.alarm.AddAlarmRequest
import dynoapps.exchange_rates.alarm.AlarmsScreen
import dynoapps.exchange_rates.alarm.AlarmsViewModel
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.settings.ThemeMode
import dynoapps.exchange_rates.ui.compose.PickerDialog
import dynoapps.exchange_rates.ui.compose.PickerDialogs
import dynoapps.exchange_rates.ui.resources.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The app's screens on [backStack]. Each screen gets its own ViewModels, scoped to its back stack
 * entry, and keeps its saveable state while it's on the back stack.
 */
@Composable
fun AppNavigation(
    backStack: NavBackStack<NavKey>,
    themeMode: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    onAlarmAdded: () -> Unit,
) {
    val pop: () -> Unit = { backStack.removeLastOrNull() }
    val motion = MaterialTheme.motionScheme
    NavDisplay(
        backStack = backStack,
        // A new screen moves in a little from the end, and back the same way when left.
        transitionSpec = { slide(SlideDirection.Start, motion) },
        popTransitionSpec = { slide(SlideDirection.End, motion) },
        // The screen shrinks under the finger, showing the one it goes back to.
        predictivePopTransitionSpec = {
            fadeIn(motion.defaultEffectsSpec()) togetherWith
                scaleOut(motion.defaultSpatialSpec(), targetScale = 0.85f) + fadeOut(motion.slowEffectsSpec())
        },
        onBack = pop,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Landing> {
                LandingRoute(
                    navigate = { route -> backStack.add(route) },
                    themeMode = themeMode,
                    onThemeSelected = onThemeSelected,
                    onAlarmAdded = onAlarmAdded,
                )
            }
            entry<Chart> { route -> ChartRoute(route, onBack = pop) }
            entry<Alarms> { AlarmsRoute(onBack = pop, onAlarmAdded = onAlarmAdded) }
            entry<About> { AboutRoute(onBack = pop) }
        },
    )
}

/** Slides both screens a quarter of the width [towards] a side, while one fades into the other. */
private fun AnimatedContentTransitionScope<*>.slide(towards: SlideDirection, motion: MotionScheme): ContentTransform =
    slideIntoContainer(towards, motion.defaultSpatialSpec()) { it / 4 } + fadeIn(motion.defaultEffectsSpec()) togetherWith
        slideOutOfContainer(towards, motion.defaultSpatialSpec()) { it / 4 } + fadeOut(motion.defaultEffectsSpec())

/**
 * The live rates, with the pickers, the navigation sheet and the add-alarm and theme dialogs.
 */
@Composable
private fun LandingRoute(
    navigate: (NavKey) -> Unit,
    themeMode: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    onAlarmAdded: () -> Unit,
    viewModel: LandingViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var openPicker by rememberSaveable { mutableStateOf<PickerDialog?>(null) }
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    var addAlarm by rememberSaveable(stateSaver = AddAlarmRequest.Saver) { mutableStateOf<AddAlarmRequest?>(null) }
    // Only while resumed: a second tap during the transition doesn't open the screen twice.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val openChart: (RateType) -> Unit = { rateType ->
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) navigate(Chart(rateType))
    }

    LandingScreen(
        sourcesStatus = state.sourcesStatus,
        rows = state.rows,
        intervalSelection = state.intervalSelection,
        onCardClick = openChart,
        onCardLongClick = { rateType, card ->
            // Prefilled with the card's source, rate and current value.
            val rate = viewModel.latestRate(card.source, rateType)
            addAlarm = AddAlarmRequest(
                source = card.source,
                rateType = rateType,
                valueType = card.valueType,
                defaultValue = rate?.value(card.valueType),
            )
        },
        onMenuClick = { showMenu = true },
        onIntervalClick = { openPicker = PickerDialog.Interval },
        onSourcesClick = { openPicker = PickerDialog.Sources },
        onAddAlarmClick = { addAlarm = AddAlarmRequest() },
    )
    PickerDialogs(
        open = openPicker,
        sources = state.sources,
        intervalOptions = viewModel.intervalOptions,
        selectedInterval = state.selectedIntervalIndex,
        onSourcesApply = viewModel::setEnabledSources,
        onIntervalApply = viewModel::selectInterval,
        onClose = { openPicker = null },
    )
    if (showMenu) {
        NavigationBottomSheet(
            appName = stringResource(R.string.app_name),
            version = versionName,
            onChartSelected = openChart,
            onAlarmsSelected = { if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) navigate(Alarms) },
            onThemeSelected = { showTheme = true },
            onAboutSelected = { if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) navigate(About) },
            onDismiss = { showMenu = false },
        )
    }
    if (showTheme) {
        ThemeDialog(selected = themeMode, onSelect = onThemeSelected, onDismiss = { showTheme = false })
    }
    addAlarm?.let { request ->
        AddAlarmHost(request = request, onClose = { addAlarm = null }, onAdded = onAlarmAdded)
    }
}

/** The live chart of [route]'s rate type, with the pickers. */
@Composable
private fun ChartRoute(route: Chart, onBack: () -> Unit) {
    val viewModel = koinViewModel<ChartViewModel> { parametersOf(route.rateType) }
    val chartModel = viewModel { ChartModel(viewModel.chartState) }
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val selectedInterval by viewModel.selectedIntervalIndex.collectAsStateWithLifecycle()
    var openPicker by rememberSaveable { mutableStateOf<PickerDialog?>(null) }
    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val title = stringResource(
        when (viewModel.rateType) {
            RateType.EUR -> Res.string.euro_tl_graph
            RateType.EUR_USD -> Res.string.euro_usd_graph
            RateType.ONS -> Res.string.ons_dollar_grapsh
            RateType.USD, RateType.ONS_TRY -> Res.string.dollar_tl_graph
        },
    )
    ChartScreen(
        title = title,
        interval = viewModel.intervalOptions[selectedInterval],
        isRefreshing = isRefreshing,
        onRefresh = {
            // Asks every source for new rates; the indicator shows for a second.
            viewModel.refresh()
            isRefreshing = true
            scope.launch {
                delay(1_000)
                isRefreshing = false
            }
        },
        onBack = onBack,
        onIntervalClick = { openPicker = PickerDialog.Interval },
        onSourcesClick = { openPicker = PickerDialog.Sources },
        chart = { modifier ->
            RateChart(
                modelProducer = chartModel.producer,
                startMillis = viewModel.startMillis,
                rateType = viewModel.rateType,
                contentDescription = title,
                modifier = modifier,
            )
        },
    )
    PickerDialogs(
        open = openPicker,
        sources = sources,
        intervalOptions = viewModel.intervalOptions,
        selectedInterval = selectedInterval,
        onSourcesApply = viewModel::setEnabledSources,
        onIntervalApply = viewModel::selectInterval,
        onClose = { openPicker = null },
    )
}

/** The app's version and its sources, whose sites open in the browser. */
@Composable
private fun AboutRoute(onBack: () -> Unit, viewModel: AboutViewModel = koinViewModel()) {
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    AboutScreen(
        sources = sources,
        appName = stringResource(R.string.app_name),
        version = versionName,
        onOpenWebsite = { website ->
            // Throws when no app can open it.
            runCatching { browser.openUri(website) }.onFailure { Logger.withTag("About").e(it) { "Opening $website failed" } }
        },
        onBack = onBack,
    )
}

/** The alarms, with the add-alarm dialog. */
@Composable
private fun AlarmsRoute(onBack: () -> Unit, onAlarmAdded: () -> Unit, viewModel: AlarmsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var addAlarm by rememberSaveable(stateSaver = AddAlarmRequest.Saver) { mutableStateOf<AddAlarmRequest?>(null) }
    // Checked again on resume: the user may have just turned notifications on in the settings.
    var canNotify by remember { mutableStateOf(viewModel.canNotify()) }
    LifecycleResumeEffect(viewModel) {
        canNotify = viewModel.canNotify()
        onPauseOrDispose {}
    }
    val context = LocalContext.current
    AlarmsScreen(
        items = state.items,
        alarmsEnabled = state.alarmsEnabled,
        onAlarmsEnabledChange = viewModel::setAlarmsEnabled,
        onAlarmEnabledChange = viewModel::setAlarmEnabled,
        onDelete = viewModel::deleteAlarm,
        // A saved alarm arrives through the repository, so nothing else to do on save.
        onAdd = { addAlarm = AddAlarmRequest() },
        onBack = onBack,
        notificationsOff = !canNotify && state.items.isNotEmpty(),
        onTurnOnNotifications = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
    )
    addAlarm?.let { request ->
        AddAlarmHost(request = request, onClose = { addAlarm = null }, onAdded = onAlarmAdded)
    }
}

/** Without the build type suffix, e.g. "0.4.10" for "0.4.10 Debug". */
private val versionName = BuildConfig.VERSION_NAME.substringBefore(' ')
