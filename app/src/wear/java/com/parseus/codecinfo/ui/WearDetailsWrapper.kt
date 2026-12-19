package com.parseus.codecinfo.ui

import androidx.collection.emptyObjectList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parseus.codecinfo.viewmodels.DetailsKey
import com.parseus.codecinfo.viewmodels.DetailsViewModel
import com.parseus.codecinfo.viewmodels.ItemsViewModel

@Composable
fun WearDetailsWrapper(
    key: WearNavKey.Details,
    isAmbientMode: Boolean,
    onShareClick: () -> Unit,
    itemsViewModel: ItemsViewModel = viewModel(),
    detailsViewModel: DetailsViewModel = viewModel()
) {
    val context = LocalContext.current
    val detailsKey = remember(key) {
        DetailsKey(key.codecId, key.codecName, key.drmName, key.drmUuid)
    }
    val uiState by detailsViewModel.uiState.collectAsStateWithLifecycle()
    val cachedDetails = remember(detailsKey) { DetailsViewModel.getCachedDetails(context, detailsKey) }
    val isAmbientModeByViewModel by detailsViewModel.isAmbientMode.collectAsStateWithLifecycle()

    val isMatchingState = uiState.key == detailsKey
    val propertyList = if (isMatchingState) uiState.propertyList else cachedDetails?.first ?: emptyObjectList()
    val knownProblems = if (isMatchingState) uiState.knownProblems else cachedDetails?.second ?: emptyObjectList()
    val isLoading = if (isMatchingState) uiState.isLoading else cachedDetails == null

    LaunchedEffect(detailsKey) {
        detailsViewModel.loadDetails(context, detailsKey)

        itemsViewModel.refreshDetailsTrigger.collect {
            detailsViewModel.loadDetails(context, detailsKey, forceRefresh = true)
        }
    }

    WearDetailsScreen(
        itemName = (key.codecName ?: key.drmName) ?: "",
        propertyList = propertyList,
        knownProblems = knownProblems,
        isLoading = isLoading,
        isAmbientMode = isAmbientMode || isAmbientModeByViewModel,
        onShareClick = onShareClick
    )
}
