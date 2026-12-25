package pl.parseus.baselineprofile

import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.onElementOrNull

// TV Material components react only to D-pad keys, so the UI is navigated by moving focus instead
// of clicking.

private fun AccessibilityNodeInfo.isDrawerItem(label: String? = null): Boolean =
    if (label != null) hasTag("TvDrawerItem_$label")
    else viewIdResourceName?.startsWith("TvDrawerItem_") == true

private fun UiAutomatorTestScope.isMainScreenShown(): Boolean =
    onElementOrNull(1000L) { isDrawerItem() } != null

// Moves focus up or down until the matching element (or one of its descendants or ancestors) is
// focused.
private fun UiAutomatorTestScope.moveFocusTo(
    maxSteps: Int = 20,
    target: AccessibilityNodeInfo.() -> Boolean,
): Boolean {
    repeat(maxSteps) {
        try {
            clearAccessibilityCache()
            val element = onElementOrNull(timeoutMs = 0, block = target)
            if (
                element != null &&
                    (element.isFocused ||
                        element.onElementOrNull(timeoutMs = 0) { isFocused } != null)
            ) {
                return true
            }
            val focusedNode = onElementOrNull(timeoutMs = 0) { isInApp() && isFocused }
            // E.g. the text of a list item can be exposed as a child of the focused item.
            if (focusedNode?.onElementOrNull(timeoutMs = 0, block = target) != null) return true
            // A focused list item can also be exposed next to the node with its merged description,
            // with the same bounds.
            if (
                element != null &&
                    focusedNode != null &&
                    element.visibleBounds.contains(
                        focusedNode.visibleCenter.x,
                        focusedNode.visibleCenter.y,
                    )
            ) {
                return true
            }

            val focused = onElementOrNull(timeoutMs = 0) { isFocused && isClickable }
            if (
                element != null &&
                    focused != null &&
                    element.visibleCenter.y < focused.visibleCenter.y
            ) {
                device.pressDPadUp()
            } else {
                // Also scrolls lists until the target is composed and gives initial focus if
                // nothing is focused yet.
                device.pressDPadDown()
            }
        } catch (_: StaleObjectException) {}
        device.waitForIdle()
    }
    return false
}

private fun UiAutomatorTestScope.openDrawerItem(label: String) {
    check(isMainScreenShown()) { "Main screen not shown" }

    for (@Suppress("UnusedVariable") i in 0 until 3) {
        clearAccessibilityCache()
        if (hasElement { isDrawerItem() && isFocused }) break
        device.pressDPadLeft()
        device.waitForIdle()
    }

    check(moveFocusTo { isDrawerItem(label) }) {
        "Couldn't move focus to the \"$label\" drawer item"
    }
    device.pressDPadCenter()
    device.waitForIdle()
}

// Secondary screens replace the main screen, so the drawer disappears once the transition is
// finished.
// Until then, the main screen would be considered as still shown, e.g. when navigating back.
private fun UiAutomatorTestScope.openSecondaryScreen(label: String, tag: String) {
    openDrawerItem(label)
    requireObjectByTag(tag)
    check(waitUntilGone(5000L) { isDrawerItem() }) { "\"$label\" screen not shown" }
}

private fun UiAutomatorTestScope.isItemListFocused(): Boolean {
    clearAccessibilityCache()
    return findObjectByTag("ItemList", 0L)?.onElementOrNull(timeoutMs = 0) { isFocused } != null
}

private fun UiAutomatorTestScope.focusItemList() {
    requireObjectByTag("ItemList", 10000L)

    repeat(3) {
        if (isItemListFocused()) return
        device.pressDPadRight()
        device.waitForIdle()
    }
    // Moving right from the drawer can land on the filter chip row above ItemList.
    repeat(2) {
        if (isItemListFocused()) return
        device.pressDPadDown()
        device.waitForIdle()
    }
    check(isItemListFocused()) { "Couldn't move focus to the item list" }
}

private fun UiAutomatorTestScope.isKeyboardShown(): Boolean {
    clearAccessibilityCache()
    return uiAutomation.windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
}

private fun UiAutomatorTestScope.waitUntilKeyboardHidden(): Boolean {
    val deadline = SystemClock.uptimeMillis() + 2000L
    while (isKeyboardShown()) {
        if (SystemClock.uptimeMillis() >= deadline) return false
        SystemClock.sleep(100L)
    }
    return true
}

