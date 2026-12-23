package com.parseus.codecinfo.ui

import android.app.RemoteInput
import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyEvent.KEYCODE_STEM_1
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.tracing.trace
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.utils.WearApiVersionHelper
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ExportAction
import com.parseus.codecinfo.data.ExportRequest
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.ui.widgets.updateWearSurfacesOnSettingsChange
import com.parseus.codecinfo.utils.buildExportPayload
import com.parseus.codecinfo.utils.buildShareIntent
import com.parseus.codecinfo.utils.launchShareChooser
import com.parseus.codecinfo.utils.sendExportToPhone
import com.parseus.codecinfo.viewmodels.DetailsKey
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import java.util.UUID
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WearMainActivity : BaseCodecInfoActivity() {

    private val viewModel: ItemsViewModel by viewModels()
    private val searchViewModel: SearchViewModel by viewModels()

    @Volatile private var isSettingsLoaded = false

    // Filled in onCreate, either from the saved state or with the home destination.
    private val backstack = mutableStateListOf<WearNavKey>()

    private val remoteInputLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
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

    // rememberAmbientModeManager() requires Wear SDK's AmbientManager (Wear OS 4+ / API 33.1+).
    private val isAmbientModeSupported: Boolean by lazy {
        try {
            if (WearApiVersionHelper.isApiVersionAtLeast(WearApiVersionHelper.WEAR_TIRAMISU_1)) {
                Class.forName("com.google.wear.services.ambient.AmbientManager", false, classLoader)
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?): Unit =
        trace("WearMainActivity.onCreate") {
            val splashScreen = installSplashScreen()
            WindowCompat.enableEdgeToEdge(window)
            super.onCreate(savedInstanceState)

            splashScreen.setKeepOnScreenCondition { !isSettingsLoaded }

            lifecycleScope.launch {
                settingsRepository.isLoaded.first { it }
                isSettingsLoaded = true
            }
            lifecycleScope.launch { updateWearSurfacesOnSettingsChange(applicationContext) }

            val savedBackstack = savedInstanceState?.let {
                BundleCompat.getParcelableArrayList(it, KEY_BACKSTACK, WearNavKey::class.java)
            }
            if (savedBackstack.isNullOrEmpty()) {
                backstack.add(WearNavKey.Home)
            } else {
                backstack.addAll(savedBackstack)
            }

            // On recreation the system redelivers the original intent, which has already been
            // handled.
            if (savedInstanceState == null) {
                handleIntent(intent, backstack)
            }

            setContent {
                val ambientModeManager =
                    if (isAmbientModeSupported) {
                        val manager = rememberAmbientModeManager()
                        LaunchedEffect(manager) {
                            snapshotFlow { manager.currentAmbientMode is AmbientMode.Ambient }
                                .distinctUntilChanged()
                                .collect { isAmbient ->
                                    viewModel.setAmbientMode(isAmbient)
                                    searchViewModel.setAmbientMode(isAmbient)
                                }
                        }
                        manager
                    } else {
                        null
                    }

                CompositionLocalProvider(LocalAmbientModeManager provides ambientModeManager) {
                    CodecInfoTheme {
                        WearApp(
                            backstack = backstack,
                            onVoiceSearchClick = { launchVoiceSearch() },
                            onSettingsClick = { backstack.add(WearNavKey.Settings) },
                            onExportRequest = { request -> executeWearExport(request) },
                            searchViewModel = searchViewModel,
                        )
                    }
                }
            }

            viewModel.loadData(this)
        }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent, backstack)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(KEY_BACKSTACK, ArrayList(backstack))
    }

    private fun handleIntent(intent: Intent, backstack: MutableList<WearNavKey>) {
        if (intent.action == Intent.ACTION_APPLICATION_PREFERENCES) {
            if (backstack.lastOrNull() != WearNavKey.Settings) {
                backstack.add(WearNavKey.Settings)
            }
            intent.action = null
            return
        }

        val codecId = intent.getStringExtra("codecId")
        val codecName = intent.getStringExtra("codecName")
        val drmName = intent.getStringExtra("drmName")
        val drmUuid = IntentCompat.getSerializableExtra(intent, "drmUuid", UUID::class.java)
        val query = intent.getStringExtra(SearchManager.QUERY)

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
            // The key may already be on top with a different query picked from the history.
            searchViewModel.setSearchQuery(query)
            searchViewModel.addToHistory(this, query)
            val searchKey = WearNavKey.Search(query)
            if (backstack.lastOrNull() != searchKey) {
                backstack.add(searchKey)
            }
            intent.removeExtra(SearchManager.QUERY)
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
        val remoteInput =
            RemoteInput.Builder(EXTRA_QUERY).setLabel(getString(R.string.action_search)).build()
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
        remoteInputLauncher.launch(intent)
    }

    private fun executeWearExport(request: ExportRequest) {
        lifecycleScope.launch {
            val cachedProperties =
                when (val scope = request.scope) {
                    is ExportScope.CodecDetails ->
                        DetailsViewModel.getCachedDetails(
                                this@WearMainActivity,
                                DetailsKey(scope.codecId, scope.codecName, null, null),
                            )
                            ?.first
                    is ExportScope.DrmDetails ->
                        DetailsViewModel.getCachedDetails(
                                this@WearMainActivity,
                                DetailsKey(null, null, scope.drmName, scope.drmUuid),
                            )
                            ?.first
                    else -> null
                }
            val payload =
                buildExportPayload(
                    this@WearMainActivity,
                    request.scope,
                    request.format,
                    cachedProperties,
                )
            when (request.action) {
                ExportAction.SendToPhone -> {
                    val sent = sendExportToPhone(payload)
                    val messageRes =
                        if (sent) R.string.wear_export_sent_to_phone
                        else R.string.wear_export_send_failed
                    Toast.makeText(this@WearMainActivity, messageRes, Toast.LENGTH_SHORT).show()
                }
                ExportAction.Share -> {
                    val shareIntent = buildShareIntent(this@WearMainActivity, payload)
                    if (!launchShareChooser(shareIntent)) {
                        Toast.makeText(
                                this@WearMainActivity,
                                R.string.no_apps_for_action,
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                }
                ExportAction.SaveToFile,
                ExportAction.Print -> Unit
            }
        }
    }

    companion object {
        const val EXTRA_QUERY = "extra_query"
        private const val KEY_BACKSTACK = "backstack"
    }
}
