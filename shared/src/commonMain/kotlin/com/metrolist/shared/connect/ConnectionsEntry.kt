package com.metrolist.shared.connect

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The existing YouTube account flows of the current host, used by the one real card. */
data class YouTubeAccountActions(
    val isSignedIn: Boolean,
    val onSignIn: () -> Unit,
    val onManage: () -> Unit,
)

/** Set by the account menu so that the settings screen it opens goes straight to Connections. */
object ConnectionsRequest {
    var pending by mutableStateOf(false)
}
