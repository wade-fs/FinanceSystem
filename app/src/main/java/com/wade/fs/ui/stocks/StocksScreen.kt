// ui/stocks/StocksScreen.kt
package com.wade.fs.ui.stocks

import androidx.compose.foundation.clickable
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
import com.wade.fs.domain.model.Fundamentals
import com.wade.fs.domain.model.Valuation

import androidx.compose.ui.res.stringResource
import com.wade.fs.R

@Composable
fun StocksScreen(navController: NavController, vm: StocksViewModel = hiltViewModel()) {
    val countries = listOf("TW", "US")
    var selected by remember { mutableStateOf("TW") }
    val valuations by vm.getValuations(selected).collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = countries.indexOf(selected)) {
            countries.forEach { c ->
                Tab(selected = selected == c, onClick = { selected = c },
                    text = { Text(if (c == "TW") "TWSE 50" else "S&P 100") })
            }
        }

        // 估值排行表
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                // Header
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(stringResource(R.string.stocks_header_ticker_name), modifier = Modifier.weight(2f), fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    listOf(
                        R.string.stocks_header_pe,
                        R.string.stocks_header_pb,
                        R.string.stocks_header_yield,
                        R.string.stocks_header_roe
                    ).forEach { resId ->
                        Text(stringResource(resId), modifier = Modifier.weight(1f), fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                }
                HorizontalDivider()
            }
            items(valuations) { item ->
                ValuationRow(
                    valuation = item,
                    onClick = { navController.navigate("company/$selected/${item.ticker}") }
                )
            }
        }
    }
}

@Composable
fun ValuationRow(valuation: Valuation, onClick: () -> Unit) {
    fun fmt(v: Double?) = if (v != null) "%.1f".format(v) else "—"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(2f)) {
            Text(valuation.ticker, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(valuation.name, fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), maxLines = 1)
        }
        listOf(fmt(valuation.pe), fmt(valuation.pb), fmt(valuation.dividendYield), fmt(valuation.roe))
            .forEach { v ->
                Text(v, modifier = Modifier.weight(1f), fontSize = 12.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
}

// ── Company Detail ────────────────────────────────────────────────

@Composable
fun CompanyDetailScreen(ticker: String, country: String, vm: StocksViewModel = hiltViewModel()) {
    val fundamentals by vm.getFundamentals(ticker).collectAsState(initial = emptyList())
    val valuation    by vm.getValuation(ticker).collectAsState(initial = null)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("$ticker · $country", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
        }

        // 估值卡
        valuation?.let { v ->
            item {
                Text("估值指標", style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround) {
                        ValMetric("P/E", v.pe)
                        ValMetric("P/B", v.pb)
                        ValMetric("殖利率", v.dividendYield, suffix = "%")
                        ValMetric("ROE", v.roe, suffix = "%")
                    }
                }
            }
        }

        // 季度財報
        item {
            Text("季度財報（近 8 季）", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
        }
        items(fundamentals) { f ->
            FundamentalsCard(f)
        }
    }
}

@Composable
fun ValMetric(label: String, value: Double?, suffix: String = "") {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(
            text = if (value != null) "%.1f$suffix".format(value) else "—",
            fontSize = 16.sp, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun FundamentalsCard(f: Fundamentals) {
    fun fmt(v: Double?, suffix: String = "") = if (v != null) "%.1f$suffix".format(v) else "—"

    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(f.period, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                MetricItem("營收", fmt(f.revenue?.let { it / 1e3 }, "B"))
                MetricItem("毛利率", fmt(f.grossMargin, "%"))
                MetricItem("營益率", fmt(f.opMargin, "%"))
                MetricItem("淨利率", fmt(f.netMargin, "%"))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                MetricItem("EPS", fmt(f.eps))
                MetricItem("CFO", fmt(f.cfo?.let { it / 1e3 }, "B"))
                MetricItem("FCF", fmt(f.fcf?.let { it / 1e3 }, "B"))
                MetricItem("來源", f.source)
            }
        }
    }
}

@Composable
fun MetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
