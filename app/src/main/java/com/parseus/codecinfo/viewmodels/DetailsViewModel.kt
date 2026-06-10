package com.parseus.codecinfo.viewmodels

import android.content.Context
import androidx.collection.ObjectList
import androidx.collection.emptyObjectList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.trace
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.drm.DrmVendor
import com.parseus.codecinfo.data.drm.getDetailedDrmInfo
import com.parseus.codecinfo.data.knownproblems.KNOWN_PROBLEMS_DB
import com.parseus.codecinfo.data.knownproblems.KnownProblem
import com.parseus.codecinfo.data.knownproblems.loadDatabases
import com.parseus.codecinfo.utils.fastFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class DetailsViewModel : ViewModel() {

    private val _propertyList = MutableStateFlow<ObjectList<DetailsProperty>>(emptyObjectList())
    val propertyList: StateFlow<ObjectList<DetailsProperty>> = _propertyList.asStateFlow()

    private val _knownProblems = MutableStateFlow<ObjectList<KnownProblem>>(emptyObjectList())
    val knownProblems: StateFlow<ObjectList<KnownProblem>> = _knownProblems.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isAmbientMode = MutableStateFlow(false)
    val isAmbientMode: StateFlow<Boolean> = _isAmbientMode.asStateFlow()

    fun setAmbientMode(isAmbient: Boolean) {
        _isAmbientMode.update { isAmbient }
    }

    fun loadDetails(
        context: Context,
        codecId: String?,
        codecName: String?,
        drmName: String?,
        drmUuid: UUID?
    ) = trace("loadDetails") {
        if (_propertyList.value.isNotEmpty() || _isLoading.value) return@trace

        viewModelScope.launch {
            _isLoading.value = true
            val appContext = context.applicationContext

            val problems = withContext(Dispatchers.IO) {
                if (codecName != null) {
                    loadDatabases(appContext)
                    if (KNOWN_PROBLEMS_DB.isNotEmpty()) {
                        KNOWN_PROBLEMS_DB.fastFilter { it.isAffected(appContext, codecName) }
                    } else emptyObjectList()
                } else emptyObjectList()
            }

            if (problems.isNotEmpty()) {
                _knownProblems.value = problems
            }

            val properties = withContext(Dispatchers.IO) {
                when {
                    codecId != null && codecName != null ->
                        getDetailedCodecInfo(appContext, codecId, codecName)
                    drmName != null && drmUuid != null ->
                        getDetailedDrmInfo(appContext, drmUuid, DrmVendor.getFromUuid(drmUuid))
                    else -> emptyObjectList()
                }
            }

            _propertyList.value = properties
            _knownProblems.value = problems
            _isLoading.value = false
        }
    }
}
