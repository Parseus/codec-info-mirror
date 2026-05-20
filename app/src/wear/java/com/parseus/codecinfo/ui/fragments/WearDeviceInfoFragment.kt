package com.parseus.codecinfo.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ConcatAdapter
import androidx.wear.widget.SwipeDismissFrameLayout
import androidx.wear.widget.WearableLinearLayoutManager
import com.parseus.codecinfo.R
import com.parseus.codecinfo.databinding.WearFragmentDeviceInfoBinding
import com.parseus.codecinfo.ui.adapters.DetailItem
import com.parseus.codecinfo.ui.adapters.WearDetailsAdapter
import com.parseus.codecinfo.ui.adapters.WearShareActionAdapter
import com.parseus.codecinfo.utils.applyRotaryInput
import com.parseus.codecinfo.utils.fastMap
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.getDeviceInfoString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WearDeviceInfoFragment : Fragment() {

    private var _binding: WearFragmentDeviceInfoBinding? = null
    private val binding get() = _binding!!

    private lateinit var shareAdapter: WearShareActionAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = WearFragmentDeviceInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.swipeDismissRoot.addCallback(object : SwipeDismissFrameLayout.Callback() {
            override fun onDismissed(layout: SwipeDismissFrameLayout) {
                parentFragmentManager.popBackStack()
            }
        })

        val deviceInfoCapabilities = getDeviceInfoCapabilities(requireContext())
        val detailItems = deviceInfoCapabilities.fastMap { DetailItem.PropertyItem(it) }.asList()
        val detailsAdapter = WearDetailsAdapter {}
        detailsAdapter.submitList(detailItems)

        shareAdapter = WearShareActionAdapter {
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

        binding.wearableRecyclerView.apply {
            isEdgeItemsCenteringEnabled = true
            layoutManager = WearableLinearLayoutManager(requireContext())
            adapter = ConcatAdapter(detailsAdapter, shareAdapter)
            applyRotaryInput()
            requestFocus()
        }
        detailsAdapter.submitList(detailItems)
    }

    override fun onResume() {
        super.onResume()
        binding.wearableRecyclerView.requestFocus()
    }

    override fun onDestroyView() {
        binding.wearableRecyclerView.adapter = null
        _binding = null
        super.onDestroyView()
    }
}