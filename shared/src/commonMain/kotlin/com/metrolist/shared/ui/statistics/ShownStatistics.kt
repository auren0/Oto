package com.metrolist.shared.ui.statistics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.metrolist.shared.ui.screens.StatisticsUiState

/**
 * The statistics the screen draws. A period change flips the period of the incoming state at once, while its numbers
 * are still those of the previous period. Drawing that mix changes the summary, the heatmap and the buttons twice, so
 * everything that depends on the numbers is drawn from the last settled state, and only the period buttons follow the
 * pressed period.
 */
internal class ShownStatistics(
    initial: StatisticsUiState,
) {
    var value: StatisticsUiState = initial
        private set

    /** Returns the state to draw for [state]: [state] itself once it has settled, the previous one while it reloads. */
    fun update(state: StatisticsUiState): StatisticsUiState {
        if (!state.isLoading || !value.hasLoaded) value = state
        return value
    }
}

@Composable
internal fun rememberShownStatistics(state: StatisticsUiState): StatisticsUiState = remember { ShownStatistics(state) }.update(state)
