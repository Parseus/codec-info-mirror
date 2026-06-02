package com.parseus.codecinfo.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.getSelectedCodecInfoString
import com.parseus.codecinfo.utils.getSelectedDrmInfoString
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class TvCodecDetailsActivity : BaseTvActivity() {

    private val viewModel: DetailsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val codecId = intent.getStringExtra("codecId")
        val codecName = intent.getStringExtra("codecName")
        val drmName = intent.getStringExtra("drmName")
        val drmUuid = IntentCompat.getSerializableExtra(intent, "drmUuid", UUID::class.java)

        viewModel.loadDetails(this, codecId, codecName, drmName, drmUuid)

        setContent {
            CodecInfoTheme {
                val propertyList by viewModel.propertyList.collectAsStateWithLifecycle()
                val knownProblems by viewModel.knownProblems.collectAsStateWithLifecycle()
                val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

                DetailsScreen(
                    itemName = (codecName ?: drmName) ?: "",
                    propertyList = propertyList,
                    knownProblems = knownProblems,
                    isLoading = isLoading,
                    onCopyValue = { property ->
                        copyToClipboard(getString(R.string.app_name), property.value)
                    },
                    onCopyFull = { property ->
                        copyToClipboard(getString(R.string.app_name), property.toString())
                    },
                    onShare = {
                        lifecycleScope.launch {
                            val (textToShare, title) = withContext(Dispatchers.IO) {
                                when {
                                    codecId != null && codecName != null -> {
                                        getSelectedCodecInfoString(this@TvCodecDetailsActivity, codecId, codecName, propertyList) to
                                                "${getString(R.string.codec_details)}: $codecName"
                                    }
                                    drmName != null && drmUuid != null -> {
                                        getSelectedDrmInfoString(this@TvCodecDetailsActivity, drmName, drmUuid, propertyList) to
                                                "${getString(R.string.drm_details)}: $drmName"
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
                )
            }
        }
    }
}