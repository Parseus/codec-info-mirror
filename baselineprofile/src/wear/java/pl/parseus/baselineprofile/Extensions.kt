package pl.parseus.baselineprofile

import android.content.res.Resources
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.onElements
import androidx.test.uiautomator.waitForStable

private val PAGES = listOf("Audio", "Video", "DRM", "More")

// Slow enough to deliver the whole drag even on a busy watch.
private const val PAGE_SWIPE_SPEED_DP = 1_000

private val SECONDARY_SCREEN_TAGS =
    setOf(
        "DetailsScreen",
        "SearchList",
        "SettingsList",
        "AboutList",
        "ChangelogList",
        "LicensesList",
        "ShareList",
        "DeviceIssuesList",
    )

private fun AccessibilityNodeInfo.isSecondaryScreen(): Boolean =
    viewIdResourceName in SECONDARY_SCREEN_TAGS

// Content of the neighboring pages can also be exposed to accessibility, so only content
// horizontally centered on the screen
// identifies the current page. A misidentified first page would be swiped right, which closes the
// app on Wear OS.
private fun AccessibilityNodeInfo.isOnCurrentPage(): Boolean {
    val bounds = Rect().also { getBoundsInScreen(it) }
    val width = Resources.getSystem().displayMetrics.widthPixels
    return bounds.centerX() in width / 4..width * 3 / 4
}

private fun UiAutomatorTestScope.currentPage(): Int? {
    // Rows appear only after loading, e.g. DRMs are loaded once their page is shown and the data is
    // refreshed
    // because of changed settings, so the rows themselves are awaited instead of the list.
    // The page is identified within the same lookup, as the content may be reloaded right after
    // it's found.
    // The lookup still visits the remaining nodes after a match (UiAutomator 2.4.1), so only the
    // first match is kept.
    val deadline = SystemClock.uptimeMillis() + 10000L
    while (true) {
        clearAccessibilityCache()

        var page: Int? = null
        onElementOrNull(timeoutMs = 0) {
            val nodePage =
                when {
                    !isOnCurrentPage() -> null
                    hasTag("MoreList") -> 3
                    isDrmRow() -> 2
                    isCodecRow("Video") -> 1
                    isCodecRow("Audio") -> 0
                    else -> null
                }
            if (page == null) page = nodePage
            nodePage != null
        }
        if (page != null || SystemClock.uptimeMillis() >= deadline) return page
        SystemClock.sleep(100L)
    }
}

private fun UiAutomatorTestScope.goToPage(name: String) {
    val target = PAGES.indexOf(name)
    // A swipe can still be lost, so there are spare attempts, as the current page is checked again
    // before each of them.
    repeat(PAGES.size * 2) {
        val current = checkNotNull(currentPage()) { "Current page couldn't be determined" }
        if (current == target) return

        // A fast fling on a busy watch sometimes doesn't change the page, so the pager is dragged
        // slowly instead.
        // It's dragged past half of the page, so it settles on the next one anyway. Swiping LEFT
        // moves to the next page.
        // The pager can be recreated after refreshing the data, but the next loop checks the
        // current page again anyway.
        try {
            requireObjectByTag("WearPager").run {
                val speed =
                    (PAGE_SWIPE_SPEED_DP * Resources.getSystem().displayMetrics.density).toInt()
                swipe(if (current < target) Direction.LEFT else Direction.RIGHT, 1.0f, speed)
                waitForStable()
            }
        } catch (_: StaleObjectException) {}
        device.waitForIdle()
    }
    check(currentPage() == target) { "Couldn't navigate to the $name page" }
}

// Pressing back on the home pager would leave the app, so check the current screen before every
// press.
private fun UiAutomatorTestScope.navigateBackHome() {
    repeat(3) {
        if (onElementOrNull(1000L) { isSecondaryScreen() } == null) return
        pressBackKey()
        waitUntilGone(2000L) { isSecondaryScreen() }
    }
    check(!hasElement { isSecondaryScreen() }) { "Couldn't navigate back to the home pager" }
}

private fun UiAutomatorTestScope.openMoreAction(label: String) {
    goToPage("More")
    val action =
        requireObjectByTag("MoreList").scrollToElementOrNullSafely(Direction.DOWN) {
            hasText(label)
        }
    checkNotNull(action) { "\"$label\" action not found" }.click()
    device.waitForIdle()
}

private fun UiAutomatorTestScope.openAboutSubScreen(label: String, tag: String) {
    val button =
        requireObjectByTag("AboutList").scrollToElementOrNullSafely(Direction.DOWN) {
            hasText(label)
        }
    checkNotNull(button) { "\"$label\" button not found" }.click()
    device.waitForIdle()

    // The screen slides in, so the UI has to settle before scrolling its list.
    requireObjectByTag(tag)
    waitForStableInActiveWindow()
    requireObjectByTag(tag).flingAndSettle(Direction.DOWN)

    pressBackKey()
    check(waitUntilGone(2000L) { hasTag(tag) }) {
        "Couldn't navigate back from the \"$label\" screen"
    }
}

// Rows at the edges of a round screen are barely visible, so a click there may miss them.
// The list has to be found again every time, as it leaves the composition while details are shown.
private fun UiAutomatorTestScope.findClickableRows(
    block: AccessibilityNodeInfo.() -> Boolean
): List<UiObject2> {
    val centerArea = device.displayHeight / 4..device.displayHeight * 3 / 4
    val rows = requireObjectByTag("WearItemList").onElements(block = block)
    return rows.filter { it.visibleCenter.y in centerArea }.ifEmpty { rows }
}

