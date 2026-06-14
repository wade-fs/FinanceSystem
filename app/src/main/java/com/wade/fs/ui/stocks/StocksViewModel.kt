// ui/stocks/StocksViewModel.kt
package com.wade.fs.ui.stocks

import androidx.lifecycle.ViewModel
import com.wade.fs.data.FundamentalsRepository
import com.wade.fs.domain.model.Fundamentals
import com.wade.fs.domain.model.Valuation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class StocksViewModel @Inject constructor(
    private val fundRepo: FundamentalsRepository,
) : ViewModel() {
    fun getValuations(country: String): Flow<List<Valuation>> =
        fundRepo.getValuationsByCountry(country)

    fun getFundamentals(ticker: String): Flow<List<Fundamentals>> =
        fundRepo.getFundamentals(ticker)

    fun getValuation(ticker: String): Flow<Valuation?> =
        fundRepo.getValuation(ticker)
}
