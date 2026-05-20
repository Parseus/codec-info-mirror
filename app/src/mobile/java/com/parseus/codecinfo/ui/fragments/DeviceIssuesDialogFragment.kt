package com.parseus.codecinfo.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.ui.DeviceIssuesScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

class DeviceIssuesDialogFragment : BottomSheetDialogFragment() {

    private var deviceIssuesList: ObjectList<KnownProblem> = emptyObjectList()

    companion object {
        fun show(
            fragmentManager: FragmentManager,
            deviceIssuesList: ObjectList<KnownProblem>
        ) {
            DeviceIssuesDialogFragment().apply {
                this.deviceIssuesList = deviceIssuesList
            }.show(fragmentManager, null)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CodecInfoTheme {
                    DeviceIssuesScreen(deviceIssuesList = deviceIssuesList)
                }
            }
        }
    }
}
