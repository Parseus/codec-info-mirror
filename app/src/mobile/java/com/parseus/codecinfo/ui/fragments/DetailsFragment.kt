package com.parseus.codecinfo.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.net.toUri
import androidx.core.os.BundleCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.tracing.trace
import androidx.transition.Transition
import androidx.transition.TransitionManager
import com.google.android.material.transition.MaterialSharedAxis
import com.kieronquinn.monetcompat.app.MonetFragment
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoCached
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.drm.isDetailedDrmInfoCached
import com.parseus.codecinfo.data.knownproblems.KNOWN_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.ui.DetailsScreen
import com.parseus.codecinfo.ui.MainActivity
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.isInTwoPaneMode
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class DetailsFragment : MonetFragment() {

    private var propertyList by mutableStateOf<ObjectList<DetailsProperty>>(emptyObjectList())
    private var knownProblems by mutableStateOf<ObjectList<KnownProblem>>(emptyObjectList())
    private var isLoading by mutableStateOf(false)

    private val externalLinksViewModel: ExternalLinksViewModel by activityViewModels()

    var codecId: String? = null
    var codecName: String? = null

    var drmName: String? = null
    var drmUuid: UUID? = null

    private var isFullyDrawnReporterAdded = false

    private val viewModel: ItemsViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        super.onCreateView(inflater, container, savedInstanceState)

        if (!requireContext().isInTwoPaneMode()) {
            enterTransition = MaterialSharedAxis(MaterialSharedAxis.Z, true)
            returnTransition = MaterialSharedAxis(MaterialSharedAxis.Z, false).apply {
                addListener(object : Transition.TransitionListener {
                    override fun onTransitionStart(transition: Transition) {
                        (activity as? MainActivity)?.updateUIState(forceHideDetails = true)
                    }

                    override fun onTransitionCancel(transition: Transition) {
                        (activity as? MainActivity)?.updateUIState(forceHideDetails = false)
                    }

                    override fun onTransitionEnd(transition: Transition) {
                        (activity as? MainActivity)?.updateUIState(forceHideDetails = false)
                    }

                    override fun onTransitionPause(transition: Transition) {}
                    override fun onTransitionResume(transition: Transition) {}
                })
            }
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CodecInfoTheme {
                    DetailsScreen(
                        itemName = codecName ?: drmName ?: "",
                        propertyList = propertyList,
                        knownProblems = knownProblems,
                        isLoading = isLoading
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        removeFullyDrawnReporter()

        val container = (view?.parent as? ViewGroup)
            ?: activity?.findViewById(R.id.content_fragment)
        container?.let { TransitionManager.endTransitions(it) }
        view?.let {
            (exitTransition as? Transition)?.removeTarget(it)
            (reenterTransition as? Transition)?.removeTarget(it)
        }

        super.onDestroyView()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        addFullyDrawnReporter()

        val bundle = savedInstanceState ?: arguments
        bundle?.let {
            codecId = it.getString("codecId")
            codecName = it.getString("codecName")
            drmName = it.getString("drmName")
            drmUuid = BundleCompat.getSerializable(it, "drmUuid", UUID::class.java)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.refreshDetailsTrigger.collect { loadDetails() }
                }
                loadDetails()
            }
        }
    }

    private suspend fun loadDetails() = trace("DetailsFragment.loadDetails") {
        isLoading = true

        propertyList = if (codecId != null && codecName != null && isDetailedCodecInfoCached(codecId!!, codecName!!)) {
            getDetailedCodecInfo(requireContext(), codecId!!, codecName!!)
        } else if (drmName != null && drmUuid != null && isDetailedDrmInfoCached(drmUuid!!)) {
            getDetailedDrmInfo(requireContext(), drmUuid!!, DrmVendor.getFromUuid(drmUuid!!))
        } else {
            withContext(Dispatchers.IO) {
                when {
                    codecId != null && codecName != null ->
                        getDetailedCodecInfo(requireContext(), codecId!!, codecName!!)

                    drmName != null && drmUuid != null ->
                        getDetailedDrmInfo(requireContext(), drmUuid!!, DrmVendor.getFromUuid(drmUuid!!))

                    else -> emptyObjectList()
                }
            }
        }

        if (codecName != null) {
            loadDatabases(requireContext())
        }
        knownProblems = if (codecName != null && KNOWN_PROBLEMS_DB.isNotEmpty()) {
            KNOWN_PROBLEMS_DB.fastFilter {
                it.isAffected(requireContext(), codecName!!)
            }
        } else {
            emptyObjectList()
        }
        knownProblems.forEach { problem ->
            problem.urls.forEach {
                externalLinksViewModel.prefetchExternalLink.value = it.toUri()
            }
        }

        isLoading = false
        removeFullyDrawnReporter()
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("codecId", codecId)
        outState.putString("codecName", codecName)
        outState.putString("drmName", drmName)
        outState.putSerializable("drmUuid", drmUuid)
    }

}