// ui/settings/SettingsScreen.kt
package com.wade.fs.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.wade.fs.domain.usecase.ApiKeys

@Composable
fun SettingsScreen(vm: SettingsViewModel = hiltViewModel()) {
    val saved by vm.savedKeys.collectAsState()
    var fredKey    by remember(saved) { mutableStateOf(saved.fredApiKey) }
    var finMindToken by remember(saved) { mutableStateOf(saved.finMindToken) }
    var showSaved by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {

        Text("API 金鑰設定", style = MaterialTheme.typography.headlineSmall)

        // FRED
        OutlinedTextField(
            value = fredKey,
            onValueChange = { fredKey = it; showSaved = false },
            label = { Text("FRED API Key") },
            placeholder = { Text("申請網址：fredaccount.stlouisfed.org") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Text("免費申請，涵蓋美台日總經數據（CPI/M2/利率/GDP）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

        // FinMind
        OutlinedTextField(
            value = finMindToken,
            onValueChange = { finMindToken = it; showSaved = false },
            label = { Text("FinMind Token") },
            placeholder = { Text("申請網址：finmindtrade.com") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Text("免費版可抓台股財報、M2、三大法人等數據",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

        Button(
            onClick = {
                vm.saveKeys(ApiKeys(fredKey, finMindToken))
                showSaved = true
                vm.triggerRefresh()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("儲存並立刻抓取資料")
        }

        if (showSaved) {
            Card(colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text("✓ 已儲存，背景資料抓取已啟動",
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        HorizontalDivider()
        Text("排程說明", style = MaterialTheme.typography.titleSmall)
        Text("• 總經指標（FRED + FinMind M2）：每 6 小時更新\n" +
             "• 台股財報 TWSE50（FinMind）：每 24 小時更新\n" +
             "• 資料存於裝置本地（Room DB），離線可查看",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    }
}