// The trailing icons of the search field are its descendants, so they're checked by the bounds of
// the field.
private fun UiAutomatorTestScope.isFocusOutsideSearchField(): Boolean {
    clearAccessibilityCache()
    val searchField = findObjectByTag("SearchField", 0L) ?: return false
    // Nothing may be focused for a moment after a key press.
    val focused = onElementOrNull(timeoutMs = 0) { isInApp() && isFocused } ?: return false
    return !searchField.visibleBounds.contains(focused.visibleCenter.x, focused.visibleCenter.y)
}

// The search field ignores D-pad keys from virtual devices (used by UiAutomator) instead of moving
// focus with them,
// so they would only move the cursor. The Tab key moves focus to the next element instead.
private fun UiAutomatorTestScope.moveFocusOutOfSearchField(): Boolean {
    repeat(3) {
        device.pressKeyCode(KeyEvent.KEYCODE_TAB)
        device.waitForIdle()

        val deadline = SystemClock.uptimeMillis() + 500L
        while (true) {
            if (isFocusOutsideSearchField()) return true
            if (SystemClock.uptimeMillis() >= deadline) break
            SystemClock.sleep(100L)
        }
    }
    return false
}

private fun UiAutomatorTestScope.isMainScreenFocused(): Boolean {
    clearAccessibilityCache()
    return hasElement { isDrawerItem() && isFocused } || isItemListFocused()
}

private fun UiAutomatorTestScope.isAnythingFocused(): Boolean {
    clearAccessibilityCache()
    return hasElement { isInApp() && isFocused }
}

// The previous screen keeps focus until the transition is finished, so D-pad keys pressed earlier
// would be lost.
// Focus isn't always restored after the transition (e.g. after visiting the subscreens of the About
// screen), so nothing
// being focused is accepted too once the transition (700 ms by default) has to be finished.
private fun UiAutomatorTestScope.waitForMainScreenFocus() {
    val start = SystemClock.uptimeMillis()
    while (!isMainScreenFocused()) {
        val elapsed = SystemClock.uptimeMillis() - start
        if (elapsed >= 1500L && !isAnythingFocused()) return
        check(elapsed < 5000L) { "Focus wasn't moved to the main screen" }
        SystemClock.sleep(100L)
    }
}

// Pressing back on the main screen would leave the app, so check the current screen before every
// press.
private fun UiAutomatorTestScope.navigateBackToMainScreen() {
    if (isMainScreenShown()) return

    repeat(4) {
        pressBackKey()
        // Waiting longer than a transition also prevents pressing back again while the previous
        // screen is appearing.
        if (onElementOrNull(2000L) { isDrawerItem() } != null) {
            waitForMainScreenFocus()
            return
        }
    }
    error("Couldn't navigate back to the main screen")
}

// Details replace the current screen too, so the transition is awaited the same way as for
// secondary screens.
private fun UiAutomatorTestScope.openFocusedItem() {
    device.pressDPadCenter()
    device.waitForIdle()
    requireDetailsList()
    check(waitUntilGone(5000L) { isDrawerItem() }) { "Details screen not shown" }
}

private fun UiAutomatorTestScope.browseDetails() {
    requireDetailsList()

    repeat(6) { device.pressDPadDown() }
    device.waitForIdle()
    repeat(6) { device.pressDPadUp() }
    device.waitForIdle()
}

fun UiAutomatorTestScope.switchToTab(text: String) {
    openDrawerItem(text)
    requireTabContent(text)
}

fun UiAutomatorTestScope.clickThroughCodecList() {
    for (i in 0 until 2) {
        focusItemList()

        // Focus isn't restored after returning from details, so move it to the next item manually.
        repeat(i) { device.pressDPadDown() }
        openFocusedItem()

        browseDetails()
        navigateBackToMainScreen()
    }
}

fun UiAutomatorTestScope.clickThroughDrmList() {
    // 1. Open the first item
    focusItemList()
    openFocusedItem()
    navigateBackToMainScreen()

    // 2. Move to Widevine, as it has enough info to make the details list scrollable
    focusItemList()
    if (moveFocusTo { isDrmRow("Widevine") }) {
        openFocusedItem()
        browseDetails()
        navigateBackToMainScreen()
    } else {
        logSkippedStep("Widevine details")
    }
}

fun UiAutomatorTestScope.testSearch() {
    openSecondaryScreen("Search", "SearchField")

    val searchField = requireObjectByTag("SearchField")
    searchField.text = "avc"
    device.waitForIdle()

    // The keyboard handles the Enter key itself, so the action of its search key is performed
    // instead.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        check(
            searchField.accessibilityNodeInfo.performAction(
                AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id
            )
        ) {
            "Couldn't submit the search query"
        }
    } else {
        device.pressEnter()
    }
    device.waitForIdle()

    // The search field stays focused with the keyboard shown after submitting, and the keyboard
    // would consume D-pad keys.
    // The back key is handled by the keyboard first, so it only hides the keyboard.
    if (isKeyboardShown()) {
        pressBackKey()
        check(waitUntilKeyboardHidden()) { "Keyboard wasn't hidden" }
    }

    check(moveFocusOutOfSearchField()) { "Couldn't move focus out of the search field" }

    requireObjectByTag("SearchList")
    check(moveFocusTo { isCodecRow() }) { "Couldn't move focus to a search result" }
    openFocusedItem()
    browseDetails()
    navigateBackToMainScreen()
}

