package com.metrolist.desktop.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.metrolist.desktop.state.app.AppState
import com.metrolist.shared.listentogether.ListenTogetherManager
import com.metrolist.shared.ui.listentogether.ListenTogetherBlockedUsersScreen
import com.metrolist.shared.ui.listentogether.ListenTogetherLogsScreen
import com.metrolist.shared.ui.listentogether.ListenTogetherServerScreen
import com.metrolist.shared.ui.navigation.PredictiveNavigationContent
import com.metrolist.shared.ui.listentogether.ListenTogetherSettingsScreen as SharedListenTogetherSettingsScreen

private enum class ListenTogetherSettingsPage {
    ROOT,
    SERVER,
    BLOCKED_USERS,
    LOGS,
}

@Composable
internal fun ListenTogetherSettingsContent(
    manager: ListenTogetherManager,
    onNavigateBack: () -> Unit,
) {
    var page by remember { mutableStateOf(ListenTogetherSettingsPage.ROOT) }
    var popping by remember { mutableStateOf(false) }
    val goToRoot = {
        popping = true
        page = ListenTogetherSettingsPage.ROOT
    }
    val openPage = { target: ListenTogetherSettingsPage ->
        popping = false
        page = target
    }

    PredictiveNavigationContent(
        targetState = page,
        previousState = ListenTogetherSettingsPage.ROOT,
        backEnabled = page != ListenTogetherSettingsPage.ROOT,
        onBack = goToRoot,
        isPop = popping,
    ) { shown ->
        when (shown) {
            ListenTogetherSettingsPage.ROOT -> {
                SharedListenTogetherSettingsScreen(
                    manager = manager,
                    onNavigateBack = onNavigateBack,
                    onNavigateToServer = { openPage(ListenTogetherSettingsPage.SERVER) },
                    onNavigateToBlockedUsers = { openPage(ListenTogetherSettingsPage.BLOCKED_USERS) },
                    onNavigateToLogs = { openPage(ListenTogetherSettingsPage.LOGS) },
                )
            }

            ListenTogetherSettingsPage.SERVER -> {
                ListenTogetherServerScreen(
                    manager = manager,
                    onNavigateBack = goToRoot,
                )
            }

            ListenTogetherSettingsPage.BLOCKED_USERS -> {
                ListenTogetherBlockedUsersScreen(
                    manager = manager,
                    onNavigateBack = goToRoot,
                )
            }

            ListenTogetherSettingsPage.LOGS -> {
                ListenTogetherLogsScreen(
                    manager = manager,
                    onNavigateBack = goToRoot,
                    onCopyText = { _, text -> AppState.copyToClipboard(text) },
                )
            }
        }
    }
}
