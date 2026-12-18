package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EqualizerPreset
import com.example.data.model.NeonThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "helawave_prefs")

data class UserAudioPreferences(
    val neonTheme: NeonThemePreset = NeonThemePreset.CYAN_PURPLE,
    val eqEnabled: Boolean = true,
    val eqPreset: EqualizerPreset = EqualizerPreset.NORMAL,
    val eqBandsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 250, // 0..1000
    val loudnessGainMb: Int = 0, // 0..1200
    val visualizerEnabled: Boolean = true,
    val carModeDefault: Boolean = false,
    val lastStationId: String = "rangiri_sl"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val NEON_THEME = stringPreferencesKey("neon_theme")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val LOUDNESS_GAIN = intPreferencesKey("loudness_gain")
        val VISUALIZER_ENABLED = booleanPreferencesKey("visualizer_enabled")
        val CAR_MODE = booleanPreferencesKey("car_mode")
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
            loudnessGainMb = (prefs[Keys.LOUDNESS_GAIN] ?: 0).coerceIn(0, 1200),
            visualizerEnabled = prefs[Keys.VISUALIZER_ENABLED] ?: true,
            carModeDefault = prefs[Keys.CAR_MODE] ?: false,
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

    suspend fun setLoudnessGain(gainMb: Int) {
        context.dataStore.edit { it[Keys.LOUDNESS_GAIN] = gainMb.coerceIn(0, 1200) }
    }

    suspend fun setVisualizerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VISUALIZER_ENABLED] = enabled }
    }

    suspend fun setCarModeDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAR_MODE] = enabled }
    }

    suspend fun setLastStationId(stationId: String) {
        context.dataStore.edit { it[Keys.LAST_STATION_ID] = stationId }
    }
}