fun UiAutomatorTestScope.testHeaderNavigation() {
    // Navigate the drawer/header area
    device.pressDPadLeft()
    device.waitForIdle()
    device.pressDPadUp()
    device.pressDPadDown()
    device.waitForIdle()

    device.pressDPadRight() // Go back to content
    device.waitForIdle()
}

private fun UiAutomatorTestScope.openDrawerScreen(
    label: String,
    tag: String,
    browse: Boolean = true,
) {
    openSecondaryScreen(label, tag)
    if (browse) {
        repeat(6) { device.pressDPadDown() }
        device.waitForIdle()
    }
    navigateBackToMainScreen()
}

private fun UiAutomatorTestScope.openAboutSubScreen(label: String, tag: String) {
    check(moveFocusTo { hasText(label) }) { "Couldn't move focus to the \"$label\" button" }
    device.pressDPadCenter()
    device.waitForIdle()

    requireObjectByTag(tag)
    repeat(6) { device.pressDPadDown() }
    device.waitForIdle()

    // Back returns to the main About screen first.
    pressBackKey()
    requireObjectByTag("AboutList")
}

fun UiAutomatorTestScope.testOtherScreens() {
    // 1. Item context menu, opened with a long press of the D-pad center button
    focusItemList()
    device.executeShellCommand("input keyevent --longpress KEYCODE_DPAD_CENTER")
    device.waitForIdle()

    if (onElementOrNull(2000L) { hasTextStartingWith("Copy ") } != null) {
        pressBackKey()
        check(waitUntilGone(2000L) { hasTextStartingWith("Copy ") }) {
            "Item context menu wasn't closed"
        }
    } else {
        logSkippedStep("Item context menu")
    }
    // In case the long press was handled as a regular click
    navigateBackToMainScreen()

    // 2. Device issues screen (the drawer item is shown only on affected devices)
    if (hasElement { isDrawerItem("Known issue(s) detected:") }) {
        openDrawerScreen("Known issue(s) detected:", "DeviceIssuesList")
    } else {
        logSkippedStep("Device issues screen")
    }

    // 3. Device info and share (sharing itself would leave the app)
    openDrawerScreen("Device info", "DeviceInfoList")
    openDrawerScreen("Share", "ShareList", browse = false)

    // 4. Keyboard shortcuts and About (with its changelog and licenses) inside Settings
    openSecondaryScreen("Settings", "SettingsList")
    check(moveFocusTo { hasText("Keyboard shortcuts") }) {
        "Couldn't move focus to the \"Keyboard shortcuts\" setting"
    }
    device.pressDPadCenter()
    device.waitForIdle()
    requireObjectByTag("KeyboardShortcutsList")
    pressBackKey()
    requireObjectByTag("SettingsList")

    check(moveFocusTo { hasText("About Codec Info…") }) {
        "Couldn't move focus to the \"About Codec Info…\" setting"
    }
    device.pressDPadCenter()
    device.waitForIdle()
    requireObjectByTag("AboutList")
    openAboutSubScreen("What's new", "ChangelogList")
    openAboutSubScreen("Licenses", "LicensesList")
    navigateBackToMainScreen()
}

fun UiAutomatorTestScope.scrollMainList() {
    focusItemList()

    repeat(10) { device.pressDPadDown() }
    device.waitForIdle()
    repeat(10) { device.pressDPadUp() }
    device.waitForIdle()
}

@Suppress("unused")
fun UiAutomatorTestScope.swipeToTab(direction: Direction, targetTab: String) {
    // TV doesn't use swiping for tabs, it uses the drawer.
    switchToTab(targetTab)
}

fun UiAutomatorTestScope.testSettingsRefresh() {
    openSecondaryScreen("Settings", "SettingsList")
    check(moveFocusTo { hasTextContaining("Show an indicator on hardware codecs") }) {
        "Couldn't move focus to the hardware codec indicator setting"
    }
    device.pressDPadCenter()
    device.waitForIdle()

    // Go back and wait for content to refresh
    navigateBackToMainScreen()
    requireObjectByTag("ItemList", 10000L)
}
