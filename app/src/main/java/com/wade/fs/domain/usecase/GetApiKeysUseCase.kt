// domain/usecase/GetApiKeysUseCase.kt
package com.wade.fs.domain.usecase

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wade.fs.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("api_keys")

data class ApiKeys(
    val fredApiKey: String = "",
    val finMindToken: String = "",
)

@Singleton
class GetApiKeysUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val FRED_KEY     = stringPreferencesKey("fred_api_key")
    private val FINMIND_KEY  = stringPreferencesKey("finmind_token")

    suspend operator fun invoke(): ApiKeys =
        context.dataStore.data.map { prefs ->
            ApiKeys(
                fredApiKey   = prefs[FRED_KEY]    ?: BuildConfig.FRED_API_KEY,
                finMindToken = prefs[FINMIND_KEY] ?: BuildConfig.FINMIND_TOKEN
            )
        }.first()

    suspend fun save(keys: ApiKeys) {
        context.dataStore.edit { prefs ->
            prefs[FRED_KEY]    = keys.fredApiKey
            prefs[FINMIND_KEY] = keys.finMindToken
        }
    }
}
