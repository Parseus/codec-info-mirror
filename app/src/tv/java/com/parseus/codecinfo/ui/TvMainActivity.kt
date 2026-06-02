package com.parseus.codecinfo.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.settings.TvSettingsActivity
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.getSelectedCodecInfoString
import com.parseus.codecinfo.utils.getSelectedDrmInfoString
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvMainActivity : BaseTvActivity() {

    private val viewModel: ItemsViewModel by viewModels()

    private val snackbarHostState = SnackbarHostState()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CodecInfoTheme {
                MainTvScreen(
                    viewModel = viewModel,
                    onItemClick = { item ->
                        val intent = Intent(this, TvCodecDetailsActivity::class.java).apply {
                            if (item is CodecSimpleInfo) {
                                putExtra("codecId", item.codecId)
                                putExtra("codecName", item.codecName)
                            } else if (item is DrmSimpleInfo) {
                                putExtra("drmName", item.drmName)
                                putExtra("drmUuid", item.drmUuid)
                            }
                        }
                        startActivity(intent)
                    },
                    onCopyName = { item ->
                        lifecycleScope.launch {
                            val text = if (item is CodecSimpleInfo) item.codecName else (item as DrmSimpleInfo).drmName
                            copyToClipboard(getString(R.string.app_name), text, snackbarHostState)
                        }
                    },
                    onCopyDetails = { item ->
                        lifecycleScope.launch {
                            val textToCopy = withContext(Dispatchers.IO) {
                                if (item is CodecSimpleInfo) {
                                    getSelectedCodecInfoString(this@TvMainActivity, item.codecId, item.codecName)
                                } else {
                                    val drmItem = item as DrmSimpleInfo
                                    getSelectedDrmInfoString(this@TvMainActivity, drmItem.drmName, drmItem.drmUuid)
                                }
                            }
                            copyToClipboard(getString(R.string.app_name), textToCopy, snackbarHostState)
                        }
                    },
                    onShare = { item ->
                        lifecycleScope.launch {
                            val (textToShare, title) = withContext(Dispatchers.IO) {
                                if (item is CodecSimpleInfo) {
                                    getSelectedCodecInfoString(this@TvMainActivity, item.codecId, item.codecName) to
                                            "${getString(R.string.codec_details)}: ${item.codecName}"
                                } else {
                                    val drmItem = item as DrmSimpleInfo
                                    getSelectedDrmInfoString(this@TvMainActivity, drmItem.drmName, drmItem.drmUuid) to
                                            "${getString(R.string.drm_details)}: ${drmItem.drmName}"
                                }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, textToShare)
                                putExtra(Intent.EXTRA_TITLE, title)
                            }
                            startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
                        }
                    },
                    onSettingsClick = { startActivity(Intent(this, TvSettingsActivity::class.java)) },
                    onDeviceInfoClick = { startActivity(Intent(this, TvDeviceInfoActivity::class.java)) },
                    onDeviceIssuesClick = { startActivity(Intent(this, TvDeviceIssuesActivity::class.java)) },
                    onAboutClick = { startActivity(Intent(this, TvAboutActivity::class.java)) },
                    onSearchClick = { startActivity(Intent(this, TvSearchActivity::class.java)) },
                    onKeyboardShortcutsClick = { startActivity(Intent(this, TvKeyboardShortcutsActivity::class.java)) },
                    onShareClick = { startActivity(Intent(this, TvShareActivity::class.java)) }
                )
            }
        }
    }
}
