package com.parseus.codecinfo.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.os.BundleCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.WearDetailsScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.getSelectedCodecInfoString
import com.parseus.codecinfo.utils.getSelectedDrmInfoString
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class DetailsFragment : Fragment() {

    private var codecId: String? = null
    private var codecName: String? = null
    private var drmName: String? = null
    private var drmUuid: UUID? = null

    private val itemsViewModel: ItemsViewModel by activityViewModels()
    private val detailsViewModel: DetailsViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val bundle = savedInstanceState ?: arguments
        bundle?.let {
            codecId = it.getString("codecId")
            codecName = it.getString("codecName")
            drmName = it.getString("drmName")
            drmUuid = BundleCompat.getSerializable(it, "drmUuid", UUID::class.java)
        }

        return ComposeView(requireContext()).apply {
            setContent {
                val propertyList by detailsViewModel.propertyList.collectAsStateWithLifecycle()
                val knownProblems by detailsViewModel.knownProblems.collectAsStateWithLifecycle()
                val isLoading by detailsViewModel.isLoading.collectAsStateWithLifecycle()
                val isAmbientMode by itemsViewModel.isAmbientMode.collectAsStateWithLifecycle()

                CodecInfoTheme {
                    WearDetailsScreen(
                        itemName = (codecName ?: drmName) ?: "",
                        propertyList = propertyList,
                        knownProblems = knownProblems,
                        isLoading = isLoading,
                        isAmbientMode = isAmbientMode,
                        onShareClick = { shareCurrentDetails() },
                        onDismiss = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    itemsViewModel.refreshDetailsTrigger.collect {
                        detailsViewModel.loadDetails(requireContext(), codecId, codecName, drmName, drmUuid)
                    }
                }

                detailsViewModel.loadDetails(requireContext(), codecId, codecName, drmName, drmUuid)
            }
        }
    }

    fun shareCurrentDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            val propertyList = detailsViewModel.propertyList.value
            val (textToShare, title) = withContext(Dispatchers.IO) {
                when {
                    codecId != null && codecName != null -> {
                        getSelectedCodecInfoString(requireContext(), codecId!!, codecName!!, propertyList) to "${getString(R.string.codec_details)}: $codecName"
                    }
                    drmName != null && drmUuid != null -> {
                        getSelectedDrmInfoString(requireContext(), drmName!!, drmUuid!!, propertyList) to "${getString(R.string.drm_details)}: $drmName"
                    }
                    else -> "" to ""
                }
            }
            if (textToShare.isNotEmpty()) {
                val shareIntent = Intent.createChooser(Intent().apply {
                    action = Intent.ACTION_SEND
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, textToShare)
                    putExtra(Intent.EXTRA_TITLE, title)
                }, null)
                startActivity(shareIntent)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("codecId", codecId)
        outState.putString("codecName", codecName)
        outState.putString("drmName", drmName)
        outState.putSerializable("drmUuid", drmUuid)
    }
}
