package pl.parseus.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// The two-pane layout exists only on mobile, so this journey isn't a part of the shared generator.
@RunWith(AndroidJUnit4::class)
@LargeTest
class TwoPaneBaselineProfileGenerator {

    @get:Rule(order = 0) val rule = BaselineProfileRule()
    @get:Rule(order = 1) val localeRule = AppLocaleRule()

    @Test
    fun generateTwoPaneProfile() = rule.collectJourney {
        testTwoPane()
    }
}
