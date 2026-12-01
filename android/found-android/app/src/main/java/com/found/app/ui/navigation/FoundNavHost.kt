package com.found.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.found.app.ui.AppDestination
import com.found.app.ui.FoundNavEvent
import com.found.app.ui.FoundUiState
import com.found.app.ui.FoundViewModel
import com.found.app.ui.devices.DevicesScreen
import com.found.app.ui.find.FindScreen
import com.found.app.ui.history.HistoryScreen
import com.found.app.ui.lab.HardwareLabScreen
import com.found.app.ui.onboarding.OnboardingScreen
import com.found.app.ui.protect.ProtectScreen
import com.found.app.ui.theme.LocalFoundColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun FoundNavHost(
    viewModel: FoundViewModel,
    state: FoundUiState
) {
    val colors = LocalFoundColors.current
    var destination by remember { mutableStateOf(AppDestination.PROTECT) }

    // Collect one-shot navigation Channel on Dispatchers.Main.immediate
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.navEvents.collect { event ->
                when (event) {
                    is FoundNavEvent.OpenTab -> destination = event.destination
                }
            }
        }
    }

    if (!state.onboardingDone) {
        OnboardingScreen(
            state = state,
            onRefreshDevices = viewModel::refreshBondedDevices,
            onStartCapabilityProbe = viewModel::toggleLabScan,
            onComplete = viewModel::completeOnboarding
        )
        return
    }

    val showBottomBar = destination in setOf(
        AppDestination.PROTECT,
        AppDestination.FIND,
        AppDestination.HISTORY
    )

    Scaffold(
        containerColor = colors.canvas,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = colors.surface) {
                    NavigationBarItem(
                        selected = destination == AppDestination.PROTECT,
                        onClick = { destination = AppDestination.PROTECT },
                        icon = { Icon(Icons.Rounded.Shield, contentDescription = "Protect") },
                        label = { Text("Protect") }
                    )
                    NavigationBarItem(
                        selected = destination == AppDestination.FIND,
                        onClick = { destination = AppDestination.FIND },
                        icon = { Icon(Icons.Rounded.Search, contentDescription = "Find") },
                        label = { Text("Find") }
                    )
                    NavigationBarItem(
                        selected = destination == AppDestination.HISTORY,
                        onClick = { destination = AppDestination.HISTORY },
                        icon = { Icon(Icons.Rounded.History, contentDescription = "History") },
                        label = { Text("History") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (destination) {
                AppDestination.PROTECT -> ProtectScreen(
                    state = state,
                    onOpenDevices = { destination = AppDestination.DEVICES },
                    onOpenFind = { target -> viewModel.openFindFor(target) },
                    onChangeMode = viewModel::setProtectionMode,
                    onApplyException = viewModel::applyIntentionalException,
                    onTogglePaused = viewModel::toggleProtectionPaused,
                    onToggleTheme = viewModel::toggleThemePreference,
                    onRefreshNow = viewModel::reconcileNow
                )
                AppDestination.FIND -> FindScreen(
                    state = state,
                    onSelectTarget = viewModel::selectFindTarget,
                    onToggleHuntScan = {
                        if (state.huntScanning) viewModel.stopHuntScan()
                        else viewModel.startHuntScan()
                    },
                    onRingTarget = viewModel::ringTarget,
                    onClearRingFeedback = viewModel::clearRingFeedback,
                    onToggleChecklist = viewModel::toggleChecklist,
                    onMarkRecovered = viewModel::markRecovered
                )
                AppDestination.HISTORY -> HistoryScreen(state = state)
                AppDestination.DEVICES -> DevicesScreen(
                    state = state,
                    onBack = { destination = AppDestination.PROTECT },
                    onOpenLab = { destination = AppDestination.LAB },
                    onRefreshBonded = viewModel::refreshBondedDevices,
                    onAddCandidate = viewModel::addOrActivateDevice,
                    onActivateDevice = viewModel::activateDevice,
                    onDeleteDevice = viewModel::deleteDevice,
                    onClearHistory = viewModel::clearAllHistory
                )
                AppDestination.LAB -> HardwareLabScreen(
                    state = state,
                    onBack = { destination = AppDestination.DEVICES },
                    onToggleScan = viewModel::toggleLabScan,
                    onExportReport = viewModel::exportHardwareReport
                )
            }
        }
    }
}
