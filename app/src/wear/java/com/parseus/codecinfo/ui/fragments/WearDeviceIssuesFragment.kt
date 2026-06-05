package com.parseus.codecinfo.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.ui.WearDeviceIssuesScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.viewmodels.ItemsViewModel

class WearDeviceIssuesFragment : Fragment() {

    private val itemsViewModel: ItemsViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent {
                val isAmbientMode by itemsViewModel.isAmbientMode.collectAsStateWithLifecycle()
                val deviceIssuesList = remember(DEVICE_PROBLEMS_DB) {
                    DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) }
                }

                CodecInfoTheme {
                    WearDeviceIssuesScreen(
                        deviceIssuesList = deviceIssuesList,
                        isAmbientMode = isAmbientMode,
                        onDismiss = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }
}
