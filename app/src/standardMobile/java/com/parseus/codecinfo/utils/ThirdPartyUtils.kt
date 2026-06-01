@file:Suppress("UNUSED_PARAMETER")

package com.parseus.codecinfo.utils

import androidx.activity.ComponentActivity
import com.parseus.codecinfo.data.VARIANT_LIBRARIES
import com.parseus.codecinfo.viewmodels.ThirdPartyViewModel

const val SHOW_RATE_APP = false

fun createInAppUpdateResultLauncher(activity: ComponentActivity, snackbarHostState: androidx.compose.material3.SnackbarHostState) {}
fun initializeAppRating(activity: ComponentActivity, viewModel: ThirdPartyViewModel) {}
fun launchStoreIntent(activity: android.content.Context) {}
fun checkForUpdate(
    activity: android.app.Activity,
    viewModel: ThirdPartyViewModel,
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope
) {}
fun handleAppUpdateOnActivityResult(
    activity: Activity,
    resultCode: Int,
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope
) {}
fun handleAppUpdateOnResume(
    activity: android.app.Activity,
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope
) {}
fun cleanInAppUpdateReferences() {}
