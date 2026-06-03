package com.parseus.codecinfo.ui

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.ToastCompat
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.getSelectedCodecInfoString
import com.parseus.codecinfo.utils.getSelectedDrmInfoString
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvSearchActivity : BaseTvActivity() {

    private val viewModel: SearchViewModel by viewModels()

    private lateinit var voiceSearchLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        voiceSearchLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val queries = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                if (!queries.isNullOrEmpty()) {
                    viewModel.setSearchQuery(queries[0])
                }
            }
        }

        val initialQuery = intent.getStringExtra("query")

        setContent {
            CodecInfoTheme {
                TvSearchScreen(
                    viewModel = viewModel,
                    initialQuery = initialQuery,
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
                                    getSelectedCodecInfoString(this@TvSearchActivity, item.codecId, item.codecName)
                                } else {
                                    val drmItem = item as DrmSimpleInfo
                                    getSelectedDrmInfoString(this@TvSearchActivity, drmItem.drmName, drmItem.drmUuid)
                                }
                            }
                            copyToClipboard(getString(R.string.app_name), textToCopy)
                        }
                    },
                    onShare = { item ->
                        lifecycleScope.launch {
                            val (textToShare, title) = withContext(Dispatchers.IO) {
                                if (item is CodecSimpleInfo) {
                                    getSelectedCodecInfoString(this@TvSearchActivity, item.codecId, item.codecName) to
                                            "${getString(R.string.codec_details)}: ${item.codecName}"
                                } else {
                                    val drmItem = item as DrmSimpleInfo
                                    getSelectedDrmInfoString(this@TvSearchActivity, drmItem.drmName, drmItem.drmUuid) to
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
                    onVoiceSearchClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
                        }
                        try {
                            voiceSearchLauncher.launch(intent)
                        } catch (_: Exception) {
                            ToastCompat.makeText(
                                this,
                                getString(R.string.no_apps_for_action),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
            }
        }
    }
}