package com.parseus.codecinfo.ui

import androidx.activity.enableEdgeToEdge
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyEvent.KEYCODE_STEM_1
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.metrics.performance.JankStats
import androidx.tracing.trace
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.input.RemoteInputIntentHelper
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.createJankStats
import com.parseus.codecinfo.utils.disableApiBlacklistOnPie
import com.parseus.codecinfo.utils.getAllInfoString
import com.parseus.codecinfo.utils.getDeviceInfoString
import com.parseus.codecinfo.utils.getItemListString
import com.parseus.codecinfo.utils.getSelectedCodecInfoString
import com.parseus.codecinfo.utils.getSelectedDrmInfoString
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class WearMainActivity : ComponentActivity() {

    private val viewModel: ItemsViewModel by viewModels()
    private val detailsViewModel: DetailsViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()

    private val backstack = mutableStateListOf<Any>(WearNavKey.Home)
    private var jankStats: JankStats? = null

    private val remoteInputLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) {
            val results = RemoteInput.getResultsFromIntent(it.data)
            val query = results?.getCharSequence(EXTRA_QUERY)?.toString()
            if (!query.isNullOrBlank()) {
                val searchKey = WearNavKey.Search(query)
                if (backstack.lastOrNull() != searchKey) {
                    backstack.add(searchKey)
                }
            }
        }
    }

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            viewModel.setAmbientMode(true)
            searchViewModel.setAmbientMode(true)
            detailsViewModel.setAmbientMode(true)
        }

        override fun onExitAmbient() {
            viewModel.setAmbientMode(false)
            searchViewModel.setAmbientMode(false)
            detailsViewModel.setAmbientMode(false)
        }
    }

    private val ambientObserver = AmbientLifecycleObserver(this, ambientCallback)

    override fun onCreate(savedInstanceState: Bundle?): Unit = trace("WearMainActivity.onCreate") {
        installSplashScreen()
        enableEdgeToEdge()
        disableApiBlacklistOnPie()
        super.onCreate(savedInstanceState)

        jankStats = createJankStats(window)

        lifecycle.addObserver(ambientObserver)

        lifecycleScope.launch {
            settingsRepository.isLoaded.first { it }

            setContent {
                CodecInfoTheme {
                    WearApp(
                        backstack = backstack,
                        onVoiceSearchClick = { launchVoiceSearch() },
                        onSettingsClick = { backstack.add(WearNavKey.Settings) },
                        onShareDetails = { codecId, codecName, drmName, drmUuid ->
                            launchShareDetails(codecId, codecName, drmName, drmUuid)
                        },
                        onShareDeviceInfo = { launchShareDeviceInfo() },
                        onShareItemList = { isDrm -> launchShareItemList(isDrm) },
                        onShareAllInfo = { launchShareAllInfo() },
                        searchViewModel = searchViewModel
                    )
                }

                LaunchedEffect(intent) {
                    handleIntent(intent, backstack)
                }
            }
            
            viewModel.loadData(this@WearMainActivity)
            searchViewModel.initData(this@WearMainActivity)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun handleIntent(intent: Intent, backstack: MutableList<Any>) {
        val codecId = intent.getStringExtra("codecId")
        val codecName = intent.getStringExtra("codecName")
        val drmName = intent.getStringExtra("drmName")
        val drmUuid = IntentCompat.getSerializableExtra(intent, "drmUuid", UUID::class.java)
        val query = intent.getStringExtra("query")

        if ((codecId != null && codecName != null) || (drmName != null && drmUuid != null)) {
            val detailsKey = WearNavKey.Details(codecId, codecName, drmName, drmUuid)
            if (backstack.lastOrNull() != detailsKey) {
                backstack.add(detailsKey)
            }

            // Clear intent extras to avoid re-triggering navigation on recomposition/new intent
            intent.removeExtra("codecId")
            intent.removeExtra("codecName")
            intent.removeExtra("drmName")
            intent.removeExtra("drmUuid")
        } else if (!query.isNullOrBlank()) {
            val searchKey = WearNavKey.Search(query)
            if (backstack.lastOrNull() != searchKey) {
                backstack.add(searchKey)
            }
            intent.removeExtra("query")
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KEYCODE_STEM_1 && event.repeatCount == 0) {
            launchVoiceSearch()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun launchVoiceSearch() {
        val remoteInput = RemoteInput.Builder(EXTRA_QUERY)
            .setLabel(getString(R.string.action_search))
            .build()
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
        remoteInputLauncher.launch(intent)
    }

    private fun launchShareDetails(codecId: String?, codecName: String?, drmName: String?, drmUuid: UUID?) {
        lifecycleScope.launch {
            val propertyList = detailsViewModel.propertyList.value
            val (textToShare, title) = withContext(Dispatchers.IO) {
                when {
                    codecId != null && codecName != null -> {
                        getSelectedCodecInfoString(this@WearMainActivity, codecId, codecName, propertyList) to "${getString(R.string.codec_details)}: $codecName"
                    }
                    drmName != null && drmUuid != null -> {
                        getSelectedDrmInfoString(this@WearMainActivity, drmName, drmUuid, propertyList) to "${getString(R.string.drm_details)}: $drmName"
                    }
                    else -> "" to ""
                }
            }
            shareText(textToShare, title)
        }
    }

    private fun launchShareDeviceInfo() {
        lifecycleScope.launch {
            val textToShare = withContext(Dispatchers.IO) { getDeviceInfoString(this@WearMainActivity) }
            shareText(textToShare, getString(R.string.device_info))
        }
    }

    private fun launchShareItemList(isDrm: Boolean) {
        lifecycleScope.launch {
            val textToShare = withContext(Dispatchers.IO) { getItemListString(this@WearMainActivity) }
            val titleResId = if (isDrm) R.string.drm_list else R.string.codec_list
            shareText(textToShare, getString(titleResId))
        }
    }

    private fun launchShareAllInfo() {
        lifecycleScope.launch {
            val textToShare = withContext(Dispatchers.IO) { getAllInfoString(this@WearMainActivity) }
            shareText(textToShare, getString(R.string.codec_drm_all_info))
        }
    }

    private fun shareText(textToShare: String, title: String) {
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

    override fun onResume() {
        super.onResume()
        jankStats?.isTrackingEnabled = true
    }

    override fun onPause() {
        super.onPause()
        jankStats?.isTrackingEnabled = false
    }

    override fun onDestroy() {
        if (isFinishing) {
            clearCodecCaches()
            clearDrmCaches()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_QUERY = "extra_query"
    }

}
