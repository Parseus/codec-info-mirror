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
import androidx.fragment.app.commit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.kieronquinn.monetcompat.app.MonetFragment
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.ItemScreen
import com.parseus.codecinfo.ui.MainActivity
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.getSelectedCodecInfoString
import com.parseus.codecinfo.utils.getSelectedDrmInfoString
import com.parseus.codecinfo.utils.isInTwoPaneMode
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                        onItemClick = { item -> navigateToDetails(item) },
                        onCopyName = { item -> copyName(item) },
                        onCopyDetails = { item -> copyDetails(item) },
                        onShare = { item -> shareItem(item) }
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

    private fun navigateToDetails(item: Any) {
        val activity = activity as? MainActivity ?: return

        if (activity.isInTwoPaneMode()) {
            val existing = activity.supportFragmentManager.findFragmentByTag(activity.getString(R.string.details_fragment_tag)) as? DetailsFragment
            if (existing != null) {
                val isSame = when (item) {
                    is CodecSimpleInfo -> item.codecId == existing.codecId && item.codecName == existing.codecName
                    is DrmSimpleInfo -> item.drmName == existing.drmName && item.drmUuid == existing.drmUuid
                    else -> false
                }
                if (isSame) return
            }
        }

        val detailsFragment = DetailsFragment().also { fragment ->
            fragment.arguments = Bundle().apply {
                if (item is CodecSimpleInfo) {
                    putString("codecId", item.codecId)
                    putString("codecName", item.codecName)
                } else if (item is DrmSimpleInfo) {
                    putString("drmName", item.drmName)
                    putSerializable("drmUuid", item.drmUuid)
                }
            }
        }

        activity.supportFragmentManager.commit {
            setReorderingAllowed(true)
            if (activity.isInTwoPaneMode()) {
                replace(R.id.itemDetailsFragment, detailsFragment,
                    activity.getString(R.string.details_fragment_tag))
            } else {
                replace(R.id.content_fragment, detailsFragment,
                    activity.getString(R.string.details_fragment_tag))
                addToBackStack(null)
            }
        }
        activity.hideSearchView()
    }

    private fun copyName(item: Any) {
        val name = when (item) {
            is CodecSimpleInfo -> item.codecName
            is DrmSimpleInfo -> item.drmName
            else -> return
        }
        requireContext().copyToClipboard(requireContext().getString(R.string.app_name), name, view)
    }

    private fun copyDetails(item: Any) {
        viewLifecycleOwner.lifecycleScope.launch {
            val details = withContext(Dispatchers.IO) {
                when (item) {
                    is CodecSimpleInfo -> getSelectedCodecInfoString(requireContext(), item.codecId, item.codecName)
                    is DrmSimpleInfo -> getSelectedDrmInfoString(requireContext(), item.drmName, item.drmUuid)
                    else -> ""
                }
            }
            requireContext().copyToClipboard(requireContext().getString(R.string.app_name), details, view)
        }
    }

    private fun shareItem(item: Any) {
        viewLifecycleOwner.lifecycleScope.launch {
            val textToShare = withContext(Dispatchers.IO) {
                when (item) {
                    is CodecSimpleInfo -> getSelectedCodecInfoString(requireContext(), item.codecId, item.codecName)
                    is DrmSimpleInfo -> getSelectedDrmInfoString(requireContext(), item.drmName, item.drmUuid)
                    else -> ""
                }
            }
            val title = when (item) {
                is CodecSimpleInfo -> "${getString(R.string.codec_details)}: ${item.codecName}"
                is DrmSimpleInfo -> "${getString(R.string.drm_details)}: ${item.drmName}"
                else -> ""
            }
            (activity as? MainActivity)?.shareSingleItem(textToShare, title)
        }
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