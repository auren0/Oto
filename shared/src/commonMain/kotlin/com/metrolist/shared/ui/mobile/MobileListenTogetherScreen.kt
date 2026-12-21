package com.metrolist.shared.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import com.metrolist.shared.listentogether.ListenTogetherManager
import com.metrolist.shared.ui.listentogether.ListenTogetherBlockedUsersScreen
import com.metrolist.shared.ui.listentogether.ListenTogetherLogsScreen
import com.metrolist.shared.ui.listentogether.ListenTogetherScreen
import com.metrolist.shared.ui.listentogether.ListenTogetherServerScreen
import com.metrolist.shared.ui.listentogether.ListenTogetherSettingsScreen
import com.metrolist.shared.ui.navigation.PredictiveNavigationContent

private enum class ListenTogetherPage { ROOM, SETTINGS, SERVER, BLOCKED_USERS, LOGS }

@Composable
internal fun MobileListenTogetherScreen(
    manager: ListenTogetherManager,
    onBack: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareText: ((String) -> Unit)?,
    onMessage: (String) -> Unit,
    bottomInset: Dp,
    initialRoomCode: String? = null,
    initialSettings: Boolean = false,
    initialBlockedUsers: Boolean = false,
) {
    val rootPage =
        when {
            initialBlockedUsers -> ListenTogetherPage.BLOCKED_USERS
            initialSettings -> ListenTogetherPage.SETTINGS
            else -> ListenTogetherPage.ROOM
        }
    var page by remember(manager, initialRoomCode, initialSettings, initialBlockedUsers) { mutableStateOf(rootPage) }
    var popping by remember { mutableStateOf(false) }
    val openPage = { target: ListenTogetherPage ->
        popping = false
        page = target
    }
    val back = {
        if (page == rootPage) {
            onBack()
        } else {
            popping = true
            page = if (page == ListenTogetherPage.SETTINGS) ListenTogetherPage.ROOM else ListenTogetherPage.SETTINGS
        }
    }
    PredictiveNavigationContent(
        targetState = page,
        previousState = if (page == ListenTogetherPage.SETTINGS) ListenTogetherPage.ROOM else ListenTogetherPage.SETTINGS,
        backEnabled = page != rootPage,
        onBack = back,
        isPop = popping,
    ) { shown ->
        when (shown) {
            ListenTogetherPage.ROOM -> {
                ListenTogetherScreen(
                    manager = manager,
                    onNavigateBack = back,
                    onNavigateToSettings = { openPage(ListenTogetherPage.SETTINGS) },
                    onCopyText = onCopyText,
                    onEventMessage = { message, _ -> onMessage(message) },
                    bottomInset = bottomInset,
                    initialRoomCode = initialRoomCode,
                )
            }

            ListenTogetherPage.SETTINGS -> {
                ListenTogetherSettingsScreen(
                    manager = manager,
                    onNavigateBack = back,
                    onNavigateToServer = { openPage(ListenTogetherPage.SERVER) },
                    onNavigateToBlockedUsers = { openPage(ListenTogetherPage.BLOCKED_USERS) },
                    onNavigateToLogs = { openPage(ListenTogetherPage.LOGS) },
                    bottomInset = bottomInset,
                )
            }

            ListenTogetherPage.SERVER -> {
                ListenTogetherServerScreen(manager, back, bottomInset)
            }

            ListenTogetherPage.BLOCKED_USERS -> {
                ListenTogetherBlockedUsersScreen(manager, back, bottomInset)
            }

            ListenTogetherPage.LOGS -> {
                ListenTogetherLogsScreen(
                    manager = manager,
                    onNavigateBack = back,
                    onCopyText = onCopyText,
                    onShareText = onShareText,
                    bottomInset = bottomInset,
                )
            }
        }
    }
}
