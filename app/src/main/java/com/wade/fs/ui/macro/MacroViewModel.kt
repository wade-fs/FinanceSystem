// ui/macro/MacroViewModel.kt
package com.wade.fs.ui.macro

import androidx.lifecycle.ViewModel
import com.wade.fs.data.MacroRepository
import com.wade.fs.domain.model.Indicator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class MacroViewModel @Inject constructor(
    private val macroRepo: MacroRepository,
) : ViewModel() {
    fun getIndicators(country: String): Flow<List<Indicator>> =
        macroRepo.getIndicatorsByCountry(country)
}
