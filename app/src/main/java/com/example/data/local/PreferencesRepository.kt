package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EqualizerPreset
import com.example.data.model.NeonThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dxcradio_prefs")

data class UserAudioPreferences(
    val neonTheme: NeonThemePreset = NeonThemePreset.CYAN_PURPLE,
    val eqEnabled: Boolean = true,
    val eqPreset: EqualizerPreset = EqualizerPreset.NORMAL,
    val eqBandsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 250,
    val virtualizerStrength: Int = 150,
    val loudnessGainMb: Int = 0,
    val playerVolume: Float = 1.0f,
    val visualizerEnabled: Boolean = true,
    val carModeDefault: Boolean = false,
    val compactGridMode: Boolean = true,
    val autoReconnect: Boolean = true,
    val wifiOnlyStreaming: Boolean = false,
    val autoPauseOnCallAndNoisy: Boolean = true,
    val totalDataBytesUsed: Long = 0L,
    val dataLimitEnabled: Boolean = false,
    val dataLimitValue: Int = 500,
    val dataLimitUnitMb: Boolean = true,
    val lowDataMode: Boolean = false,
    val lastStationId: String = "rangiri_sl"
) {
    val dataLimitBytes: Long
        get() = if (!dataLimitEnabled) {
            0L
        } else {
            val multiplier = if (dataLimitUnitMb) 1024L * 1024L else 1024L * 1024L * 1024L
            dataLimitValue.coerceAtLeast(1).toLong() * multiplier
        }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val NEON_THEME = stringPreferencesKey("neon_theme")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val LOUDNESS_GAIN = intPreferencesKey("loudness_gain")
        val PLAYER_VOLUME = floatPreferencesKey("player_volume")
        val VISUALIZER_ENABLED = booleanPreferencesKey("visualizer_enabled")
        val CAR_MODE = booleanPreferencesKey("car_mode")
        val COMPACT_GRID = booleanPreferencesKey("compact_grid")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val WIFI_ONLY_STREAMING = booleanPreferencesKey("wifi_only_streaming")
        val AUTO_PAUSE_NOISY = booleanPreferencesKey("auto_pause_noisy")
        val TOTAL_DATA_BYTES = longPreferencesKey("total_data_bytes")
        val DATA_LIMIT_ENABLED = booleanPreferencesKey("data_limit_enabled")
        val DATA_LIMIT_VALUE = intPreferencesKey("data_limit_value")
        val DATA_LIMIT_UNIT_MB = booleanPreferencesKey("data_limit_unit_mb")
        val LOW_DATA_MODE = booleanPreferencesKey("low_data_mode")
        val LAST_STATION_ID = stringPreferencesKey("last_station_id")
    }

    val preferencesFlow: Flow<UserAudioPreferences> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.NEON_THEME] ?: NeonThemePreset.CYAN_PURPLE.name
        val presetName = prefs[Keys.EQ_PRESET] ?: EqualizerPreset.NORMAL.name
        val bandsRaw = prefs[Keys.EQ_BANDS] ?: "0,0,0,0,0"
        val bands = bandsRaw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .let { if (it.size == 5) it else listOf(0, 0, 0, 0, 0) }

        UserAudioPreferences(
            neonTheme = NeonThemePreset.entries.firstOrNull { it.name == themeName }
                ?: NeonThemePreset.CYAN_PURPLE,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPreset = EqualizerPreset.entries.firstOrNull { it.name == presetName }
                ?: EqualizerPreset.NORMAL,
            eqBandsDb = bands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 250).coerceIn(0, 1000),
            virtualizerStrength = (prefs[Keys.VIRTUALIZER] ?: 150).coerceIn(0, 1000),
            loudnessGainMb = (prefs[Keys.LOUDNESS_GAIN] ?: 0).coerceIn(0, 1200),
            playerVolume = (prefs[Keys.PLAYER_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            visualizerEnabled = prefs[Keys.VISUALIZER_ENABLED] ?: true,
            carModeDefault = prefs[Keys.CAR_MODE] ?: false,
            compactGridMode = prefs[Keys.COMPACT_GRID] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            wifiOnlyStreaming = prefs[Keys.WIFI_ONLY_STREAMING] ?: false,
            autoPauseOnCallAndNoisy = prefs[Keys.AUTO_PAUSE_NOISY] ?: true,
            totalDataBytesUsed = (prefs[Keys.TOTAL_DATA_BYTES] ?: 0L).coerceAtLeast(0L),
            dataLimitEnabled = prefs[Keys.DATA_LIMIT_ENABLED] ?: false,
            dataLimitValue = (prefs[Keys.DATA_LIMIT_VALUE] ?: 500).coerceAtLeast(1),
            dataLimitUnitMb = prefs[Keys.DATA_LIMIT_UNIT_MB] ?: true,
            lowDataMode = prefs[Keys.LOW_DATA_MODE] ?: false,
            lastStationId = prefs[Keys.LAST_STATION_ID] ?: "rangiri_sl"
        )
    }

    suspend fun setNeonTheme(preset: NeonThemePreset) {
        context.dataStore.edit { it[Keys.NEON_THEME] = preset.name }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setEqualizerState(preset: EqualizerPreset, bandsDb: List<Int>) {
        context.dataStore.edit {
            it[Keys.EQ_PRESET] = preset.name
            it[Keys.EQ_BANDS] = bandsDb.take(5).joinToString(",")
        }
    }

    suspend fun setBassBoost(strength: Int) {
        context.dataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    }

    suspend fun setVirtualizer(strength: Int) {
        context.dataStore.edit { it[Keys.VIRTUALIZER] = strength.coerceIn(0, 1000) }
    }

    suspend fun setLoudnessGain(gainMb: Int) {
        context.dataStore.edit { it[Keys.LOUDNESS_GAIN] = gainMb.coerceIn(0, 1200) }
    }

    suspend fun setPlayerVolume(volume: Float) {
        context.dataStore.edit { it[Keys.PLAYER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setVisualizerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VISUALIZER_ENABLED] = enabled }
    }

    suspend fun setCarModeDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAR_MODE] = enabled }
    }

    suspend fun setCompactGridMode(compact: Boolean) {
        context.dataStore.edit { it[Keys.COMPACT_GRID] = compact }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setWifiOnlyStreaming(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_STREAMING] = enabled }
    }

    suspend fun setAutoPauseOnNoisy(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PAUSE_NOISY] = enabled }
    }

    suspend fun addDataBytesUsed(deltaBytes: Long) {
        if (deltaBytes <= 0L) return
        context.dataStore.edit {
            val current = it[Keys.TOTAL_DATA_BYTES] ?: 0L
            it[Keys.TOTAL_DATA_BYTES] = current + deltaBytes
        }
    }

    suspend fun resetDataBytesUsed() {
        context.dataStore.edit { it[Keys.TOTAL_DATA_BYTES] = 0L }
    }

    suspend fun setDataLimit(enabled: Boolean, value: Int, unitMb: Boolean) {
        context.dataStore.edit {
            it[Keys.DATA_LIMIT_ENABLED] = enabled
            it[Keys.DATA_LIMIT_VALUE] = value.coerceAtLeast(1)
            it[Keys.DATA_LIMIT_UNIT_MB] = unitMb
        }
    }

    suspend fun setLowDataMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOW_DATA_MODE] = enabled }
    }

    suspend fun setLastStationId(stationId: String) {
        context.dataStore.edit { it[Keys.LAST_STATION_ID] = stationId }
    }
}
