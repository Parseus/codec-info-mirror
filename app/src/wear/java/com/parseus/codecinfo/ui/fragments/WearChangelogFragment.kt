package com.parseus.codecinfo.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.ui.WearChangelogScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.AboutViewModel

class WearChangelogFragment : Fragment() {

    private val viewModel: AboutViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent {
                val changelogEntries by viewModel.changelogEntries.collectAsStateWithLifecycle()

                CodecInfoTheme {
                    WearChangelogScreen(
                        changelogEntries = changelogEntries,
                        onDismiss = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }

}
