package pl.parseus.baselineprofile

import android.content.res.Resources
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.ElementNotFoundException
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.onElementOrNull
import androidx.test.uiautomator.scrollToElementOrNull
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.waitForStable

private const val LOG_TAG = "BaselineProfile"

// The same speed as the one used by UiObject2.fling().
private const val FLING_SPEED_DP = 7_500

// A fling stops moving the list at once, so a shorter interval than the default 500 ms is enough to
// confirm it.
private const val SETTLED_INTERVAL_MS = 200L

fun AccessibilityNodeInfo.hasTag(tag: String): Boolean = viewIdResourceName == tag

fun AccessibilityNodeInfo.hasAncestor(block: AccessibilityNodeInfo.() -> Boolean): Boolean {
    var current = parent
    while (current != null) {
        if (current.block()) return true
        current = current.parent
    }
    return false
}

fun AccessibilityNodeInfo.hasDescription(description: String): Boolean =
    contentDescription?.toString() == description

fun AccessibilityNodeInfo.hasText(text: String): Boolean = textAsString() == text

fun AccessibilityNodeInfo.hasTextContaining(text: String): Boolean =
    textAsString()?.contains(text) == true

fun AccessibilityNodeInfo.hasTextStartingWith(text: String): Boolean =
    textAsString()?.startsWith(text) == true

// Element lookups cover all windows, so this filters out e.g. the back button of the system
// navigation bar.
fun AccessibilityNodeInfo.isInApp(): Boolean = packageName?.toString() == APP_PACKAGE_NAME

// Codec rows are described as "<category> codec - <type>: <name> for <MIME type>".
fun AccessibilityNodeInfo.isCodecRow(category: String? = null): Boolean {
    val description = contentDescription ?: return false
    return if (category != null) description.startsWith("$category codec - ")
    else description.contains(" codec - ")
}

fun AccessibilityNodeInfo.isDrmRow(name: String = ""): Boolean =
    contentDescription?.startsWith("DRM: $name") == true

fun UiAutomatorTestScope.waitForAsyncContent() {
    checkNotNull(onElementOrNull(10000L) { isCodecRow() }) { "Codec list wasn't loaded" }
}

// The app doesn't send accessibility events to UiAutomator, so cached nodes may keep their outdated
// state
// (e.g. bounds after a swipe or focus after a key press) until the cache is cleared.
fun UiAutomatorTestScope.clearAccessibilityCache() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) uiAutomation.clearCache()
}

fun UiAutomatorTestScope.hasElement(block: AccessibilityNodeInfo.() -> Boolean): Boolean =
    onElementOrNull(timeoutMs = 0, block = block) != null

// The predicate API doesn't provide a "gone" condition, so it's polled the same way as onElement.
fun UiAutomatorTestScope.waitUntilGone(
    timeoutMs: Long,
    block: AccessibilityNodeInfo.() -> Boolean,
): Boolean {
    val deadline = SystemClock.uptimeMillis() + timeoutMs
    while (hasElement(block)) {
        if (SystemClock.uptimeMillis() >= deadline) return false
        SystemClock.sleep(100L)
    }
    return true
}

fun UiAutomatorTestScope.findObjectByTag(tag: String, timeout: Long = 2000L): UiObject2? =
    onElementOrNull(timeout) { hasTag(tag) }

fun UiAutomatorTestScope.requireObjectByTag(tag: String, timeout: Long = 5000L): UiObject2 =
    checkNotNull(findObjectByTag(tag, timeout)) { "Element with the \"$tag\" test tag not found" }

// onElement throws an exception without any details, so these wrappers describe what's missing
// instead.
fun UiAutomatorTestScope.requireElement(
    description: String,
    timeout: Long = 5000L,
    block: AccessibilityNodeInfo.() -> Boolean,
): UiObject2 = checkNotNull(onElementOrNull(timeout, block = block)) { "$description not found" }

fun UiObject2.requireElement(
    description: String,
    timeout: Long = 5000L,
    block: AccessibilityNodeInfo.() -> Boolean,
): UiObject2 = checkNotNull(onElementOrNull(timeout, block = block)) { "$description not found" }

// UiObject2.scrollToElementOrNull() rethrows ElementNotFoundException once its timeout passes
// instead of returning null
// (UiAutomator 2.4.1), so a missing optional element would fail the journey.
fun UiObject2.scrollToElementOrNullSafely(
    direction: Direction,
    block: AccessibilityNodeInfo.() -> Boolean,
): UiObject2? =
    try {
        scrollToElementOrNull(direction, block = block)
    } catch (_: ElementNotFoundException) {
        null
    }

// Optional steps depend on the device (e.g. available DRMs), so skipping them doesn't fail the
// journey.
fun logSkippedStep(step: String) {
    Log.w(LOG_TAG, "Skipped optional step: $step")
}

fun UiAutomatorTestScope.requireTabContent(tab: String) {
    requireElement("Content of the $tab tab") { if (tab == "DRM") isDrmRow() else isCodecRow(tab) }
}

// The details list appears only after the details are loaded.
fun UiAutomatorTestScope.requireDetailsList(): UiObject2 = requireObjectByTag("DetailsList", 10000L)

fun UiAutomatorTestScope.scrollAndFlingDetails() {
    val detailsList = requireDetailsList()
    try {
        // Short details fit on the screen, so there's nothing to fling.
        if (!detailsList.isScrollable) return

        detailsList.setGestureMargin(device.displayWidth / 5)
        detailsList.flingAndSettle(Direction.DOWN)
        detailsList.flingAndSettle(Direction.UP)
    } catch (_: StaleObjectException) {}
}

// UiObject2.fling() waits up to 5 s for a scroll event after every gesture, but the app doesn't
// send accessibility
// events to UiAutomator. A swipe performs the same gesture without waiting, so the element is
// awaited to settle instead.
fun UiObject2.flingAndSettle(direction: Direction) {
    val speed = (FLING_SPEED_DP * Resources.getSystem().displayMetrics.density).toInt()
    swipe(Direction.reverse(direction), 1.0f, speed)
    waitForStable(stableIntervalMs = SETTLED_INTERVAL_MS)
}

// UiDevice.pressBack() additionally waits up to 1 s for a window change event, which the app
// doesn't send to UiAutomator.
// Every back press has to be followed by waiting for the expected screen instead.
fun UiAutomatorTestScope.pressBackKey() {
    device.pressKeyCode(KeyEvent.KEYCODE_BACK)
}
