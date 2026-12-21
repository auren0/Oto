package com.metrolist.shared.ui.statistics

import com.metrolist.shared.ui.screens.StatisticsItem
import com.metrolist.shared.ui.screens.StatisticsPeriod
import com.metrolist.shared.ui.screens.StatisticsUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ShownStatisticsTest {
    private fun settled(
        period: StatisticsPeriod,
        plays: Int,
    ) = StatisticsUiState(
        period = period,
        totalPlays = plays,
        tracks =
            listOf(
                StatisticsItem(id = "track:$plays", title = "t$plays", rankedTitle = "1. t$plays", subtitle = "", thumbnailUrl = null),
            ),
        isLoading = false,
        hasLoaded = true,
    )

    @Test
    fun keepsThePreviousNumbersWhileANewPeriodLoads() {
        val week = settled(StatisticsPeriod.WEEK, 21)
        val shown = ShownStatistics(week)

        val loadingMonth = week.copy(period = StatisticsPeriod.MONTH, isLoading = true)

        val drawn = shown.update(loadingMonth)
        assertSame(week, drawn)
        assertEquals(StatisticsPeriod.WEEK, drawn.period)
        assertEquals(21, drawn.totalPlays)
    }

    @Test
    fun switchesOnceWhenTheNewPeriodHasSettled() {
        val week = settled(StatisticsPeriod.WEEK, 21)
        val month = settled(StatisticsPeriod.MONTH, 90)
        val shown = ShownStatistics(week)

        shown.update(week.copy(period = StatisticsPeriod.MONTH, isLoading = true))

        assertSame(month, shown.update(month))
    }

    @Test
    fun followsTheStateUntilTheFirstNumbersHaveArrived() {
        val first = StatisticsUiState(period = StatisticsPeriod.WEEK, isLoading = true, hasLoaded = false)
        val shown = ShownStatistics(first)

        val changed = first.copy(period = StatisticsPeriod.MONTH)

        assertSame(changed, shown.update(changed))
    }

    @Test
    fun showsAFailedReloadOnceItHasSettled() {
        val week = settled(StatisticsPeriod.WEEK, 21)
        val shown = ShownStatistics(week)

        shown.update(week.copy(period = StatisticsPeriod.MONTH, isLoading = true))
        val failed = week.copy(period = StatisticsPeriod.MONTH, isLoading = false, errorMessage = "failed")

        assertSame(failed, shown.update(failed))
    }
}
