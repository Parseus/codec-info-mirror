@file:Suppress("UNUSED_PARAMETER")

package com.parseus.codecinfo.utils

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import com.parseus.codecinfo.viewmodels.InAppUpdateViewModel
import kotlinx.coroutines.CoroutineScope

fun createInAppUpdateResultLauncher(
    activity: ComponentActivity,
    snackbarHostState: SnackbarHostState,
) {}

fun checkForUpdate(
    activity: Activity,
    viewModel: InAppUpdateViewModel,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope,
) {}

fun handleAppUpdateOnActivityResult(
    activity: Activity,
    resultCode: Int,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope,
) {}

fun handleAppUpdateOnResume(
    activity: Activity,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope,
) {}

fun cleanInAppUpdateReferences(activity: Activity) {}
