package com.example.data.repository

import com.example.data.local.HelaWaveDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.RadioDao
import com.example.data.local.UserAudioPreferences
import com.example.data.model.EqualizerPreset
import com.example.data.model.NeonThemePreset
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.example.data.remote.RadioBrowserApi
import com.example.data.remote.RadioBrowserStationDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class RadioRepository(
    private val dao: RadioDao,
    private val prefs: PreferencesRepository,
    private val api: RadioBrowserApi
) {
    val stationsFlow: Flow<List<StationEntity>> = dao.observeAllStations()
    val alarmsFlow: Flow<List<RadioAlarmEntity>> = dao.observeAlarms()
    val recordingsFlow: Flow<List<RecordedClipEntity>> = dao.observeRecordings()
    val preferencesFlow: Flow<UserAudioPreferences> = prefs.preferencesFlow

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            dao.insertStationsIgnore(HelaWaveDatabase.curatedSinhalaBuddhistStations)
        }
    }

    suspend fun syncSinhalaBuddhistDirectory(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val remote = api.getSriLankaStations()
            val filtered = remote.filter { isStrictlySinhalaOrBuddhist(it) }
            val existing = dao.getAllStationsOnce()
            val addedNames = mutableSetOf<String>()

            var updatedCount = 0
            val newStations = mutableListOf<StationEntity>()

            for (dto in filtered) {
                val cleanUrl = dto.urlResolved.ifBlank { dto.url }.trim()
                if (!cleanUrl.startsWith("http")) continue
                if (dto.lastCheckOk != 1) continue

                val safeFavicon = dto.favicon
                    ?.trim()
                    ?.takeIf { url ->
                        url.startsWith("https://") &&
                            !url.endsWith(".svg", ignoreCase = true) &&
                            !url.endsWith(".ico", ignoreCase = true)
                    }

                val matchedExisting = existing.firstOrNull { local ->
                    namesMatch(local.nameSinhala, dto.name)
                }

                if (matchedExisting != null) {
                    if (!matchedExisting.isCustom && matchedExisting.streamUrl != cleanUrl) {
                        dao.upsertStation(
                            matchedExisting.copy(
                                fallbackUrl = matchedExisting.streamUrl,
                                streamUrl = cleanUrl,
                                artworkUrl = safeFavicon ?: matchedExisting.artworkUrl,
                                bitrateKbps = dto.bitrate.takeIf { it > 0 } ?: matchedExisting.bitrateKbps,
                                codec = dto.codec.ifBlank { matchedExisting.codec }
                            )
                        )
                        updatedCount++
                    }
                } else {
                    val normalizedKey = dto.name.lowercase().replace(Regex("[^a-z0-9]"), "")
                    if (normalizedKey.isBlank() || !addedNames.add(normalizedKey)) continue
                    if (existing.any { it.nameSinhala.lowercase().contains(dto.name.lowercase().take(6)) }) continue

                    val category = inferCategory(dto)
                    newStations += StationEntity(
                        id = "rb_${dto.stationUuid.ifBlank { UUID.randomUUID().toString() }}",
                        nameSinhala = localizeCommonStationName(dto.name.trim()),
                        subtitleSinhala = when (category) {
                            StationCategory.BUDDHIST -> "ශ්‍රී ලංකා බෞද්ධ සජීවී විකාශය"
                            StationCategory.NEWS_TALK -> "සිංහල ප්‍රවෘත්ති සහ සාකච්ඡා"
                            else -> "ශ්‍රී ලංකා සිංහල FM විකාශය"
                        },
                        frequency = if (dto.bitrate > 0) "${dto.bitrate} kbps" else "ඔන්ලයින්",
                        categoryName = category.name,
                        streamUrl = cleanUrl,
                        artworkUrl = safeFavicon,
                        bitrateKbps = dto.bitrate.takeIf { it > 0 } ?: 128,
                        codec = dto.codec.ifBlank { "MP3" },
                        isFavorite = false,
                        isCustom = false,
                        sortOrder = 200
                    )
                }
            }

            if (newStations.isNotEmpty()) {
                dao.insertStationsIgnore(newStations)
                updatedCount += newStations.size
            }
            updatedCount
        }
    }

    private fun isStrictlySinhalaOrBuddhist(dto: RadioBrowserStationDto): Boolean {
        val combined = "${dto.name} ${dto.tags} ${dto.language}".lowercase()
        val excludedKeywords = listOf(
            "tamil", "sooriyan", "shakthi", "capital fm", "vasantham", "thendral",
            "gold fm", "sun fm", "yes fm", "kiss fm", "t-fm", "lite fm", "fox ",
            "english", "hindi", "arabic", "islam", "christian", "gospel", "catholic"
        )
        if (excludedKeywords.any { combined.contains(it) }) return false

        val includedKeywords = listOf(
            "sinhala", "buddhist", "buddhism", "dhamma", "dharma", "pirith",
            "hiru", "sirasa", "neth", "shaa", "siyatha", "derana", "lakhanda",
            "rangiri", "shraddha", "lakviru", "waharaka", "damsara", "shree",
            "ran fm", "y fm", "city fm", "rhythm", "slbc", "swadeshiya", "welanda",
            "lak fm", "sitha", "mihira"
        )
        return includedKeywords.any { combined.contains(it) }
    }

    private fun inferCategory(dto: RadioBrowserStationDto): StationCategory {
        val combined = "${dto.name} ${dto.tags}".lowercase()
        return when {
            listOf("buddh", "dhamma", "dharma", "pirith", "rangiri", "shraddha", "lakviru", "waharaka", "damsara")
                .any { combined.contains(it) } -> StationCategory.BUDDHIST
            listOf("news", "neth", "lakhanda", "slbc", "talk", "swadeshiya")
                .any { combined.contains(it) } -> StationCategory.NEWS_TALK
            else -> StationCategory.SINHALA_MUSIC
        }
    }

    private fun namesMatch(sinhalaName: String, remoteName: String): Boolean {
        val r = remoteName.lowercase()
        return when {
            sinhalaName.contains("හිරු") && r.contains("hiru") -> true
            sinhalaName.contains("සිරස") && r.contains("sirasa") -> true
            sinhalaName.contains("නෙත්") && r.contains("neth") -> true
            sinhalaName.contains("ෂා") && r.contains("shaa") -> true
            sinhalaName.contains("සියත") && r.contains("siyatha") -> true
            sinhalaName.contains("දෙරණ") && r.contains("derana") -> true
            sinhalaName.contains("ලක්හඬ") && r.contains("lakhanda") -> true
            sinhalaName.contains("රංගිරි") && r.contains("rangiri") -> true
            sinhalaName.contains("ශ්‍රද්ධා") && (r.contains("shraddha") || r.contains("lakviru")) -> true
            sinhalaName.contains("බුඩිස්ට්") && r.contains("buddhist") -> true
            sinhalaName.contains("වහරක") && r.contains("waharaka") -> true
            sinhalaName.contains("ශ්‍රී FM") && r.contains("shree") -> true
            else -> false
        }
    }

    private fun localizeCommonStationName(raw: String): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("sitha") -> "සිත FM ($raw)"
            lower.contains("ran fm") -> "රන් FM ($raw)"
            lower.contains("city fm") -> "සිටි FM ($raw)"
            lower.contains("rhythm") -> "රිදම් FM ($raw)"
            lower.contains("y fm") -> "Y FM ($raw)"
            lower.contains("buddhist") -> "බෞද්ධ ගුවන්විදුලිය ($raw)"
            else -> raw
        }
    }

    suspend fun toggleFavorite(stationId: String) = withContext(Dispatchers.IO) {
        dao.toggleFavorite(stationId)
    }

    suspend fun markPlayed(stationId: String) = withContext(Dispatchers.IO) {
        dao.updateLastPlayed(stationId, System.currentTimeMillis())
        prefs.setLastStationId(stationId)
    }

    suspend fun addCustomStation(
        name: String,
        streamUrl: String,
        frequency: String,
        category: StationCategory
    ): StationEntity = withContext(Dispatchers.IO) {
        val station = StationEntity(
            id = "custom_${UUID.randomUUID()}",
            nameSinhala = name.trim(),
            subtitleSinhala = "පරිශීලක අභිරුචි නාලිකාව",
            frequency = frequency.ifBlank { "අභිරුචි URL" },
            categoryName = category.name,
            streamUrl = streamUrl.trim(),
            isFavorite = true,
            isCustom = true,
            sortOrder = 50
        )
        dao.upsertStation(station)
        station
    }

    suspend fun deleteCustomStation(stationId: String) = withContext(Dispatchers.IO) {
        dao.deleteCustomStation(stationId)
    }

    suspend fun getStationById(id: String): StationEntity? = withContext(Dispatchers.IO) {
        dao.getStationById(id)
    }

    // Alarms
    suspend fun saveAlarm(alarm: RadioAlarmEntity): Int = withContext(Dispatchers.IO) {
        dao.upsertAlarm(alarm).toInt()
    }

    suspend fun setAlarmEnabled(id: Int, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.setAlarmEnabled(id, enabled)
    }

    suspend fun deleteAlarm(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteAlarm(id)
    }

    suspend fun getAlarmById(id: Int): RadioAlarmEntity? = withContext(Dispatchers.IO) {
        dao.getAlarmById(id)
    }

    suspend fun getEnabledAlarms(): List<RadioAlarmEntity> = withContext(Dispatchers.IO) {
        dao.getEnabledAlarmsOnce()
    }

    // Recordings
    suspend fun saveRecording(clip: RecordedClipEntity): Long = withContext(Dispatchers.IO) {
        dao.insertRecording(clip)
    }

    suspend fun renameRecording(id: Int, newTitle: String) = withContext(Dispatchers.IO) {
        dao.renameRecording(id, newTitle)
    }

    suspend fun deleteRecording(clip: RecordedClipEntity) = withContext(Dispatchers.IO) {
        runCatching { java.io.File(clip.filePath).delete() }
        dao.deleteRecording(clip.id)
    }

    // Preferences
    suspend fun setNeonTheme(preset: NeonThemePreset) = prefs.setNeonTheme(preset)
    suspend fun setEqEnabled(enabled: Boolean) = prefs.setEqEnabled(enabled)
    suspend fun setEqualizerState(preset: EqualizerPreset, bandsDb: List<Int>) =
        prefs.setEqualizerState(preset, bandsDb)
    suspend fun setBassBoost(strength: Int) = prefs.setBassBoost(strength)
    suspend fun setLoudnessGain(gainMb: Int) = prefs.setLoudnessGain(gainMb)
    suspend fun setVisualizerEnabled(enabled: Boolean) = prefs.setVisualizerEnabled(enabled)
    suspend fun setCarModeDefault(enabled: Boolean) = prefs.setCarModeDefault(enabled)
}
