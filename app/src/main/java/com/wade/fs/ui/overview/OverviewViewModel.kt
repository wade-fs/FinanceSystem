// ui/overview/OverviewViewModel.kt
package com.wade.fs.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wade.fs.data.MacroRepository
import com.wade.fs.domain.model.Indicator
import com.wade.fs.domain.usecase.GetApiKeysUseCase
import com.wade.fs.data.remote.finmind.FinMindApi
import com.wade.fs.worker.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OverviewViewModel @Inject constructor(
    application: Application,
    private val macroRepo: MacroRepository,
    private val finMindApi: FinMindApi,
    private val getApiKeys: GetApiKeysUseCase,
) : AndroidViewModel(application) {

    val allIndicators: StateFlow<List<Indicator>> = macroRepo.getAllIndicators()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                WorkScheduler.runNow(getApplication())
            } finally {
                _isLoading.value = false
            }
        }
    }
}
