package com.parseus.codecinfo.ui

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.service.chooser.ChooserAction
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityOptionsCompat
import androidx.core.app.SharedElementCallback
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat.Type.systemBars
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.tracing.trace
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kieronquinn.monetcompat.app.MonetCompatActivity
import com.kieronquinn.monetcompat.core.MonetCompat
import com.kieronquinn.monetcompat.extensions.applyMonet
import com.parseus.codecinfo.BuildConfig
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.codecinfo.CodecSimpleInfo
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.drm.DrmSimpleInfo
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.externalLinks.ExternalLinksViewModel
import com.parseus.codecinfo.ui.fragments.DeviceInfoDialogFragment
import com.parseus.codecinfo.ui.fragments.DeviceIssuesDialogFragment
import com.parseus.codecinfo.ui.settings.DarkTheme
import com.parseus.codecinfo.ui.settings.SettingsContract
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.*
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel
import com.parseus.codecinfo.viewmodels.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : MonetCompatActivity() {

    @Suppress("UNCHECKED_CAST")
    private val thirdPartyViewModel: ThirdPartyViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ThirdPartyViewModel(settingsRepository) as T
        }
    }
    private val searchViewModel: SearchViewModel by viewModels()
    private val itemsViewModel: ItemsViewModel by viewModels()
    private val externalLinksViewModel: ExternalLinksViewModel by viewModels()
    private lateinit var externalLinksHelper: ExternalLinksHelper
    private val snackbarHostState = SnackbarHostState()

    private val useImmersiveMode: Boolean
        get() = settingsRepository.getSettingsSync().immersiveMode

    private val settingsContract = registerForActivityResult(SettingsContract()) { result ->
        if (result.dynamicThemeChanged || result.immersiveChanged) {
            ActivityCompat.recreate(this)
        } else {
            if (result.shouldReloadLists() || result.saveDetailsToLogcatChanged) {
                itemsViewModel.refreshData(this)
            }
        }
    }

    private val voiceSearchContract = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val queries = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!queries.isNullOrEmpty()) {
                val query = queries[0]
                searchViewModel.setSearchQuery(query)
            }
        }
    }

    override val recreateMode: Boolean
        get() = !isNativeMonetAvailable()
    override val updateOnCreate: Boolean
        get() = !isNativeMonetAvailable()

    private var currentDetailItem: Any? = null

    init {
        createInAppUpdateResultLauncher(this, snackbarHostState)
    }

    override fun onCreate(savedInstanceState: Bundle?) = trace("MainActivity.onCreate") {
        val splashScreen = installSplashScreen()

        disableApiBlacklistOnPie()

        if (Build.VERSION.SDK_INT < 34) {
            window.apply {
                reenterTransition = null
                exitTransition = null
                allowEnterTransitionOverlap = true
                allowReturnTransitionOverlap = true
            }
        }

        WindowCompat.enableEdgeToEdge(window)

        super.onCreate(savedInstanceState)

        var isSettingsLoaded = false
        splashScreen.setKeepOnScreenCondition { !isSettingsLoaded }

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.CREATED) {
                settingsRepository.isLoaded.first { it }
                isSettingsLoaded = true

                val settings = settingsRepository.getSettingsSync()
                val darkTheme = settings.darkTheme
                AppCompatDelegate.setDefaultNightMode(DarkTheme.getAppCompatValue(darkTheme))

                if (!isNativeMonetAvailable()) {
                    MonetCompat.wallpaperSource = settings.dynamicThemeWallpaperSource.toInt()
                    MonetCompat.wallpaperColorPicker = {
                        val userPickedColor = settings.selectedColor
                        it?.firstOrNull { color -> color == userPickedColor } ?: it?.firstOrNull()
                    }
                    monet.awaitMonetReady()
                } else {
                    monet.removeMonetColorsChangedListener(this@MainActivity)
                }

                setTheme(R.style.Theme_CodecInfo)
                window.updateStatusBarColor(this@MainActivity)
                window.updateNavigationBarColor(this@MainActivity)

                if (useImmersiveMode) {
                    enableImmersiveMode()
                } else {
                    disableImmersiveMode()
                }
            }
        }

        externalLinksHelper = ExternalLinksHelper(this, lifecycle)
        externalLinksViewModel.prefetchExternalLink.observe(this) {
            if (it != null) {
                externalLinksHelper.prefetchUrl(it)
            }
        }

        setContent {
            CodecInfoTheme {
                val onRateClick = remember(this) { { launchStoreIntent(this) } }

                CodecInfoMainApp(
                    itemsViewModel = itemsViewModel,
                    searchViewModel = searchViewModel,
                    thirdPartyViewModel = thirdPartyViewModel,
                    snackbarHostState = snackbarHostState,
                    onSettingsClick = {
                        val activityOptions = if (Build.VERSION.SDK_INT < 34) {
                            ActivityOptionsCompat.makeSceneTransitionAnimation(this)
                        } else null
                        settingsContract.launch(null, activityOptions)
                    },
                    onDeviceInfoClick = { showDeviceInfoDialog() },
                    onDeviceIssuesClick = { showDeviceIssuesDialog() },
                    onVoiceSearchClick = { launchVoiceSearch() },
                    onShareSingleItem = { text, title -> shareSingleItem(text, title) },
                    onDetailItemChanged = { item -> currentDetailItem = item },
                    onShareDetailed = { launchShare(currentDetailItem) },
                    onCopyCurrentItem = {
                        currentDetailItem?.let {
                            val name = when (val item = currentDetailItem) {
                                is CodecSimpleInfo -> item.codecName
                                is DrmSimpleInfo -> item.drmName
                                else -> window.currentFocus?.tag?.toString()
                            }
                            if (name != null) {
                                copyToClipboard(getString(R.string.app_name), name)
                            }
                        }
                    },
                    onPasteIntoSearch = {
                        val clipboard = getSystemService(ClipboardManager::class.java)
                        val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                        if (!text.isNullOrEmpty()) {
                            searchViewModel.setSearchQuery(text)
                        }
                    }
                )

                RateBottomSheet(
                    viewModel = thirdPartyViewModel,
                    onRateClick = onRateClick
                )
            }
        }

        itemsViewModel.loadData(this)
        searchViewModel.initData(this)

        handleIntent(intent)

        @Suppress("KotlinConstantConditions")
        if (!BuildConfig.DEBUG) {
            initializeAppRating(this, thirdPartyViewModel)
            checkForUpdate(this, thirdPartyViewModel, snackbarHostState, lifecycleScope)
        }
    }

    @RequiresApi(24)
    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int
    ) {
        val group = KeyboardShortcutGroup(getString(R.string.keyboard_shortcuts)).apply {
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_audio_tab), KeyEvent.KEYCODE_1, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_video_tab), KeyEvent.KEYCODE_2, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_drm_tab), KeyEvent.KEYCODE_3, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_search), KeyEvent.KEYCODE_F, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_share), KeyEvent.KEYCODE_S, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_settings), KeyEvent.KEYCODE_COMMA, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_copy), KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_paste), KeyEvent.KEYCODE_V, KeyEvent.META_CTRL_ON))
            addItem(KeyboardShortcutInfo(getString(R.string.keyboard_shortcut_close), KeyEvent.KEYCODE_ESCAPE, 0))
        }
        data.add(group)
    }

    private fun showDeviceIssuesDialog() {
        val deviceIssuesList = DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(this@MainActivity, null) }
        DeviceIssuesDialogFragment.show(supportFragmentManager, deviceIssuesList)
    }

    private fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            voiceSearchContract.launch(intent)
        } catch (_: ActivityNotFoundException) {
            lifecycleScope.launch {
                snackbarHostState.showSnackbar(getString(R.string.no_apps_for_action))
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SEARCH -> intent.getStringExtra(SearchManager.QUERY)?.also { query ->
                searchViewModel.setSearchQuery(query)
            }

            ACTION_SHARE_LIST -> launchShareIntent(0, currentDetailItem)
            ACTION_SHARE_ALL -> launchShareIntent(1, currentDetailItem)
            ACTION_SHARE_DETAILS -> launchShareIntent(2, currentDetailItem)
        }
    }

    override fun onResume() {
        super.onResume()

        @Suppress("KotlinConstantConditions")
        if (!BuildConfig.DEBUG) {
            handleAppUpdateOnResume(this, snackbarHostState, lifecycleScope)
        }
    }

    override fun recreate() {
        super.recreate()
        clearSavedLists()
    }

    private fun clearSavedLists() {
        clearCodecCaches()
        clearDrmCaches()
        TextSizeCache.clear()
    }

    @Suppress("USELESS_CAST")
    override fun onDestroy() {
        if (Build.VERSION.SDK_INT < 34) {
            window.exitTransition = null
            window.reenterTransition = null

            setExitSharedElementCallback(null as? SharedElementCallback)
            setEnterSharedElementCallback(null as? SharedElementCallback)
        }

        if (isFinishing) {
            clearSavedLists()
        }
        cleanInAppUpdateReferences()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            if (useImmersiveMode) {
                enableImmersiveMode()
            } else {
                disableImmersiveMode()
            }
        }
    }

    private fun enableImmersiveMode() {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.hide(systemBars())
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun disableImmersiveMode() {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(systemBars())
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
    }

    private fun showDeviceInfoDialog() {
        val deviceInfoCapabilities = getDeviceInfoCapabilities(this)
        DeviceInfoDialogFragment.show(
            supportFragmentManager,
            deviceInfoCapabilities,
            onShareClick = { launchShareIntent(3, null) }
        )
    }

    private fun launchShare(item: Any?) {
        if (Build.VERSION.SDK_INT >= 34) {
            launchShareIntent(if (item != null) 2 else 0, item)
        } else {
            showShareAlertDialog(item)
        }
    }

    private fun showShareAlertDialog(item: Any?) {
        val isCodecShared = InfoType.currentInfoType != InfoType.DRM
        val options = if (item != null) {
            arrayOf(getString(if (isCodecShared) R.string.codec_list else R.string.drm_list), getString(R.string.codec_drm_all_info), getString(if (isCodecShared) R.string.codec_details_selected else R.string.drm_details_selected))
        } else {
            arrayOf(getString(if (isCodecShared) R.string.codec_list else R.string.drm_list), getString(R.string.codec_drm_all_info))
        }
        val dialogBuilder = MaterialAlertDialogBuilder(this).setTitle(R.string.choose_share)
            .setSingleChoiceItems(options, -1) { dialog, option ->
                launchShareIntent(option, item)
                dialog.dismiss()
            }
        val dialog = dialogBuilder.updateBackgroundColor(dialogBuilder.context).create()
        dialog.show()
        if (isDynamicThemingEnabled(this) && !isNativeMonetAvailable()) dialog.applyMonet()
        dialog.updateColors(dialogBuilder.context)
    }

    private fun launchShareIntent(option: Int, item: Any?) {
        val codecId = (item as? CodecSimpleInfo)?.codecId
        val codecName = (item as? CodecSimpleInfo)?.codecName
        val drmName = (item as? DrmSimpleInfo)?.drmName
        val drmUuid = (item as? DrmSimpleInfo)?.drmUuid
        val isCodecShared = codecId != null && codecName != null
        val isDrmShared = drmName != null && drmUuid != null
        val isCodecTab = InfoType.currentInfoType != InfoType.DRM

        if (option == 2 && !isCodecShared && !isDrmShared) {
            return
        }

        lifecycleScope.launch {
            val textToShare = withContext(Dispatchers.IO) {
                when (option) {
                    0 -> getItemListString(this@MainActivity)
                    1 -> getAllInfoString(this@MainActivity)
                    2 -> if (isCodecShared) {
                        getSelectedCodecInfoString(this@MainActivity, codecId, codecName)
                    } else {
                        getSelectedDrmInfoString(this@MainActivity, drmName!!, drmUuid!!)
                    }
                    3 -> getDeviceInfoString(this@MainActivity)
                    else -> ""
                }
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, textToShare)

                val title = when (option) {
                    0 -> getString(if (isCodecTab) R.string.codec_list else R.string.drm_list)
                    1 -> getString(R.string.codec_drm_all_info)
                    else -> if (isCodecShared) {
                        "${getString(R.string.codec_details)}: $codecName"
                    } else {
                        "${getString(R.string.drm_details)}: $drmName"
                    }
                }

                putExtra(Intent.EXTRA_TITLE, title)

                if (Build.VERSION.SDK_INT >= 29) {
                    storeInfoIconForShare()?.let {
                        clipData = it
                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    }
                }
            }

            val chooserIntent = Intent.createChooser(shareIntent, null)

            if (Build.VERSION.SDK_INT >= 34) {
                val customActions = mutableListOf<ChooserAction>()

                if (option != 0) {
                    val listLabel = getString(if (isCodecTab) R.string.codec_list else R.string.drm_list)
                    customActions.add(createShareAction(this@MainActivity, listLabel, R.drawable.ic_sort, ACTION_SHARE_LIST, 0))
                }
                if (option != 1) {
                    customActions.add(createShareAction(this@MainActivity,
                        getString(R.string.codec_drm_all_info), R.drawable.ic_info, ACTION_SHARE_ALL, 1))
                }
                if (option != 2 && item != null) {
                    val detailLabel = getString(if (isCodecShared) R.string.codec_details_selected else R.string.drm_details_selected)
                    customActions.add(createShareAction(this@MainActivity, detailLabel, R.drawable.ic_hardware, ACTION_SHARE_DETAILS, 2))
                }

                chooserIntent.putExtra(Intent.EXTRA_CHOOSER_CUSTOM_ACTIONS, customActions.toTypedArray())
            }

            startActivity(chooserIntent)
        }
    }

    @RequiresApi(29)
    private suspend fun storeInfoIconForShare(): ClipData? = withContext(Dispatchers.IO) {
        try {
            val iconColor = getPrimaryColor(this@MainActivity)
            val fileName = "info_icon_${Integer.toHexString(iconColor)}.png"
            val iconFile = File(filesDir, fileName)
            if (!iconFile.exists()) {
                val drawable = AppCompatResources.getDrawable(this@MainActivity, R.drawable.ic_info)?.mutate() ?: return@withContext null
                val bitmap = drawable.toBitmap(width = drawable.intrinsicWidth, height = drawable.intrinsicHeight, config = Bitmap.Config.ARGB_8888).apply {
                    val canvas = Canvas(this)
                    drawable.mutate().apply {
                        setBounds(0, 0, canvas.width, canvas.height)
                        setTint(iconColor)
                        draw(canvas)
                    }
                }
                iconFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            val imageUri = FileProvider.getUriForFile(this@MainActivity, "${packageName}.fileprovider", iconFile)
            ClipData.newUri(contentResolver, null, imageUri)
        } catch (_: Exception) { null }
    }

    fun shareSingleItem(textToShare: String, title: String) {
        lifecycleScope.launch {
            val shareIntent = Intent.createChooser(Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, textToShare)
                putExtra(Intent.EXTRA_TITLE, title)
                if (Build.VERSION.SDK_INT >= 29) {
                    storeInfoIconForShare()?.let {
                        clipData = it
                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    }
                }
            }, null)
            startActivity(shareIntent)
        }
    }
}