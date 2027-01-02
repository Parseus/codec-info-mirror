package pl.parseus.baselineprofile

import android.content.res.Resources
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.onElements
import androidx.test.uiautomator.waitForStable

// Slow enough to register as a pager drag rather than a tap on a list item when the device is busy.
private const val PAGE_SWIPE_SPEED_DP = 1_500

// The list stays next to the details on a two-pane layout, so back is pressed only on a single
// pane.
// This matches the app's window size class even in split-screen or freeform windows.
private fun UiAutomatorTestScope.closeDetails() {
    if (!hasElement { hasTag("ItemList") }) {
        pressBackKey()
        device.waitForIdle()
        requireObjectByTag("ItemList")
        waitForStableInActiveWindow()
    }
}

// Screens slide in and out with their own back buttons, so the UI has to settle to click the right
// one.
private fun UiAutomatorTestScope.clickToolbarBack(screen: String) {
    waitForStableInActiveWindow()
    requireElement("Back button of the $screen screen") { isInApp() && hasDescription("Back") }
        .click()
    device.waitForIdle()
}

fun UiAutomatorTestScope.switchToTab(text: String) {
    requireObjectByTag("Tab_$text").click()
    device.waitForIdle()
    requireTabContent(text)
}

fun UiAutomatorTestScope.clickThroughCodecList() {
    for (i in 0 until 2) {
        // The list has to be found again, as it leaves the composition while details are shown on a
        // single pane.
        waitForStableInActiveWindow()
        val item = requireObjectByTag("ItemList").onElements { isCodecRow() }.getOrNull(i)
        checkNotNull(item) { "Codec #$i not found in the list" }.click()
        device.waitForIdle()

        scrollAndFlingDetails()
        closeDetails()
    }
}

fun UiAutomatorTestScope.clickThroughDrmList() {
    // 1. Click the first item
    waitForStableInActiveWindow()
    requireObjectByTag("ItemList").requireElement("DRM row") { isDrmRow() }.click()
    device.waitForIdle()
    requireDetailsList()
    closeDetails()

    // 2. Scroll to Widevine, as it has enough info to make the details list scrollable
    val widevine =
        try {
            requireObjectByTag("ItemList").scrollToElementOrNullSafely(Direction.DOWN) {
                isDrmRow("Widevine")
            }
        } catch (_: StaleObjectException) {
            waitForStableInActiveWindow()
            requireObjectByTag("ItemList").scrollToElementOrNullSafely(Direction.DOWN) {
                isDrmRow("Widevine")
            }
        }
    widevine?.let {
        it.click()
        device.waitForIdle()

        scrollAndFlingDetails()
        closeDetails()
    } ?: logSkippedStep("Widevine details")
}

fun UiAutomatorTestScope.testSearch() {
    requireObjectByTag("SearchField").click()
    requireElement("Search back button") { isInApp() && hasDescription("Back") }
    waitForStableInActiveWindow()

    // The input field is moved to a different layout after expanding the search bar.
    requireObjectByTag("SearchField").text = "avc"
    device.waitForIdle()

    // SearchList may initially be empty during the query debounce or recreated after loading, so
    // wait for a codec row inside the current SearchList rather than holding a single SearchList
    // UiObject2 reference.
    requireElement("Search result", 10000L) {
            isCodecRow() && hasAncestor { hasTag("SearchList") }
        }
        .click()
    device.waitForIdle()
    requireDetailsList()
    closeDetails()

    // Exit search only if it's still expanded (it's collapsed after returning from details on a
    // single pane).
    // Pressing back on the main screen would leave the app instead.
    waitForStableInActiveWindow()
    try {
        onElementOrNull(timeoutMs = 0) { isInApp() && hasDescription("Back") }?.click()
    } catch (_: StaleObjectException) {}
    device.waitForIdle()
}

