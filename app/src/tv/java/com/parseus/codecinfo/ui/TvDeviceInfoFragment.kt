package com.parseus.codecinfo.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.databinding.TvDeviceInfoLayoutBinding
import com.parseus.codecinfo.ui.adapters.DetailItem
import com.parseus.codecinfo.ui.adapters.DetailsAdapter
import com.parseus.codecinfo.utils.fastMap
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.getDeviceInfoString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvDeviceInfoFragment : Fragment() {

    private var _binding: TvDeviceInfoLayoutBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TvDeviceInfoLayoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val deviceInfoCapabilities = getDeviceInfoCapabilities(requireContext())
        val detailItems = deviceInfoCapabilities.fastMap { DetailItem.PropertyItem(it) }.asList()
        binding.deviceIssuesList.root.adapter = DetailsAdapter {}.apply {
            submitList(detailItems)
        }
        binding.share.setOnClickListener {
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

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

}