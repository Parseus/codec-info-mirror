package com.parseus.codecinfo.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.collection.objectListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.ui.WearShareScreen
import com.parseus.codecinfo.ui.adapters.MoreAction
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.getAllInfoString
import com.parseus.codecinfo.utils.getItemListString
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WearShareFragment : Fragment() {

    private val itemsViewModel: ItemsViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent {
                val isAmbientMode by itemsViewModel.isAmbientMode.collectAsStateWithLifecycle()
                val infoType = InfoType.currentInfoType
                val titleResId = if (infoType == InfoType.DRM) R.string.drm_list else R.string.codec_list

                val actions = remember(titleResId) {
                    objectListOf(
                        MoreAction(ID_SHARE_ITEM_LIST, titleResId, R.drawable.ic_share),
                        MoreAction(ID_SHARE_ALL_INFO, R.string.codec_drm_all_info, R.drawable.ic_share)
                    )
                }

                CodecInfoTheme {
                    WearShareScreen(
                        actions = actions,
                        isAmbientMode = isAmbientMode,
                        onActionClick = { action -> launchShareIntent(action.id) },
                        onDismiss = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }

    private fun launchShareIntent(actionId: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            val isDrm = InfoType.currentInfoType == InfoType.DRM
            val (textToShare, titleResId) = withContext(Dispatchers.IO) {
                when (actionId) {
                    ID_SHARE_ITEM_LIST -> getItemListString(
                        requireContext()) to
                            (if (isDrm) R.string.drm_list else R.string.codec_list)
                    ID_SHARE_ALL_INFO -> getAllInfoString(requireContext()) to R.string.codec_drm_all_info
                    else -> "" to 0
                }
            }
            if (titleResId == 0) return@launch

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, textToShare)
                putExtra(Intent.EXTRA_TITLE, getString(titleResId))
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
        }
    }

    companion object {
        private const val ID_SHARE_ITEM_LIST = 1
        private const val ID_SHARE_ALL_INFO = 2
    }

}
