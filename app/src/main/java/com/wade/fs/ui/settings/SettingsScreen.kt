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

import androidx.compose.ui.res.stringResource
import com.wade.fs.R

@Composable
fun SettingsScreen(vm: SettingsViewModel = hiltViewModel()) {
    val saved by vm.savedKeys.collectAsState()
    var fredKey    by remember(saved) { mutableStateOf(saved.fredApiKey) }
    var finMindToken by remember(saved) { mutableStateOf(saved.finMindToken) }
    var showSaved by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {

        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)

        // FRED
        OutlinedTextField(
            value = fredKey,
            onValueChange = { fredKey = it; showSaved = false },
            label = { Text(stringResource(R.string.fred_key_label)) },
            placeholder = { Text(stringResource(R.string.fred_key_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Text(stringResource(R.string.fred_key_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

        // FinMind
        OutlinedTextField(
            value = finMindToken,
            onValueChange = { finMindToken = it; showSaved = false },
            label = { Text(stringResource(R.string.finmind_token_label)) },
            placeholder = { Text(stringResource(R.string.finmind_token_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Text(stringResource(R.string.finmind_token_desc),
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
            Text(stringResource(R.string.save_and_fetch))
        }

        if (showSaved) {
            Card(colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(stringResource(R.string.save_success),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        HorizontalDivider()
        Text(stringResource(R.string.schedule_info_title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.schedule_info_macro) + "\n" +
             stringResource(R.string.schedule_info_stocks) + "\n" +
             stringResource(R.string.schedule_info_storage),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    }
}
