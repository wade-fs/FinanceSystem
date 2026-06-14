// ui/macro/MacroDashboardScreen.kt
package com.wade.fs.ui.macro

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.wade.fs.domain.model.Indicator

import androidx.compose.ui.res.stringResource
import com.wade.fs.R

@Composable
fun MacroDashboardScreen(vm: MacroViewModel = hiltViewModel()) {
    val countries = listOf("TW", "US", "JP")
    var selected by remember { mutableStateOf("US") }
    val indicators by vm.getIndicators(selected).collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize()) {
        // Country Tab Row
        TabRow(selectedTabIndex = countries.indexOf(selected)) {
            countries.forEach { c ->
                Tab(
                    selected = selected == c,
                    onClick  = { selected = c },
                    text     = { Text(c) }
                )
            }
        }

        // Indicators grouped by category
        val grouped = indicators.groupBy { it.category }
        val categoryOrder = listOf(
            "Growth"    to R.string.category_growth,
            "Inflation" to R.string.category_inflation,
            "Liquidity" to R.string.category_liquidity,
            "Rates"     to R.string.category_rates,
            "Labor"     to R.string.category_labor,
            "Trade"     to R.string.category_trade,
            "FX"        to R.string.category_fx
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            categoryOrder.forEach { (catKey, resId) ->
                val group = grouped[catKey] ?: return@forEach
                item {
                    Text(stringResource(resId), style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                }
                items(group) { ind ->
                    IndicatorRow(ind)
                }
            }
        }
    }
}

@Composable
fun IndicatorRow(ind: Indicator) {
    val trendColor = when (ind.trend) {
        "up"   -> Color(0xFF4CAF50)
        "down" -> Color(0xFFF44336)
        else   -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    }
    val arrow = when (ind.trend) { "up" -> "↑"; "down" -> "↓"; else -> "—" }

    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(ind.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(ind.updatedAt, fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                if (ind.error != null) {
                    Text("⚠ ${ind.error}", fontSize = 10.sp, color = Color(0xFFF44336))
                }
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                Text(
                    text = if (ind.current != null) "%.2f %s".format(ind.current, ind.unit) else "N/A",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                )
                ind.change?.let { chg ->
                    Text(
                        text = "$arrow %+.2f".format(chg),
                        fontSize = 12.sp, color = trendColor,
                    )
                }
            }
        }
    }
}
