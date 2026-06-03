package com.parseus.codecinfo.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

class TvShareActivity : BaseTvActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CodecInfoTheme {
                TvShareScreen(onDismiss = { finish() })
            }
        }
    }

}