fun UiAutomatorTestScope.scrollMainList() {
    waitForStableInActiveWindow()
    for (direction in listOf(Direction.DOWN, Direction.UP)) {
        try {
            requireObjectByTag("ItemList").apply {
                setGestureMargin(device.displayHeight / 6)
                flingAndSettle(direction)
            }
        } catch (_: StaleObjectException) {
            waitForStableInActiveWindow()
            requireObjectByTag("ItemList").apply {
                setGestureMargin(device.displayHeight / 6)
                flingAndSettle(direction)
            }
        }
    }
}

@Suppress("UnusedReceiverParameter")
fun UiAutomatorTestScope.testHeaderNavigation() {
    // Not used in mobile
}

fun UiAutomatorTestScope.swipeToTab(direction: Direction, targetTab: String) {
    // Swiping between pages is disabled on wide screens, which use a navigation rail instead.
    try {
        findObjectByTag("MainPager", 0L)?.apply {
            setGestureMargin(device.displayWidth / 5)
            val speed = (PAGE_SWIPE_SPEED_DP * Resources.getSystem().displayMetrics.density).toInt()
            swipe(Direction.reverse(direction), 1.0f, speed)
            waitForStable()
        }
    } catch (_: StaleObjectException) {}
    device.waitForIdle()
    clearAccessibilityCache()

    // If a busy frame caused the pager swipe to register as a tap on an item, close the details
    // pane before checking or clicking the tab bar.
    if (hasElement { hasTag("DetailsList") }) {
        closeDetails()
    }

    if (onElementOrNull(2000L) { hasTag("Tab_$targetTab") && isSelected } != null) {
        requireTabContent(targetTab)
    } else {
        switchToTab(targetTab)
    }
}

fun UiAutomatorTestScope.testSettingsRefresh() {
    waitForStableInActiveWindow()
    requireObjectByTag("SettingsButton").click()
    device.waitForIdle()
    if (findObjectByTag("SettingsList", 5000L) == null) {
        waitForStableInActiveWindow()
        findObjectByTag("SettingsButton")?.click()
        device.waitForIdle()
    }

    // Toggle "Show an indicator on hardware codecs"
    val setting =
        requireObjectByTag("SettingsList").scrollToElementOrNullSafely(Direction.DOWN) {
            hasTextContaining("Show an indicator on hardware codecs")
        }
    checkNotNull(setting) { "Hardware codec indicator setting not found" }.click()
    device.waitForIdle()

    // Go back and wait for content to refresh (the current tab might not contain any codecs)
    pressBackKey()
    device.waitForIdle()
    requireObjectByTag("ItemList", 10000L)
}

