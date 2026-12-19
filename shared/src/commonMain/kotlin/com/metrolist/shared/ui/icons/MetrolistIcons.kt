@file:Suppress("ktlint:standard:max-line-length")

package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

/** Material Symbols used throughout the Android, shared, and desktop UI. */
object MetrolistIcons {
    val Filled: MetrolistIconsFilled = MetrolistIconsFilled
    val Default: MetrolistIconsFilled = MetrolistIconsFilled
    val Outlined: MetrolistIconsOutlined = MetrolistIconsOutlined
    val Rounded: MetrolistIconsRounded = MetrolistIconsRounded

    object AutoMirrored {
        object Filled {
            val ArrowBack: ImageVector get() = FluentIcons.ArrowLeftFilledMirrored

            val ArrowForward: ImageVector get() = FluentIcons.ArrowRightFilledMirrored

            val KeyboardArrowLeft: ImageVector get() = FluentIcons.ChevronLeftFilledMirrored

            val KeyboardArrowRight: ImageVector get() = FluentIcons.ChevronRightFilledMirrored

            val List: ImageVector get() = FluentIcons.ListFilledMirrored

            val Login: ImageVector get() = FluentIcons.PersonArrowRightFilledMirrored

            val Logout: ImageVector get() = FluentIcons.SignOutFilledMirrored

            val MenuOpen: ImageVector get() = FluentIcons.PanelLeftContractFilledMirrored

            val OpenInNew: ImageVector get() = FluentIcons.OpenFilledMirrored

            val PlaylistAdd: ImageVector get() = FluentIcons.TextBulletListAddFilledMirrored

            val PlaylistPlay: ImageVector get() = FluentIcons.TextBulletListFilledMirrored

            val QueueMusic: ImageVector get() = FluentIcons.AppsListFilledMirrored

            val VolumeDown: ImageVector get() = FluentIcons.Speaker1FilledMirrored

            val VolumeMute: ImageVector get() = FluentIcons.Speaker0FilledMirrored

            val VolumeOff: ImageVector get() = FluentIcons.SpeakerOffFilledMirrored

            val VolumeUp: ImageVector get() = FluentIcons.Speaker2FilledMirrored
        }

        object Outlined {
            val FormatListBulleted: ImageVector get() = FluentIcons.TextBulletListRegularMirrored

            val List: ImageVector get() = FluentIcons.ListRegularMirrored

            val Login: ImageVector get() = FluentIcons.PersonArrowRightRegularMirrored

            val Logout: ImageVector get() = FluentIcons.SignOutRegularMirrored

            val NavigateNext: ImageVector get() = FluentIcons.ChevronRightRegularMirrored

            val PlaylistAdd: ImageVector get() = FluentIcons.TextBulletListAddRegularMirrored

            val QueueMusic: ImageVector get() = FluentIcons.AppsListRegularMirrored

            val TrendingUp: ImageVector get() = FluentIcons.ArrowTrendingRegularMirrored

            val VolumeDown: ImageVector get() = FluentIcons.Speaker1RegularMirrored

            val VolumeMute: ImageVector get() = FluentIcons.Speaker0RegularMirrored

            val VolumeOff: ImageVector get() = FluentIcons.SpeakerOffRegularMirrored

            val VolumeUp: ImageVector get() = FluentIcons.Speaker2RegularMirrored
        }

        object Rounded {
            val QueueMusic: ImageVector get() = FluentIcons.AppsListRegularMirrored
        }
    }
}
