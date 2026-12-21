package com.metrolist.shared.ui.menu

import com.metrolist.shared.model.BuiltinPlaylist
import com.metrolist.shared.model.PlaylistItem

/** Menu actions for the own cover of a local playlist; a null action is not offered for this playlist. */
class LocalPlaylistCoverActions(
    val change: (() -> Unit)?,
    val remove: (() -> Unit)?,
) {
    companion object {
        val None = LocalPlaylistCoverActions(null, null)
    }
}

/** Whether [playlist] is a playlist of the user's own on this device, rather than a collection or an online playlist. */
fun PlaylistItem.canHaveOwnCover(): Boolean = isLocal && BuiltinPlaylist.fromId(id.removePrefix("local:")) == null

/** Whether the own cover of [playlist] can be removed: it has one, and the menu received it. */
fun PlaylistItem.hasOwnCover(): Boolean = canHaveOwnCover() && !customThumbnail.isNullOrBlank()
