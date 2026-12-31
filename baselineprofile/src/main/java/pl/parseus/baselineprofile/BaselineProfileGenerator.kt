package pl.parseus.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule(order = 0) val rule = BaselineProfileRule()
    @get:Rule(order = 1) val localeRule = AppLocaleRule()

    @Test
    fun generateListsProfile() = collect {
        switchToTab("Audio")
        scrollMainList()
        clickThroughCodecList()
        swipeToTab(Direction.RIGHT, "Video")
        scrollMainList()
        clickThroughCodecList()
        swipeToTab(Direction.RIGHT, "DRM")
        scrollMainList()
        clickThroughDrmList()
        testHeaderNavigation()
    }

    @Test
    fun generateSearchProfile() = collect {
        testSearch()
    }

    @Test
    fun generateSettingsProfile() = collect {
        testSettingsRefresh()
    }

    @Test
    fun generateOtherScreensProfile() = collect {
        testOtherScreens()
    }

    @Test
    fun generateStartupProfile() {
        rule.collect(
            packageName = APP_PACKAGE_NAME,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            waitForAsyncContent()
            device.waitForIdle()
        }
    }

    private fun collect(journey: MacrobenchmarkScope.() -> Unit) = rule.collectJourney(journey)
}

// Every journey is collected separately (the plugin merges the results), so a failure in one
// doesn't affect the others.
fun BaselineProfileRule.collectJourney(journey: MacrobenchmarkScope.() -> Unit) {
    collect(
        packageName = APP_PACKAGE_NAME,
        includeInStartupProfile = false,
    ) {
        pressHome()
        startActivityAndWait()
        waitForAsyncContent()

        journey()

        device.waitForIdle()
    }
}
