package com.parseus.codecinfo.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.collection.emptyObjectList
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.WearDetailsScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.getDeviceInfoString
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WearDeviceInfoFragment : Fragment() {

    private val itemsViewModel: ItemsViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent {
                val context = LocalContext.current
                val isAmbientMode by itemsViewModel.isAmbientMode.collectAsStateWithLifecycle()

                val properties by produceState(initialValue = emptyObjectList()) {
                    value = withContext(Dispatchers.IO) { getDeviceInfoCapabilities(context) }
                }
                val isLoading = properties.isEmpty()

                CodecInfoTheme {
                    WearDetailsScreen(
                        itemName = stringResource(R.string.device_info),
                        propertyList = properties,
                        knownProblems = emptyObjectList(),
                        isLoading = isLoading,
                        isAmbientMode = isAmbientMode,
                        onShareClick = { shareDeviceInfo() },
                        onDismiss = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }

    private fun shareDeviceInfo() {
        viewLifecycleOwner.lifecycleScope.launch {
            val textToShare = withContext(Dispatchers.IO) {
                getDeviceInfoString(requireContext())
            }
            val shareIntent = Intent.createChooser(Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, textToShare)
                putExtra(Intent.EXTRA_TITLE, getString(R.string.device_info))
            }, null)
            startActivity(shareIntent)
        }
    }
}
