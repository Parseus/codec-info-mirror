package com.parseus.codecinfo.utils

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commit
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.fragments.DetailsFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun navigateToDetails(activity: FragmentActivity, item: Any) {
    if (activity.isInTwoPaneMode()) {
        val existing = activity.supportFragmentManager.findFragmentByTag(
            activity.getString(R.string.details_fragment_tag)) as? DetailsFragment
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
}

fun copyName(context: Context, item: Any, anchorView: View? = null) {
    val name = when (item) {
        is CodecSimpleInfo -> item.codecName
        is DrmSimpleInfo -> item.drmName
        else -> return
    }
    context.copyToClipboard(context.getString(R.string.app_name), name, anchorView)
}

fun copyDetails(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    item: Any,
    anchorView: View? = null
) {
    lifecycleOwner.lifecycleScope.launch {
        val details = withContext(Dispatchers.IO) {
            when (item) {
                is CodecSimpleInfo -> getSelectedCodecInfoString(context, item.codecId, item.codecName)
                is DrmSimpleInfo -> getSelectedDrmInfoString(context, item.drmName, item.drmUuid)
                else -> ""
            }
        }
        context.copyToClipboard(context.getString(R.string.app_name), details, anchorView)
    }
}

fun shareItem(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    item: Any,
    onShare: (text: String, title: String) -> Unit
) {
    lifecycleOwner.lifecycleScope.launch {
        val textToShare = withContext(Dispatchers.IO) {
            when (item) {
                is CodecSimpleInfo -> getSelectedCodecInfoString(context, item.codecId, item.codecName)
                is DrmSimpleInfo -> getSelectedDrmInfoString(context, item.drmName, item.drmUuid)
                else -> ""
            }
        }
        val title = when (item) {
            is CodecSimpleInfo -> "${context.getString(R.string.codec_details)}: ${item.codecName}"
            is DrmSimpleInfo -> "${context.getString(R.string.drm_details)}: ${item.drmName}"
            else -> ""
        }
        onShare(textToShare, title)
    }
}