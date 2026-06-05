package com.parseus.codecinfo.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.WearItemScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.ItemsViewModel

class WearItemFragment : Fragment() {

    private lateinit var infoType: InfoType
    private val viewModel: ItemsViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        infoType = InfoType.fromInt(requireArguments().getInt(INFO_TYPE))

        return ComposeView(requireContext()).apply {
            setContent {
                CodecInfoTheme {
                    WearItemScreen(
                        infoType = infoType,
                        viewModel = viewModel,
                        onItemClick = { item ->
                            navigateToDetails(item)
                        }
                    )
                }
            }
        }
    }

    private fun navigateToDetails(item: Any) {
        parentFragmentManager.commit {
            val detailsFragment = DetailsFragment().apply {
                arguments = Bundle().apply {
                    if (item is CodecSimpleInfo) {
                        putString("codecId", item.codecId)
                        putString("codecName", item.codecName)
                    } else if (item is DrmSimpleInfo) {
                        putString("drmName", item.drmName)
                        putSerializable("drmUuid", item.drmUuid)
                    }
                }
            }
            replace(android.R.id.content, detailsFragment)
            addToBackStack(null)
        }
    }

    companion object {
        private const val INFO_TYPE = "infoType"

        fun newInstance(infoType: InfoType) = WearItemFragment().apply {
            arguments = Bundle().apply { putInt(INFO_TYPE, infoType.tabPosition) }
        }
    }
}
