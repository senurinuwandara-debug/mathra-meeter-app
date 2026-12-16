package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.MeterStatus
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.ui.components.ChristmasSeason
import com.example.ui.components.SnowfallEffect
import com.example.ui.screens.MathraSplashScreen
import com.example.ui.screens.MeterDashboardScreen
import com.example.ui.screens.TariffSettingsScreen
import com.example.ui.screens.TripHistoryScreen
import com.example.ui.theme.MathraMeterTheme
import com.example.ui.theme.MeterBlack
import com.example.ui.theme.MeterBorder
import com.example.ui.theme.MeterCarbon
import com.example.ui.theme.OnTaxiYellow
import com.example.ui.theme.TaxiYellow
import com.example.ui.theme.TaxiYellowContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MeterViewModel

private const val ROUTE_METER = "meter"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_SETTINGS = "settings"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(MeterBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(MeterCarbon.toArgb())
        )

        val app = application as MathraApplication
        val factory = MeterViewModel.Factory(
            meterEngine = app.meterEngine,
            settingsRepository = app.settingsRepository,
            tripRepository = app.tripRepository
        )

        setContent {
            val viewModel: MeterViewModel = viewModel(factory = factory)
            val meterState by viewModel.meterState.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val allTrips by viewModel.allTrips.collectAsStateWithLifecycle()
            val filteredTrips by viewModel.filteredTrips.collectAsStateWithLifecycle()
            val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
            val customDateMillis by viewModel.customDateMillis.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val incomeSummary by viewModel.incomeSummary.collectAsStateWithLifecycle()

            var hasLocationPermission by remember {
                mutableStateOf(app.meterEngine.hasPreciseLocationPermission())
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> app.meterEngine.onAppForegroundChanged(true)
                        Lifecycle.Event.ON_RESUME -> {
                            hasLocationPermission = app.meterEngine.hasPreciseLocationPermission()
                            app.meterEngine.refreshLocationTracking()
                        }
                        Lifecycle.Event.ON_STOP -> app.meterEngine.onAppForegroundChanged(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(settings.keepScreenOn, meterState.status) {
                val shouldKeepAwake = settings.keepScreenOn &&
                    (meterState.status == MeterStatus.RUNNING || meterState.status == MeterStatus.PAUSED)
                if (shouldKeepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(meterState.wasRestoredFromRestart) {
                if (meterState.wasRestoredFromRestart) {
                    showSplash = false
                }
            }

            val strings = stringsFor(settings.language)
            CompositionLocalProvider(LocalAppStrings provides strings) {
                MathraMeterTheme(isSinhala = settings.language == AppLanguage.SINHALA) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MathraRootScaffold(
                            meterViewModel = viewModel,
                            hasLocationPermission = hasLocationPermission,
                            meterState = meterState,
                            settings = settings,
                            totalStoredTripsCount = allTrips.size,
                            filteredTrips = filteredTrips,
                            historyFilter = historyFilter,
                            customDateMillis = customDateMillis,
                            searchQuery = searchQuery,
                            incomeSummary = incomeSummary
                        )

                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 360))
                        ) {
                            MathraSplashScreen(onFinished = { showSplash = false })
                        }

                        // 🎄 Christmas snow (Dec 1 - Jan 5). Touches pass through.
                        // To preview any time of year: SnowfallEffect(enabled = true)
                        SnowfallEffect(enabled = remember { ChristmasSeason.isActive() })
                    }
                }
            }
        }
    }
}

@Composable
private fun MathraRootScaffold(
    meterViewModel: MeterViewModel,
    hasLocationPermission: Boolean,
    meterState: com.example.data.model.MeterState,
    settings: com.example.data.preferences.AppSettings,
    totalStoredTripsCount: Int,
    filteredTrips: List<com.example.data.local.TripEntity>,
    historyFilter: com.example.ui.util.HistoryDateFilter,
    customDateMillis: Long?,
    searchQuery: String,
    incomeSummary: com.example.ui.util.IncomeSummary
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_METER

    val navItems = listOf(
        NavDestinationItem(
            route = ROUTE_METER,
            label = strings.navMeter,
            selectedIcon = Icons.Filled.Speed,
            unselectedIcon = Icons.Outlined.Speed,
            testTag = "nav_meter"
        ),
        NavDestinationItem(
            route = ROUTE_HISTORY,
            label = strings.navHistory,
            selectedIcon = Icons.Filled.History,
            unselectedIcon = Icons.Outlined.History,
            testTag = "nav_history"
        ),
        NavDestinationItem(
            route = ROUTE_SETTINGS,
            label = strings.navSettings,
            selectedIcon = Icons.Filled.Tune,
            unselectedIcon = Icons.Outlined.Tune,
            testTag = "nav_settings"
        )
    )

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MeterBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(color = MeterBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = MeterCarbon,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = OnTaxiYellow,
                                        selectedTextColor = TaxiYellow,
                                        indicatorColor = TaxiYellow,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MeterCarbon,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = OnTaxiYellow,
                                    selectedTextColor = TaxiYellow,
                                    indicatorColor = TaxiYellowContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = MeterBorder, thickness = 1.dp)
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_METER,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_METER) {
                        MeterDashboardScreen(
                            meterState = meterState,
                            settings = settings,
                            hasLocationPermission = hasLocationPermission,
                            onRefreshGps = meterViewModel::refreshLocationTracking,
                            onStartTrip = meterViewModel::startTrip,
                            onPauseTrip = meterViewModel::pauseTrip,
                            onResumeTrip = meterViewModel::resumeTrip,
                            onFinishTrip = meterViewModel::finishTrip,
                            onResetMeter = meterViewModel::resetMeter,
                            onStartWaiting = meterViewModel::startWaitingTimer,
                            onStopWaiting = meterViewModel::stopWaitingTimer,
                            onSetAutoWaitingMode = meterViewModel::setAutoWaitingMode,
                            onSetTripAdditionalCharges = meterViewModel::setTripAdditionalCharges,
                            onDismissRestoredBanner = meterViewModel::dismissRestoredBanner,
                            onToggleLanguage = meterViewModel::toggleLanguage
                        )
                    }

                    composable(ROUTE_HISTORY) {
                        TripHistoryScreen(
                            trips = filteredTrips,
                            totalStoredTripsCount = totalStoredTripsCount,
                            incomeSummary = incomeSummary,
                            selectedFilter = historyFilter,
                            customDateMillis = customDateMillis,
                            searchQuery = searchQuery,
                            onSelectFilter = meterViewModel::setHistoryFilter,
                            onSelectCustomDate = meterViewModel::setCustomDateFilter,
                            onSearchQueryChange = meterViewModel::setSearchQuery,
                            onDeleteTrip = meterViewModel::deleteTrip,
                            onClearAllTrips = meterViewModel::clearAllTrips
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        TariffSettingsScreen(
                            settings = settings,
                            onUpdateTariff = meterViewModel::updateTariff,
                            onApplyDemoEconomy = meterViewModel::applyDemoEconomyPreset,
                            onApplyDemoStandard = meterViewModel::applyDemoStandardPreset,
                            onApplyDemoPremium = meterViewModel::applyDemoPremiumPreset,
                            onSetLanguage = meterViewModel::setLanguage,
                            onSetSoundAlerts = meterViewModel::setSoundAlertsEnabled,
                            onSetKeepScreenOn = meterViewModel::setKeepScreenOn,
                            onResetDemoDefaults = meterViewModel::resetDemoTariffs
                        )
                    }
                }
            }
        }
    }
}
