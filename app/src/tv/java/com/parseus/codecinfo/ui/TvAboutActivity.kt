package com.parseus.codecinfo.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.externalLinks.TvFallbackWebBrowser
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.ToastCompat
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.externalAppIntentFlags

class TvAboutActivity : BaseTvActivity() {

    private enum class AboutScreen { Main, Licenses, Changelog }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CodecInfoTheme {
                var currentScreen by rememberSaveable { mutableStateOf(AboutScreen.Main) }
                var fallbackUrl by rememberSaveable { mutableStateOf<Uri?>(null) }

                BackHandler(enabled = fallbackUrl != null || currentScreen != AboutScreen.Main) {
                    when {
                        fallbackUrl != null -> fallbackUrl = null
                        currentScreen != AboutScreen.Main -> currentScreen = AboutScreen.Main
                    }
                }

                val onChangelogClick = remember { {
                    currentScreen = AboutScreen.Changelog
                } }
                val onLicensesClick = remember { {
                    currentScreen = AboutScreen.Licenses
                } }
                val onFeedbackClick = remember { { sendFeedbackEmail() } }
                val onBugReportClick = remember { {
                    openUrl(ISSUE_PAGE) { fallbackUrl = it }
                } }
                val onCodebergClick = remember { {
                    openUrl(REPOSITORY_PAGE) { fallbackUrl = it }
                } }
                val onBackClick = remember { { finish() } }

                if (fallbackUrl != null) {
                    TvFallbackWebBrowser(
                        url = fallbackUrl!!,
                        onDismissRequest = { fallbackUrl = null }
                    )
                } else {
                    when (currentScreen) {
                        AboutScreen.Main -> {
                            TvAboutScreen(
                                onChangelogClick = onChangelogClick,
                                onLicensesClick = onLicensesClick,
                                onFeedbackClick = onFeedbackClick,
                                onBugReportClick = onBugReportClick,
                                onCodebergClick = onCodebergClick,
                                onBackClick = onBackClick
                            )
                        }

                        AboutScreen.Licenses -> {
                            TvLicensesScreen { library ->
                                openUrl(library.url) { fallbackUrl = it }
                            }
                        }

                        AboutScreen.Changelog -> {
                            TvChangelogScreen()
                        }
                    }
                }
            }
        }
    }

    private fun openUrl(url: String, onFallback: (Uri) -> Unit) {
        val uri = url.toUri()
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.addFlags(externalAppIntentFlags)

        val activityResolve = intent.resolveActivity(packageManager)
        if (activityResolve != null && activityResolve.packageName != TV_PACKAGE_STUB) {
            try {
                startActivity(intent)
            } catch (_: Exception) {
                onFallback(uri)
            }
        } else {
            onFallback(uri)
        }

    }

    private fun sendFeedbackEmail() {
        val feedbackEmail = getString(R.string.feedback_email)
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()
            putExtra(Intent.EXTRA_EMAIL, arrayOf(feedbackEmail))
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_subject))
        }
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(Intent.createChooser(intent, getString(R.string.choose_email)))
        } else {
            try {
                copyToClipboard("email", feedbackEmail, false)
                ToastCompat.makeText(this, R.string.no_email_apps_clipboard, Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                ToastCompat.makeText(this, R.string.no_email_apps, Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        private const val REPOSITORY_PAGE = "https://codeberg.org/Parseus/codecinfo"
        private const val ISSUE_PAGE = "https://codeberg.org/Parseus/codecinfo/issues"

        private const val TV_PACKAGE_STUB = "com.android.tv.frameworkpackagestubs"
    }
}