fun UiAutomatorTestScope.switchToTab(text: String) {
    goToPage(text)
}

fun UiAutomatorTestScope.clickThroughCodecList() {
    for (i in 0 until 2) {
        // Rows are so tall that the center of the screen may contain only one of them, so the list
        // is scrolled instead.
        if (i > 0) flingItemList(Direction.DOWN)
        val item = findClickableRows { isCodecRow() }.firstOrNull()
        checkNotNull(item) { "Codec #$i not found in the list" }.click()
        device.waitForIdle()

        scrollAndFlingDetails()
        navigateBackHome()
    }
}

fun UiAutomatorTestScope.clickThroughDrmList() {
    // 1. Click the first item
    checkNotNull(findClickableRows { isDrmRow() }.firstOrNull()) { "DRM row not found" }.click()
    device.waitForIdle()
    requireDetailsList()
    navigateBackHome()

    // 2. Scroll to Widevine, as it has enough info to make the details list scrollable
    requireObjectByTag("WearItemList")
        .scrollToElementOrNullSafely(Direction.DOWN) { isDrmRow("Widevine") }
        ?.let {
            it.click()
            device.waitForIdle()

            scrollAndFlingDetails()
            navigateBackHome()
        } ?: logSkippedStep("Widevine details")
}

fun UiAutomatorTestScope.testSearch() {
    // Typing into the system RemoteInput UI isn't reliable, so open the search with a query
    // the same way as external intents do. This restarts the activity in the same process.
    device.executeShellCommand(
        "am start -W --activity-clear-task -a android.intent.action.SEARCH -n $APP_PACKAGE_NAME/com.parseus.codecinfo.ui.WearMainActivity --es query avc"
    )

    requireObjectByTag("SearchList", 10000L)

    // Results load asynchronously and may sit below the search and clear buttons on small
    // watch screens, so poll and scroll down until a codec row is composed.
    val deadline = SystemClock.uptimeMillis() + 10000L
    var result: UiObject2? = null
    while (result == null) {
        result =
            try {
                findObjectByTag("SearchList", 1000L)
                    ?.scrollToElementOrNullSafely(Direction.DOWN) { isCodecRow() }
            } catch (_: StaleObjectException) {
                null
            }
        if (result != null || SystemClock.uptimeMillis() >= deadline) break
        SystemClock.sleep(200L)
    }
    checkNotNull(result) { "Search result not found" }.click()
    device.waitForIdle()

    scrollAndFlingDetails()
    navigateBackHome()
}

private fun UiAutomatorTestScope.flingItemList(direction: Direction) {
    requireObjectByTag("WearItemList").run {
        // The default margin starts a downward swipe at the top edge, where it opens the system
        // quick panel instead.
        setGestureMargin(device.displayWidth / 5)
        flingAndSettle(direction)
    }
}

fun UiAutomatorTestScope.scrollMainList() {
    flingItemList(Direction.DOWN)
    flingItemList(Direction.UP)
}

@Suppress("UnusedReceiverParameter") fun UiAutomatorTestScope.testHeaderNavigation() {}

fun UiAutomatorTestScope.testOtherScreens() {
    // Actions are opened in the order of the "More" list, as it's only scrolled down to find them.
    // 1. Share screen (sharing itself would leave the app)
    openMoreAction("Share")
    requireObjectByTag("ShareList")
    navigateBackHome()

    // 2. Device issues screen (the action is shown only on affected devices)
    goToPage("More")
    requireObjectByTag("MoreList")
        .scrollToElementOrNullSafely(Direction.DOWN) { hasText("Show device warnings") }
        ?.let {
            it.click()
            device.waitForIdle()
            requireObjectByTag("DeviceIssuesList")
            navigateBackHome()
        } ?: logSkippedStep("Device issues screen")

    // 3. Device info screen
    openMoreAction("Device info")
    scrollAndFlingDetails()
    navigateBackHome()

    // 4. About screen with its changelog and licenses
    openMoreAction("About Codec Info…")
    requireObjectByTag("AboutList")
    openAboutSubScreen("What's new", "ChangelogList")
    openAboutSubScreen("Licenses", "LicensesList")
    navigateBackHome()
}

@Suppress("unused")
fun UiAutomatorTestScope.swipeToTab(direction: Direction, targetTab: String) {
    // Pages are identified by their content, so the direction is determined from the current page.
    goToPage(targetTab)
}

fun UiAutomatorTestScope.testSettingsRefresh() {
    openMoreAction("Settings")

    // Toggle "Save codec/DRM details to Logcat" to trigger a full list and cache refresh.
    val setting =
        requireObjectByTag("SettingsList").scrollToElementOrNullSafely(Direction.DOWN) {
            hasTextContaining("Save codec/DRM details to Logcat")
        }
    checkNotNull(setting) { "Logcat details setting not found" }.click()
    device.waitForIdle()

    // Go back and wait for content to refresh. The home pager is still on the "More" page, which
    // has no item list.
    navigateBackHome()
    goToPage("Audio")
    requireObjectByTag("WearItemList", 10000L)
}
