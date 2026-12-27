package com.androidps2.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "ps2app")

class SettingsRepository(private val ctx: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val KEY_ONBOARDED = booleanPreferencesKey("onboarded")
    private val KEY_DEFAULT = stringPreferencesKey("default_settings")
    private val KEY_BIOS_PATH = stringPreferencesKey("bios_path")
    private val KEY_GAME_DIR = stringPreferencesKey("game_dir")
    private fun keyGame(s: String) = stringPreferencesKey("game_$s")

    val hasCompletedOnboarding: Flow<Boolean> =
        ctx.dataStore.data.map { it[KEY_ONBOARDED] ?: false }

    val biosPath: Flow<String?> = ctx.dataStore.data.map { it[KEY_BIOS_PATH] }
    val gameDir: Flow<String?> = ctx.dataStore.data.map { it[KEY_GAME_DIR] }

    suspend fun setOnboarded(v: Boolean) =
        ctx.dataStore.edit { it[KEY_ONBOARDED] = v }

    suspend fun setBiosPath(p: String) =
        ctx.dataStore.edit { it[KEY_BIOS_PATH] = p }

    suspend fun setGameDir(p: String) =
        ctx.dataStore.edit { it[KEY_GAME_DIR] = p }

    suspend fun defaultSettings(): EmulatorSettings {
        val raw = ctx.dataStore.data.first()[KEY_DEFAULT]
        return if (raw == null) EmulatorSettings()
        else runCatching { json.decodeFromString<EmulatorSettings>(raw) }
            .getOrDefault(EmulatorSettings())
    }

    suspend fun saveDefault(s: EmulatorSettings) =
        ctx.dataStore.edit { it[KEY_DEFAULT] = json.encodeToString(s) }

    suspend fun gameProfile(serial: String): EmulatorSettings? {
        val raw = ctx.dataStore.data.first()[keyGame(serial)] ?: return null
        return runCatching { json.decodeFromString<EmulatorSettings>(raw) }.getOrNull()
    }

    suspend fun saveGameProfile(serial: String, s: EmulatorSettings) =
        ctx.dataStore.edit { it[keyGame(serial)] = json.encodeToString(s) }

    suspend fun effectiveSettings(serial: String, device: DeviceProfile): EmulatorSettings {
        val base = defaultSettings()
        val withDevice = device.apply(base)
        val game = gameProfile(serial) ?: return withDevice
        return game.mergeInto(withDevice)
    }
}
