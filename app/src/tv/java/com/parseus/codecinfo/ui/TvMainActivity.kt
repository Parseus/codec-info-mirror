package com.parseus.codecinfo.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.remember
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.settings.SettingsContract
import com.parseus.codecinfo.ui.settings.TvSettingsActivity
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.getSelectedCodecInfoString
import com.parseus.codecinfo.utils.getSelectedDrmInfoString
import com.parseus.codecinfo.utils.initializeAppRating
import com.parseus.codecinfo.utils.launchStoreIntent
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvMainActivity : BaseTvActivity() {

    private val settingsLauncher = registerForActivityResult(SettingsContract()) { result ->
        if (result.shouldReloadLists()) {
            viewModel.refreshData(this)
        }
    }

    private val viewModel: ItemsViewModel by viewModels()
    private val thirdPartyViewModel: ThirdPartyViewModel by viewModels {
        viewModelFactory {
            initializer {
                ThirdPartyViewModel(settingsRepository, createSavedStateHandle())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val onRateClick = remember(this) {{ launchStoreIntent(this) }}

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
                        val text = if (item is CodecSimpleInfo) item.codecName else (item as DrmSimpleInfo).drmName
                        copyToClipboard(getString(R.string.app_name), text)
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
                            copyToClipboard(getString(R.string.app_name), textToCopy)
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
                    onSettingsClick = { settingsLauncher.launch(null) },
                    onDeviceInfoClick = { startActivity(Intent(this, TvDeviceInfoActivity::class.java)) },
                    onDeviceIssuesClick = { startActivity(Intent(this, TvDeviceIssuesActivity::class.java)) },
                    onAboutClick = { startActivity(Intent(this, TvAboutActivity::class.java)) },
                    onSearchClick = { startActivity(Intent(this, TvSearchActivity::class.java)) },
                    onKeyboardShortcutsClick = { startActivity(Intent(this, TvKeyboardShortcutsActivity::class.java)) },
                    onShareClick = { startActivity(Intent(this, TvShareActivity::class.java)) }
                )
            }

            RateDialog(onRateClick = onRateClick)
        }

        initializeAppRating(this, thirdPartyViewModel)
    }

    override fun onDestroy() {
        if (isFinishing) {
            clearCodecCaches()
            clearDrmCaches()
        }
        super.onDestroy()
    }
}
