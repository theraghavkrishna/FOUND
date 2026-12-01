package com.found.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.found.app.domain.model.ProtectionMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.foundDataStore: DataStore<Preferences> by preferencesDataStore(name = "found_prefs")

@Singleton
class PreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PROTECTION_MODE = stringPreferencesKey("protection_mode")
        val PROTECTION_PAUSED = booleanPreferencesKey("protection_paused")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val onboardingDone: Flow<Boolean> = context.foundDataStore.data.map {
        it[Keys.ONBOARDING_DONE] ?: false
    }

    val protectionMode: Flow<ProtectionMode> = context.foundDataStore.data.map { prefs ->
        runCatching {
            ProtectionMode.valueOf(prefs[Keys.PROTECTION_MODE] ?: ProtectionMode.BALANCED.name)
        }.getOrDefault(ProtectionMode.BALANCED)
    }

    val protectionPaused: Flow<Boolean> = context.foundDataStore.data.map {
        it[Keys.PROTECTION_PAUSED] ?: false
    }

    val preferDarkTheme: Flow<Boolean?> = context.foundDataStore.data.map {
        it[Keys.DARK_THEME]
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.foundDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setProtectionMode(mode: ProtectionMode) {
        context.foundDataStore.edit { it[Keys.PROTECTION_MODE] = mode.name }
    }

    suspend fun setProtectionPaused(paused: Boolean) {
        context.foundDataStore.edit { it[Keys.PROTECTION_PAUSED] = paused }
    }

    suspend fun setPreferDarkTheme(dark: Boolean) {
        context.foundDataStore.edit { it[Keys.DARK_THEME] = dark }
    }
}
