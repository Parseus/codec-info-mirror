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
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.ui.DeviceInfoScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

class DeviceInfoDialogFragment : BottomSheetDialogFragment() {

    private var properties: ObjectList<DetailsProperty> = emptyObjectList()
    private var onShareClick: () -> Unit = {}

    companion object {
        fun show(
            fragmentManager: FragmentManager,
            properties: ObjectList<DetailsProperty>,
            onShareClick: () -> Unit
        ) {
            DeviceInfoDialogFragment().apply {
                this.properties = properties
                this.onShareClick = onShareClick
            }.show(fragmentManager, null)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CodecInfoTheme {
                    DeviceInfoScreen(
                        properties = properties,
                        onShareClick = onShareClick,
                        onCloseClick = { dismiss() }
                    )
                }
            }
        }
    }
}