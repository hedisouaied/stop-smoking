package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stopsmoking.app.LocalAppContainer
import com.stopsmoking.app.core.design.CappedFontScale
import com.stopsmoking.app.core.design.Chip
import com.stopsmoking.app.core.design.LungsMark
import com.stopsmoking.app.core.design.MascotFigure
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.enumSaver
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.gamification.LevelProgress
import com.stopsmoking.app.core.i18n.APP_NAME
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.core.notifications.rememberNotificationRequest
import com.stopsmoking.app.core.platform.BackHandler
import com.stopsmoking.app.core.security.LocalAppLocked
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Owner of what lives as long as the app is open, above the single screens. */
val LocalAppViewModelOwner = staticCompositionLocalOf<ViewModelStoreOwner?> { null }

/** One instance for the whole app, so the breathing screen and the dashboard share their state. */
@Composable
fun smokingViewModel(): SmokingViewModel {
    val container = LocalAppContainer.current
    return viewModel(checkNotNull(LocalAppViewModelOwner.current)) { SmokingViewModel(container.smoking, container.settings, container.xp, container.clock) }
}

/** The dashboard has no icon here: it shows the lungs. */
private enum class MainTab(val label: (Strings) -> String, val title: (Strings) -> String, val icon: ImageVector? = null, val selectedIcon: ImageVector? = null) {
    DASHBOARD({ it.dashboard }, { APP_NAME }),
    BADGES({ it.badgesTab }, { it.badgesTab }, Icons.Outlined.MilitaryTech, Icons.Rounded.MilitaryTech),
    HISTORY({ it.history }, { it.historyTitle }, Icons.Outlined.History, Icons.Rounded.History),
    ANALYTICS({ it.analytics }, { it.analytics }, Icons.Outlined.BarChart, Icons.Rounded.BarChart),
}

@Composable
fun SmokingScreen(onBreathe: () -> Unit, onSettings: () -> Unit) {
    val t = LocalStrings.current
    val model = smokingViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable(stateSaver = enumSaver<MainTab>()) { mutableStateOf(MainTab.DASHBOARD) }
    var editingLimit by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val tabStates = rememberSaveableStateHolder()

    AskForNotifications(streakRunning = state?.running != null)
    BackHandler(tab != MainTab.DASHBOARD) { tab = MainTab.DASHBOARD }

    LaunchedEffect(model, t) {
        // Latest: a new message replaces the one on screen instead of waiting behind it.
        model.messages.collectLatest { message ->
            snackbar.currentSnackbarData?.dismiss()
            when (message) {
                SmokingMessage.REGISTERED -> {
                    val result = snackbar.showSnackbar(
                        t.registered,
                        actionLabel = t.undo,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) model.undo()
                }
                SmokingMessage.STARTED -> snackbar.showSnackbar(t.started)
                SmokingMessage.UNDONE -> snackbar.showSnackbar(t.undone)
                SmokingMessage.UNDO_EXPIRED -> snackbar.showSnackbar(t.undoExpired)
            }
        }
    }

    Scaffold(
        topBar = {
            TopBar(tab.title(t), onSettings) {
                state?.let {
                    when (tab) {
                        MainTab.DASHBOARD -> LevelChip(it.level) { tab = MainTab.BADGES }
                        MainTab.ANALYTICS -> YearPicker(it.analytics.year, it.years, model::showYear)
                        else -> Unit
                    }
                }
            }
        },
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
                    MainTab.DASHBOARD -> DashboardTab(
                        s,
                        onStart = model::start,
                        onRegister = model::register,
                        onUndo = model::undo,
                        onMission = model::complete,
                        onBreathe = onBreathe,
                        onEditLimit = { editingLimit = true },
                    )
                    MainTab.BADGES -> BadgesTab(s)
                    MainTab.HISTORY -> HistoryTab(s)
                    MainTab.ANALYTICS -> AnalyticsTab(s, onEditLimit = { editingLimit = true })
                }
            }
        }
        if (editingLimit && !LocalAppLocked.current) {
            LimitSheet(
                current = s.dailyLimit,
                onSave = { model.setDailyLimit(it); editingLimit = false },
                onDismiss = { editingLimit = false },
            )
        }
    }
}

/** Asked once, when there is a first badge to look forward to. After that, the settings have a switch. */
@Composable
private fun AskForNotifications(streakRunning: Boolean) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val request = rememberNotificationRequest { scope.launch { container.announcer.sync() } }
    val visible = !LocalAppLocked.current
    LaunchedEffect(streakRunning, visible) {
        if (!streakRunning || !visible) return@LaunchedEffect
        val settings = container.settings.current()
        if (settings.notifications && !settings.notificationsAsked) {
            container.settings.setNotificationsAsked()
            if (!container.announcer.allowed()) request()
        }
    }
}

@Composable
private fun TopBar(title: String, onSettings: () -> Unit, extra: @Composable () -> Unit) {
    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 64.dp)
                .padding(start = Space.edge, end = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            extra()
            IconButton(onSettings) { Icon(Icons.Outlined.Settings, contentDescription = LocalStrings.current.settings) }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Level and XP at a glance; opens the badges, where the details are. */
@Composable
private fun LevelChip(level: LevelProgress, onClick: () -> Unit) {
    val t = LocalStrings.current
    Box(
        Modifier
            .clip(CircleShape)
            .clickable(onClickLabel = t.showBadges, onClick = onClick)
            .minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center,
    ) {
        CappedFontScale(1.3f) { Chip(t.levelAndXp(level.level, level.totalXp)) { MascotFigure(18.dp) } }
    }
}

@Composable
private fun YearPicker(year: Int, years: IntRange, onYear: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open = true }, enabled = years.first < years.last) {
            Text("$year", style = MaterialTheme.typography.titleMedium)
            if (years.first < years.last) Icon(Icons.Rounded.ArrowDropDown, contentDescription = LocalStrings.current.chooseYear)
        }
        // A menu is a window of its own and would lie above the lock screen.
        DropdownMenu(open && !LocalAppLocked.current, onDismissRequest = { open = false }) {
            years.reversed().forEach {
                DropdownMenuItem(text = { Text("$it") }, onClick = { onYear(it); open = false })
            }
        }
    }
}

@Composable
private fun BottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val t = LocalStrings.current
    val fresh = MaterialTheme.signals.fresh
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            MainTab.entries.forEach { tab ->
                val current = tab == selected
                NavigationBarItem(
                    selected = current,
                    onClick = { onSelect(tab) },
                    icon = {
                        if (tab == MainTab.DASHBOARD) LungsMark(current, Modifier.size(24.dp))
                        else Icon(checkNotNull(if (current) tab.selectedIcon else tab.icon), null)
                    },
                    label = { CappedFontScale(1.2f) { Text(tab.label(t), maxLines = 1, softWrap = false) } },
                    modifier = Modifier.drawBehind {
                        if (current) {
                            val half = 24.dp.toPx()
                            drawLine(fresh, Offset(center.x - half, 0f), Offset(center.x + half, 0f), 5.dp.toPx(), StrokeCap.Round)
                        }
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = fresh,
                        selectedTextColor = fresh,
                        indicatorColor = fresh.copy(alpha = 0.12f),
                    ),
                )
            }
        }
    }
}
