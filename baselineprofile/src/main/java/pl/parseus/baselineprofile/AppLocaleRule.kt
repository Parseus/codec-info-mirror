package pl.parseus.baselineprofile

import android.os.Build
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.rules.TestWatcher
import org.junit.runner.Description

private const val LOCALE_RULE_TAG = "AppLocaleRule"
private const val TEST_LOCALE = "en-US"

// UI assertions match the default English strings, so force the target app to US English
// regardless of the device's system locale (including non-US English variants like en-001).
class AppLocaleRule : TestWatcher() {

    private var previousLocales: String? = null

    override fun starting(description: Description) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Log.w(
                LOCALE_RULE_TAG,
                "Per-app locales require API 33+; UI assertions expect English strings",
            )
            return
        }

        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        previousLocales =
            parseAppLocales(
                device.executeShellCommand("cmd locale get-app-locales $APP_PACKAGE_NAME")
            )
        device.executeShellCommand(
            "cmd locale set-app-locales $APP_PACKAGE_NAME --locales $TEST_LOCALE"
        )
    }

    override fun finished(description: Description) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val previous = previousLocales
        val restoreCmd =
            if (previous.isNullOrEmpty()) {
                "cmd locale set-app-locales $APP_PACKAGE_NAME"
            } else {
                "cmd locale set-app-locales $APP_PACKAGE_NAME --locales $previous"
            }
        device.executeShellCommand(restoreCmd)
    }

    private fun parseAppLocales(output: String): String {
        val start = output.indexOf('[')
        val end = output.lastIndexOf(']')
        if (start == -1 || end <= start) return ""
        return output.substring(start + 1, end).replace(" ", "")
    }
}
