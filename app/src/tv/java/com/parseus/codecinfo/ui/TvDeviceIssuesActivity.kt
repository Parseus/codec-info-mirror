package com.parseus.codecinfo.ui

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.ui.externalLinks.TvFallbackWebBrowser
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.fastFilter
import com.parseus.codecinfo.utils.openUrlWithFallback

class TvDeviceIssuesActivity : BaseTvActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CodecInfoTheme {
                var fallbackUrl by rememberSaveable { mutableStateOf<Uri?>(null) }

                BackHandler(enabled = fallbackUrl != null) {
                    fallbackUrl = null
                }

                if (fallbackUrl != null) {
                    TvFallbackWebBrowser(
                        url = fallbackUrl!!,
                        onDismissRequest = { fallbackUrl = null }
                    )
                } else {
                    TvDeviceIssuesScreen(
                        deviceIssuesList = DEVICE_PROBLEMS_DB.fastFilter {
                            it.isAffected(this, null)
                        },
                        onOpenUrl = { url ->
                            openUrlWithFallback(url) {
                                fallbackUrl = it
                            }
                        }
                    )
                }
            }
        }
    }
}