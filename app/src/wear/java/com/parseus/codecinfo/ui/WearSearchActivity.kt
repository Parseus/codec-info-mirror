package com.parseus.codecinfo.ui

import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.input.RemoteInputIntentHelper
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.viewmodels.SearchViewModel

class WearSearchActivity : ComponentActivity() {

    private val viewModel: SearchViewModel by viewModels()

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            viewModel.setAmbientMode(true)
        }

        override fun onExitAmbient() {
            viewModel.setAmbientMode(false)
        }
    }
    private val ambientObserver = AmbientLifecycleObserver(this, ambientCallback)

    private val remoteInputLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val results = RemoteInput.getResultsFromIntent(result.data)
            val query = results?.getCharSequence(EXTRA_QUERY)?.toString()
            if (!query.isNullOrBlank()) {
                viewModel.setSearchQuery(query)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(ambientObserver)

        setContent {
            CodecInfoTheme {
                AppScaffold {
                    SwipeToDismissBox(onDismissed = { finish() }) { isBackground ->
                        if (!isBackground) {
                            WearSearchScreen(
                                viewModel = viewModel,
                                onSearchClick = { launchRemoteInput() },
                                onItemClick = { item ->
                                    navigateToDetails(item)
                                }
                            )
                        }
                    }
                }
            }
        }

        viewModel.initData(this)

        val queryFromIntent = intent.getStringExtra("query")
        if (!queryFromIntent.isNullOrBlank()) {
            viewModel.setSearchQuery(queryFromIntent)
        } else if (intent.action == Intent.ACTION_MAIN) {
            launchRemoteInput()
        }
    }

    private fun navigateToDetails(item: Any) {
        val intent = Intent(this, WearMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            if (item is CodecSimpleInfo) {
                putExtra("codecId", item.codecId)
                putExtra("codecName", item.codecName)
            } else if (item is DrmSimpleInfo) {
                putExtra("drmName", item.drmName)
                putExtra("drmUuid", item.drmUuid)
            }
        }
        startActivity(intent)
    }

    private fun launchRemoteInput() {
        val remoteInput = RemoteInput.Builder(EXTRA_QUERY)
            .setLabel(getString(R.string.search_hint))
            .setChoices(HIGH_PRIORITY_SEARCHES)
            .build()
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
        remoteInputLauncher.launch(intent)
    }

    companion object {
        private val HIGH_PRIORITY_SEARCHES = arrayOf("AVC", "HEVC", "AV1", "VP9", "AAC", "MP3", "Clearkey", "Widevine")
        const val EXTRA_QUERY = "extra_query"
    }
}
