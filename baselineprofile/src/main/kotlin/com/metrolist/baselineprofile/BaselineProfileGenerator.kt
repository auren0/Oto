package com.metrolist.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TARGET_PACKAGE = "io.github.auren0.oto.benchmark"
private const val UI_TIMEOUT_MS = 5_000L

/** Buttons that answer first-run setup without opting in to anything, in the English UI. */
private val SETUP_BUTTONS = listOf("Begin setup", "No", "Continue", "Finish")

private val TABS = listOf("Search", "Library", "Home")

/** Walks through startup and the main tabs so ART can compile that code ahead of time on install. */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() =
        // Home shows different content on every launch, so the profile rarely stops changing; bound the runs.
        rule.collect(packageName = TARGET_PACKAGE, maxIterations = 5, stableIterations = 2) {
            pressHome()
            startActivityAndWait()
            completeSetup()
            device.wait(Until.hasObject(By.scrollable(true)), UI_TIMEOUT_MS)
            scrollDownAndBack()
            TABS.forEach { tab ->
                openTab(tab)
                scrollDownAndBack()
            }
        }

    private fun MacrobenchmarkScope.completeSetup() {
        repeat(MAX_SETUP_STEPS) {
            if (device.wait(Until.hasObject(By.text("Library")), SHORT_TIMEOUT_MS)) return
            val button = SETUP_BUTTONS.firstNotNullOfOrNull { device.findObject(By.text(it)) } ?: return@repeat
            button.click()
            device.waitForIdle()
        }
        check(device.hasObject(By.text("Library"))) {
            val visible = device.findObjects(By.pkg(TARGET_PACKAGE)).mapNotNull { it.text }
            "First-run setup did not reach Home; in front: ${device.currentPackageName} $visible"
        }
    }

    private fun MacrobenchmarkScope.openTab(label: String) {
        // The previous screen may cover the navigation bar, as Search does with its keyboard.
        val tab =
            findTab(label) ?: run {
                device.pressBack()
                findTab(label)
            }
        checkNotNull(tab) { "No $label tab" }.click()
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.findTab(label: String) =
        device.wait(Until.findObject(By.text(label)), UI_TIMEOUT_MS) ?: device.findObject(By.desc(label))

    private fun MacrobenchmarkScope.scrollDownAndBack() {
        repeat(2) { swipe(Direction.UP) }
        repeat(2) { swipe(Direction.DOWN) }
    }

    /** A swipe in the middle of the screen, away from the system gesture edges and the navigation bar. */
    private fun MacrobenchmarkScope.swipe(direction: Direction) {
        val x = device.displayWidth / 2
        val high = device.displayHeight / 3
        val low = device.displayHeight * 2 / 3
        val (from, to) = if (direction == Direction.UP) low to high else high to low
        device.swipe(x, from, x, to, SWIPE_STEPS)
        device.waitForIdle()
    }

    private companion object {
        const val MAX_SETUP_STEPS = 12
        const val SHORT_TIMEOUT_MS = 2_000L
        const val SWIPE_STEPS = 20
    }
}
