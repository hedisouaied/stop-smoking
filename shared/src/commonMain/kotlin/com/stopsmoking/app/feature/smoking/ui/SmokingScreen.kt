package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmokeFree
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.SmokeFree
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stopsmoking.app.core.design.CappedFontScale
import com.stopsmoking.app.core.design.PickSheet
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.enumSaver
import com.stopsmoking.app.core.design.replace
import com.stopsmoking.app.core.platform.BackHandler
import com.stopsmoking.app.feature.smoking.data.SmokingCategory
import kotlinx.coroutines.flow.collectLatest

private enum class MainTab(val label: String, val title: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    DASHBOARD("Dashboard", "Stop Smoking", Icons.Outlined.SmokeFree, Icons.Rounded.SmokeFree),
    RECOVERY("Recovery", "Recovery", Icons.Outlined.MonitorHeart, Icons.Rounded.MonitorHeart),
    BADGES("Badges", "Badges", Icons.Outlined.MilitaryTech, Icons.Rounded.MilitaryTech),
    HISTORY("History", "History", Icons.Outlined.History, Icons.Rounded.History),
}

@Composable
fun SmokingScreen(onSettings: () -> Unit) {
    val model = smokingViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable(stateSaver = enumSaver<MainTab>()) { mutableStateOf(MainTab.DASHBOARD) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var editingSpending by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val tabStates = rememberSaveableStateHolder()

    BackHandler(tab != MainTab.DASHBOARD) { tab = MainTab.DASHBOARD }

    LaunchedEffect(model) {
        // Latest: a new message replaces the one on screen instead of waiting behind it.
        model.messages.collectLatest { message ->
            when (message) {
                SmokingMessage.REGISTERED ->
                    if (snackbar.replace("Registered. Don't restart tomorrow. Restart now.", undo = true)) model.undo()
                SmokingMessage.STARTED -> snackbar.replace("Your smoke-free time is running.")
                SmokingMessage.UNDONE -> snackbar.replace("Registration undone.")
                SmokingMessage.UNDO_EXPIRED -> snackbar.replace("This event is too old to undo.")
            }
        }
    }

    Scaffold(
        topBar = { TopBar(tab.title, onSettings) },
        bottomBar = { BottomBar(tab) { tab = it } },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        val s = state ?: return@Scaffold
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Each tab keeps its own scroll position.
            tabStates.SaveableStateProvider(tab.name) {
                when (tab) {
                    MainTab.DASHBOARD -> SmokingDashboardTab(
                        s,
                        onRegister = { picking = true },
                        onUndo = model::undo,
                        onStart = model::start,
                        onRecovery = { tab = MainTab.RECOVERY },
                        onSpending = { editingSpending = true },
                    )
                    MainTab.RECOVERY -> RecoveryTab(s, onStart = model::start)
                    MainTab.BADGES -> SmokingBadgesTab(s)
                    MainTab.HISTORY -> SmokingHistoryTab(s)
                }
            }
        }
        if (picking) {
            PickSheet(
                "What did you smoke?",
                if (s.running == null) "One tap registers it and starts your challenge from now."
                else "One tap registers it. Your streak restarts; your history and XP stay.",
                SmokingCategory.entries.map { it to it.label },
                onDismiss = { picking = false },
            ) {
                picking = false
                model.register(it)
            }
        }
        if (editingSpending) {
            SpendingSheet(s.spending, s.currency, onDismiss = { editingSpending = false }) { spending, currency ->
                editingSpending = false
                model.setSpending(spending, currency)
            }
        }
    }
}

@Composable
private fun TopBar(title: String, onSettings: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Space.edge, end = Space.s, top = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier
                .weight(1f)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
        )
        IconButton(onSettings) { Icon(Icons.Outlined.Settings, contentDescription = "Settings") }
    }
}

@Composable
private fun BottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        MainTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(if (tab == selected) tab.selectedIcon else tab.icon, null) },
                label = { CappedFontScale(1.2f) { Text(tab.label, maxLines = 1, softWrap = false) } },
            )
        }
    }
}
