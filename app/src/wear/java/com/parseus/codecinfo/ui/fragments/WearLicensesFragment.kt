package com.parseus.codecinfo.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.WearLicensesScreen
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import com.parseus.codecinfo.utils.externalAppIntentFlags
import com.parseus.data.VARIANT_LIBRARIES

class WearLicensesFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent {
                CodecInfoTheme {
                    WearLicensesScreen(
                        libraries = VARIANT_LIBRARIES,
                        onLibraryClick = { openUrl(it.url) },
                        onDismiss = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }

    private fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(externalAppIntentFlags)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.no_apps_for_action, Toast.LENGTH_LONG).show()
        }
    }

}
