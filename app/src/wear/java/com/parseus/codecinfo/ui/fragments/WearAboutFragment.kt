package com.parseus.codecinfo.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.WearAboutScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.externalAppIntentFlags
import com.parseus.codecinfo.viewmodels.AboutViewModel

class WearAboutFragment : Fragment() {

    private val viewModel: AboutViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent {
                val appVersion by viewModel.appVersion.collectAsStateWithLifecycle()

                CodecInfoTheme {
                    WearAboutScreen(
                        appVersion = appVersion,
                        onChangelogClick = {
                            parentFragmentManager.beginTransaction()
                                .replace(android.R.id.content, WearChangelogFragment())
                                .addToBackStack(null).commit()
                        },
                        onLicensesClick = {
                            parentFragmentManager.beginTransaction()
                                .replace(android.R.id.content, WearLicensesFragment())
                                .addToBackStack(null).commit()
                        },
                        onBugReportClick = { openUrl(ISSUE_PAGE) },
                        onCodebergClick = { openUrl(REPOSITORY_PAGE) },
                        onDismiss = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }

    private fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(externalAppIntentFlags)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.no_apps_for_action, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        private const val REPOSITORY_PAGE = "https://codeberg.org/Parseus/codecinfo"
        private const val ISSUE_PAGE = "https://codeberg.org/Parseus/codecinfo/issues"
    }
}
