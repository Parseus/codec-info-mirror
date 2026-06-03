package com.parseus.codecinfo.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.copyToClipboard
import com.parseus.codecinfo.utils.getDeviceInfoCapabilities
import com.parseus.codecinfo.utils.getDeviceInfoString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvDeviceInfoActivity : BaseTvActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CodecInfoTheme {
                TvDeviceInfoScreen(
                    properties = getDeviceInfoCapabilities(this),
                    onCopyValue = { copyToClipboard(it.name, it.value) },
                    onCopyFull = { copyToClipboard(it.name, it.toString()) },
                    onShareClick = { shareDeviceInfo() }
                )
            }
        }
    }

    private fun shareDeviceInfo() {
        lifecycleScope.launch {
            val textToShare = withContext(Dispatchers.IO) { getDeviceInfoString(this@TvDeviceInfoActivity) }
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