fun UiAutomatorTestScope.testOtherScreens() {
    // 1. Item context menu
    switchToTab("Audio")
    requireObjectByTag("ItemList").requireElement("Codec row") { isCodecRow() }.longClick()
    requireElement("Item context menu", 2000L) { hasText("Copy codec name") }
    pressBackKey()
    check(waitUntilGone(2000L) { hasText("Copy codec name") }) { "Item context menu wasn't closed" }

    // 2. Device info dialog (directly in app bar on wide screens, or inside overflow menu on
    // compact screens)
    val directDeviceInfoButton =
        onElementOrNull(timeoutMs = 0) { isInApp() && hasDescription("Device info") }
    if (directDeviceInfoButton != null) {
        directDeviceInfoButton.click()
    } else {
        requireElement("More options button") { isInApp() && hasDescription("More options") }
            .click()
        requireElement("Device info menu item", 2000L) { hasText("Device info") }.click()
    }
    requireElement("Device info dialog", 2000L) { hasText("Device info") }
    pressBackKey()
    check(waitUntilGone(2000L) { hasText("Device info") }) { "Device info dialog wasn't closed" }

    // 3. Device issues dialog (the button is shown only on affected devices)
    val directIssuesButton =
        onElementOrNull(timeoutMs = 0) { isInApp() && hasDescription("Show device warnings") }
    if (directIssuesButton != null) {
        directIssuesButton.click()
        requireElement("Device issues dialog", 2000L) { hasText("Description:") }
        pressBackKey()
        check(waitUntilGone(2000L) { hasText("Description:") }) {
            "Device issues dialog wasn't closed"
        }
    } else {
        val moreButton =
            onElementOrNull(timeoutMs = 0) { isInApp() && hasDescription("More options") }
        if (moreButton != null) {
            moreButton.click()
            val issuesMenuItem =
                onElementOrNull(timeoutMs = 1000L) { hasText("Show device warnings") }
            if (issuesMenuItem != null) {
                issuesMenuItem.click()
                requireElement("Device issues dialog", 2000L) { hasText("Description:") }
                pressBackKey()
                check(waitUntilGone(2000L) { hasText("Description:") }) {
                    "Device issues dialog wasn't closed"
                }
            } else {
                pressBackKey()
                logSkippedStep("Device issues dialog")
            }
        } else {
            logSkippedStep("Device issues dialog")
        }
    }

    // 4. Keyboard shortcuts dialog
    requireObjectByTag("SettingsButton").click()
    device.waitForIdle()

    val shortcutsItem =
        requireObjectByTag("SettingsList")
            .apply { setGestureMargin(device.displayHeight / 6) }
            .scrollToElementOrNullSafely(Direction.DOWN) {
                hasTextContaining("Keyboard shortcuts")
            }
    checkNotNull(shortcutsItem) { "Keyboard shortcuts item not found in settings" }.click()
    // Every shortcut row merges its key and description into a single node.
    requireElement("Keyboard shortcuts dialog", 2000L) { hasTextContaining("Switch to Audio tab") }
    pressBackKey()
    check(waitUntilGone(2000L) { hasTextContaining("Switch to Audio tab") }) {
        "Keyboard shortcuts dialog wasn't closed"
    }

    // 5. About screen
    val aboutItem =
        requireObjectByTag("SettingsList")
            .apply { setGestureMargin(device.displayHeight / 6) }
            .scrollToElementOrNullSafely(Direction.DOWN) {
                hasTextContaining("About Codec Info")
            }
    checkNotNull(aboutItem) { "About item not found in settings" }.click()
    device.waitForIdle()

    // 6. Changelog bottom sheet. The changelog starts with a "Version x.y.z" header, unlike the
    // plain "Version" header
    // of the app version item, so a match means the changelog was loaded.
    requireElement("Changelog item") { isInApp() && hasTextContaining("What's new") }.click()
    requireElement("Changelog", 5000L) { hasTextContaining("Version ") }
    pressBackKey()
    check(waitUntilGone(2000L) { hasTextContaining("Version ") }) { "Changelog wasn't closed" }

    // 7. Licenses dialog
    requireElement("Licenses item") { isInApp() && hasTextContaining("Licenses") }.click()
    requireElement("Licenses dialog", 2000L) { hasText("Notices for:") }
    pressBackKey()
    check(waitUntilGone(2000L) { hasText("Notices for:") }) {
        "Licenses dialog wasn't closed"
    }

    clickToolbarBack("About")
    clickToolbarBack("Settings")
}

fun UiAutomatorTestScope.testTwoPane() {
    // A phone in landscape reaches the medium width class, so the list and details are shown side
    // by side.
    device.setOrientationLandscape()
    try {
        // The activity is recreated after rotating, so the old layout mustn't be used.
        waitForStableInActiveWindow()
        requireObjectByTag("ItemList", 10000L)

        switchToTab("Audio")
        clickThroughCodecList()

        // closeDetails() leaves the details open only on a two-pane layout.
        if (hasElement { hasTag("DetailsList") }) {
            switchToTab("Video")
            clickThroughCodecList()

            // A selected item would be shown as a single pane after rotating back, so it's
            // deselected first.
            pressBackKey()
            check(waitUntilGone(2000L) { hasTag("DetailsList") }) { "Details weren't closed" }
        } else {
            logSkippedStep("Two-pane layout (the window is too narrow in landscape)")
        }
    } finally {
        device.setOrientationNatural()
        device.unfreezeRotation()
    }
}
