package com.parseus.codecinfo.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.parseus.codecinfo.ui.MainScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.copyDetails
import com.parseus.codecinfo.utils.copyName
import com.parseus.codecinfo.utils.navigateToDetails
import com.parseus.codecinfo.utils.shareItem
import com.parseus.codecinfo.viewmodels.ItemsViewModel

class MainFragment : Fragment() {

    private val viewModel: ItemsViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CodecInfoTheme {
                    MainScreen(
                        viewModel = viewModel,
                        onItemClick = { item -> navigateToDetails(requireActivity(), item) },
                        onCopyName = { item -> copyName(requireContext(), item, this) },
                        onCopyDetails = { item -> copyDetails(requireContext(), viewLifecycleOwner, item, this) },
                        onShare = { item ->
                            shareItem(requireContext(), viewLifecycleOwner, item) { text, title ->
                                (activity as? com.parseus.codecinfo.ui.MainActivity)?.shareSingleItem(text, title)
                            }
                        }
                    )
                }
            }
        }
    }

    fun selectTab(position: Int) {
        viewModel.selectTab(position)
    }
}