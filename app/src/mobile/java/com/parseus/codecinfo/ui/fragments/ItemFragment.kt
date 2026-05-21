package com.parseus.codecinfo.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kieronquinn.monetcompat.app.MonetFragment
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.ui.ItemScreen
import com.parseus.codecinfo.ui.MainActivity
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.copyDetails
import com.parseus.codecinfo.utils.copyName
import com.parseus.codecinfo.utils.navigateToDetails
import com.parseus.codecinfo.utils.shareItem
import com.parseus.codecinfo.viewmodels.ItemsViewModel

class ItemFragment : MonetFragment() {

    private lateinit var infoType: InfoType
    private val viewModel: ItemsViewModel by activityViewModels()
    private var isFullyDrawnReporterAdded = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        super.onCreateView(inflater, container, savedInstanceState)

        infoType = InfoType.fromInt(requireArguments().getInt("infoType"))

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CodecInfoTheme {
                    val codecList by when (infoType) {
                        InfoType.Audio -> viewModel.allAudioState.collectAsStateWithLifecycle()
                        InfoType.Video -> viewModel.allVideoState.collectAsStateWithLifecycle()
                        else -> remember { mutableStateOf(null) }
                    }
                    val drmList by if (infoType == InfoType.DRM) {
                        viewModel.allDrmsState.collectAsStateWithLifecycle()
                    } else {
                        remember { mutableStateOf(null) }
                    }

                    val isLoading = when (infoType) {
                        InfoType.Audio -> codecList == null
                        InfoType.Video -> codecList == null
                        InfoType.DRM -> drmList == null
                    }

                    if (!isLoading) {
                        removeFullyDrawnReporter()
                    }

                    ItemScreen(
                        infoType = infoType,
                        codecList = codecList,
                        drmList = drmList,
                        isLoading = isLoading,
                        onItemClick = { item -> navigateToDetails(requireActivity(), item) },
                        onCopyName = { item -> copyName(requireContext(), item, view) },
                        onCopyDetails = { item -> copyDetails(requireContext(), viewLifecycleOwner, item, view) },
                        onShare = { item ->
                            shareItem(requireContext(), viewLifecycleOwner, item) { text, title ->
                                (activity as? MainActivity)?.shareSingleItem(text, title)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        addFullyDrawnReporter()

        when (infoType) {
            InfoType.Audio -> viewModel.updateAudioList(requireContext())
            InfoType.Video -> viewModel.updateVideoList(requireContext())
            InfoType.DRM -> viewModel.updateDrmList(requireContext())
        }
    }

    override fun onDestroyView() {
        removeFullyDrawnReporter()
        super.onDestroyView()
    }

    private fun addFullyDrawnReporter() {
        if (!isFullyDrawnReporterAdded) {
            requireActivity().fullyDrawnReporter.addReporter()
            isFullyDrawnReporterAdded = true
        }
    }

    private fun removeFullyDrawnReporter() {
        if (isFullyDrawnReporterAdded) {
            activity?.fullyDrawnReporter?.removeReporter()
            isFullyDrawnReporterAdded = false
        }
    }

}