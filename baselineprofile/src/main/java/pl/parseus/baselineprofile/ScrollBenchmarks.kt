package pl.parseus.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class ScrollBenchmarks {

    @get:Rule(order = 0) val rule = MacrobenchmarkRule()
    @get:Rule(order = 1) val localeRule = AppLocaleRule()

    @Test
    fun scrollCodecListCompilationNone() = benchmark(CompilationMode.None()) { scrollMainList() }

    @Test
    fun scrollCodecListCompilationBaselineProfiles() =
        benchmark(CompilationMode.Partial(BaselineProfileMode.Require)) { scrollMainList() }

    // Kills the process in setupBlock so caches are empty and scrolling is measured right after a
    // cold start.
    @Test
    fun scrollCodecListColdCompilationNone() =
        benchmark(CompilationMode.None(), coldProcess = true) { scrollMainList() }

    @Test
    fun scrollCodecListColdCompilationBaselineProfiles() =
        benchmark(CompilationMode.Partial(BaselineProfileMode.Require), coldProcess = true) {
            scrollMainList()
        }

    // Includes opening the details, as they're loaded right before they're shown.
    @Test
    fun browseCodecDetailsCompilationNone() =
        benchmark(CompilationMode.None()) { clickThroughCodecList() }

    @Test
    fun browseCodecDetailsCompilationBaselineProfiles() =
        benchmark(CompilationMode.Partial(BaselineProfileMode.Require)) { clickThroughCodecList() }

    private fun benchmark(
        compilationMode: CompilationMode,
        coldProcess: Boolean = false,
        journey: MacrobenchmarkScope.() -> Unit,
    ) {
        rule.measureRepeated(
            packageName = APP_PACKAGE_NAME,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = compilationMode,
            // In WARM mode, the codec list stays cached in the process, so only the measured
            // journey is rendered from scratch.
            // In coldProcess mode, startupMode must be null because StartupMode.COLD kills the
            // process *after* setupBlock.
            startupMode = if (coldProcess) null else StartupMode.WARM,
            iterations = 10,
            setupBlock = {
                if (coldProcess) {
                    killProcess()
                }
                pressHome()
                startActivityAndWait()
                waitForAsyncContent()
                switchToTab("Video")
            },
            measureBlock = journey,
        )
    }
}
