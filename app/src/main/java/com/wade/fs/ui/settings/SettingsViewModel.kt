// ui/settings/SettingsViewModel.kt
package com.wade.fs.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wade.fs.domain.usecase.ApiKeys
import com.wade.fs.domain.usecase.GetApiKeysUseCase
import com.wade.fs.worker.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val getApiKeys: GetApiKeysUseCase,
    private val macroRepo: com.wade.fs.data.MacroRepository,
    private val finMindApi: com.wade.fs.data.remote.finmind.FinMindApi,
) : AndroidViewModel(application) {

    private val _savedKeys = MutableStateFlow(ApiKeys())
    val savedKeys: StateFlow<ApiKeys> = _savedKeys

    init {
        viewModelScope.launch {
            _savedKeys.value = getApiKeys()
        }
    }

    fun saveKeys(keys: ApiKeys) {
        viewModelScope.launch {
            getApiKeys.save(keys)
            _savedKeys.value = keys
        }
    }

    fun triggerRefresh() {
        android.util.Log.d("SettingsViewModel", "triggerRefresh() called, requesting WorkScheduler.runNow AND Direct Fetch")
        WorkScheduler.runNow(getApplication())
        
        // Emergency direct fetch for debugging
        viewModelScope.launch {
            try {
                val keys = getApiKeys()
                android.util.Log.d("SettingsViewModel", "Direct Fetch Started, FRED: ${keys.fredApiKey.take(4)}...")
                macroRepo.fetchCbc()
                macroRepo.fetchMoea()
                macroRepo.fetchNdc()
                macroRepo.fetchBoj()
                macroRepo.fetchBls()
                if (keys.fredApiKey.isNotBlank()) {
                    macroRepo.fetchFred(keys.fredApiKey)
                }
                if (keys.finMindToken.isNotBlank()) {
                    macroRepo.fetchFinMindMacro(finMindApi, keys.finMindToken)
                }
                android.util.Log.d("SettingsViewModel", "Direct Fetch Finished")
            } catch (e: Exception) {
                android.util.Log.e("SettingsViewModel", "Direct Fetch Error: ${e.message}", e)
            }
        }
    }
}
