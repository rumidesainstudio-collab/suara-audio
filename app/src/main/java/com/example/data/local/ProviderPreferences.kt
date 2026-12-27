package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ProviderConfig
import com.example.data.model.ProxyUpstream
import com.example.data.model.TtsProviderType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.providerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "suara_provider_prefs"
)

class ProviderPreferences(private val context: Context) {
    private object Keys {
        val PROVIDER_ID = stringPreferencesKey("provider_id")
        val PROXY_URL = stringPreferencesKey("proxy_url")
        val PROXY_UPSTREAM = stringPreferencesKey("proxy_upstream")
    }

    val configFlow: Flow<ProviderConfig> = context.providerDataStore.data.map { prefs ->
        ProviderConfig(
            providerType = TtsProviderType.fromId(prefs[Keys.PROVIDER_ID]),
            proxyUrl = prefs[Keys.PROXY_URL].orEmpty(),
            proxyUpstream = ProxyUpstream.fromId(prefs[Keys.PROXY_UPSTREAM])
        )
    }

    suspend fun saveConfig(config: ProviderConfig) {
        context.providerDataStore.edit { prefs ->
            prefs[Keys.PROVIDER_ID] = config.providerType.id
            prefs[Keys.PROXY_URL] = config.proxyUrl.trim()
            prefs[Keys.PROXY_UPSTREAM] = config.proxyUpstream.id
        }
    }
}
