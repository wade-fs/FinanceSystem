// ui/overview/OverviewScreen.kt
package com.wade.fs.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.wade.fs.domain.model.Indicator
import com.wade.fs.domain.model.Signal
import com.wade.fs.domain.model.toSignal

import androidx.compose.ui.res.stringResource
import com.wade.fs.R

@Composable
fun OverviewScreen(navController: NavController, vm: OverviewViewModel = hiltViewModel()) {
    val indicators by vm.allIndicators.collectAsState(initial = emptyList())
    val isLoading  by vm.isLoading.collectAsState()

    // KPI 精選（首頁只顯示重要指標）
    val kpiKeys = listOf("US_FED_RATE","US_10Y2Y","US_CPI","US_M2","TW_CPI","TW_M2","TW_TAIEX","TW_PMI","TW_EXPORTS_YOY","JP_CPI","JP_NIKKEI")
    val kpis = indicators.filter { it.id.uppercase() in kpiKeys }
        .sortedBy { kpiKeys.indexOf(it.id.uppercase()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.overview_title), style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold)
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else TextButton(onClick = { vm.refresh() }) { Text(stringResource(R.string.refresh)) }
            }
        }

        // KPI Cards
        item { Text(stringResource(R.string.key_indicators), style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary) }
        items(kpis.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { ind ->
                    KpiCard(ind, modifier = Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Heatmap
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item { Text(stringResource(R.string.liquidity_heatmap), style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary) }
        item {
            val liquidityKeys = mapOf(
                "M2"  to mapOf("TW" to "TW_M2", "US" to "US_M2", "JP" to "JP_M2"),
                "M1B" to mapOf("TW" to "TW_M1B", "US" to "US_M1B", "JP" to "JP_M1B"),
            )
            HeatmapGrid(title = stringResource(R.string.category_liquidity), rowMap = liquidityKeys, indicators = indicators)
        }

        item { Text(stringResource(R.string.inflation_heatmap), style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary) }
        item {
            val inflationKeys = mapOf(
                "CPI"      to mapOf("TW" to "TW_CPI", "US" to "US_CPI", "JP" to "JP_CPI"),
                "Core CPI" to mapOf("TW" to "TW_CORE_CPI", "US" to "US_CORE_CPI", "JP" to "JP_CORE_CPI"),
                "PPI"      to mapOf("TW" to "TW_PPI", "US" to "US_PPI", "JP" to "JP_PPI"),
            )
            HeatmapGrid(title = stringResource(R.string.category_inflation), rowMap = inflationKeys, indicators = indicators)
        }
    }
}

@Composable
fun KpiCard(indicator: Indicator, modifier: Modifier = Modifier) {
    val trendColor = when (indicator.trend) {
        "up"   -> Color(0xFF4CAF50)
        "down" -> Color(0xFFF44336)
        else   -> MaterialTheme.colorScheme.onSurface
    }
    Card(modifier = modifier, elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(indicator.country, fontSize = 10.sp,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(indicator.name, fontSize = 12.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (indicator.current != null) "%.2f %s".format(indicator.current, indicator.unit) else "N/A",
                fontSize = 18.sp, fontWeight = FontWeight.Bold,
            )
            indicator.change?.let { chg ->
                Text(
                    text = "%+.2f".format(chg),
                    fontSize = 12.sp, color = trendColor,
                )
            }
            Text(indicator.updatedAt, fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun HeatmapGrid(
    title: String,
    rowMap: Map<String, Map<String, String>>,   // row label → {country → indicator_id}
    indicators: List<Indicator>,
) {
    val countries = listOf("TW", "US", "JP")
    val indMap = indicators.associateBy { it.id.uppercase() }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header row
            Row {
                Text("", modifier = Modifier.width(80.dp))
                countries.forEach { c ->
                    Text(c, modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            rowMap.forEach { (rowLabel, countryMap) ->
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 3.dp)) {
                    Text(rowLabel, modifier = Modifier.width(80.dp), fontSize = 12.sp)
                    countries.forEach { country ->
                        val key = countryMap[country]
                        val ind = if (key != null) indMap[key] else null
                        HeatmapCell(ind, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun HeatmapCell(indicator: Indicator?, modifier: Modifier = Modifier) {
    val (bg, text) = when {
        indicator == null || indicator.current == null -> Pair(Color.Transparent, "—")
        else -> {
            val signal = computeSignal(indicator)
            val color = when (signal) {
                Signal.POSITIVE -> Color(0xFF4CAF50).copy(alpha = 0.25f)
                Signal.NEGATIVE -> Color(0xFFF44336).copy(alpha = 0.25f)
                else            -> Color(0xFFFFC107).copy(alpha = 0.25f)
            }
            Pair(color, "%.1f".format(indicator.current))
        }
    }
    Box(modifier = modifier.padding(2.dp).background(bg, MaterialTheme.shapes.small),
        contentAlignment = Alignment.Center) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

// 簡易信號計算（對應 Python 版 THRESHOLDS）
private val THRESHOLDS = mapOf(
    "TW_M2"       to Triple("up",   3.0,  7.0),
    "TW_M1B"      to Triple("up",   3.0,  8.0),
    "US_M2"       to Triple("up",  -1.0,  3.0),
    "JP_M2"       to Triple("up",   1.0,  5.0),
    "TW_CPI"      to Triple("down", 1.0,  2.5),
    "US_CPI"      to Triple("down", 2.0,  3.5),
    "JP_CPI"      to Triple("down", 0.0,  2.0),
    "US_CORE_CPI" to Triple("down", 2.0,  3.5),
    "US_PPI"      to Triple("down", 1.0,  3.0),
    "US_FED_RATE" to Triple("down", 2.0,  4.0),
    "US_10Y2Y"    to Triple("up",  -0.5,  1.0),
    "TW_PMI"      to Triple("up",  48.0, 52.0),
    "TW_TAIEX"    to Triple("up", 45000.0, 55000.0),
    "JP_NIKKEI"   to Triple("up", 60000.0, 70000.0),
)

fun computeSignal(ind: Indicator): Signal {
    val v = ind.current ?: return Signal.UNKNOWN
    val (dir, lo, hi) = THRESHOLDS[ind.id.uppercase()] ?: return Signal.NEUTRAL
    return when {
        v in lo..hi -> Signal.NEUTRAL
        dir == "up"   && v > hi -> Signal.POSITIVE
        dir == "up"   && v < lo -> Signal.NEGATIVE
        dir == "down" && v > hi -> Signal.NEGATIVE
        dir == "down" && v < lo -> Signal.POSITIVE
        else -> Signal.NEUTRAL
    }
}
