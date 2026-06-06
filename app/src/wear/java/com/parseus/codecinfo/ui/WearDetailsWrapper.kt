package com.parseus.codecinfo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel

@Composable
fun WearDetailsWrapper(
    key: WearNavKey.Details,
    isAmbientMode: Boolean,
    onShareClick: () -> Unit,
    onDismiss: () -> Unit,
    itemsViewModel: ItemsViewModel = viewModel(),
    detailsViewModel: DetailsViewModel = viewModel()
) {
    val context = LocalContext.current
    val propertyList by detailsViewModel.propertyList.collectAsStateWithLifecycle()
    val knownProblems by detailsViewModel.knownProblems.collectAsStateWithLifecycle()
    val isLoading by detailsViewModel.isLoading.collectAsStateWithLifecycle()
    val isAmbientModeByViewModel by detailsViewModel.isAmbientMode.collectAsStateWithLifecycle()

    LaunchedEffect(key) {
        detailsViewModel.loadDetails(context, key.codecId, key.codecName, key.drmName, key.drmUuid)
    }

    LaunchedEffect(itemsViewModel) {
        itemsViewModel.refreshDetailsTrigger.collect {
            detailsViewModel.loadDetails(context, key.codecId, key.codecName, key.drmName, key.drmUuid)
        }
    }

    WearDetailsScreen(
        itemName = (key.codecName ?: key.drmName) ?: "",
        propertyList = propertyList,
        knownProblems = knownProblems,
        isLoading = isLoading,
        isAmbientMode = isAmbientMode || isAmbientModeByViewModel,
        onShareClick = onShareClick,
        onDismiss = onDismiss
    )
}
