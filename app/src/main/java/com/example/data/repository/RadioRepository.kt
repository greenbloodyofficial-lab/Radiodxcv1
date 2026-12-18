package com.example.data.repository

import com.example.data.local.HelaWaveDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.RadioDao
import com.example.data.local.UserAudioPreferences
import com.example.data.model.EqualizerPreset
import com.example.data.model.LocalAudioTrackEntity
import com.example.data.model.NeonThemePreset
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.ScheduledRecordingEntity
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
    val scheduledRecordingsFlow: Flow<List<ScheduledRecordingEntity>> = dao.observeScheduledRecordings()
    val localTracksFlow: Flow<List<LocalAudioTrackEntity>> = dao.observeLocalTracks()
    val preferencesFlow: Flow<UserAudioPreferences> = prefs.preferencesFlow

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            val existingById = dao.getAllStationsOnce().associateBy { it.id }
            for (curated in HelaWaveDatabase.curatedSinhalaBuddhistStations) {
                val old = existingById[curated.id]
                if (old == null) {
                    dao.upsertStation(curated)
                } else {
                    dao.upsertStation(
                        curated.copy(
                            isFavorite = old.isFavorite,
                            lastPlayedAt = old.lastPlayedAt,
                            artworkUrl = old.artworkUrl ?: curated.artworkUrl,
                            sortOrder = old.sortOrder
                        )
                    )
                }
            }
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
            var nextSort = (existing.maxOfOrNull { it.sortOrder } ?: 100) + 1

            for (dto in filtered) {
                val cleanUrl = dto.urlResolved.ifBlank { dto.url }.trim()
                val lowerUrl = cleanUrl.lowercase()
                if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) continue
                if (lowerUrl.contains("listen2myradio.com") ||
                    lowerUrl.endsWith(".html") ||
                    lowerUrl.endsWith(".php") ||
                    lowerUrl.endsWith(".pls") ||
                    lowerUrl.endsWith(".asx")
                ) {
                    continue
                }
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
                        val shouldReplacePrimary = matchedExisting.streamUrl.isBlank()
                        val updatedFallback = if (shouldReplacePrimary) {
                            matchedExisting.fallbackUrl
                        } else {
                            matchedExisting.fallbackUrl ?: cleanUrl
                        }
                        dao.upsertStation(
                            matchedExisting.copy(
                                streamUrl = if (shouldReplacePrimary) cleanUrl else matchedExisting.streamUrl,
                                fallbackUrl = updatedFallback,
                                artworkUrl = matchedExisting.artworkUrl ?: safeFavicon,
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
                        nameSinhala = dto.name.trim(),
                        subtitleSinhala = when (category) {
                            StationCategory.BUDDHIST -> "Sri Lanka Buddhist Live Stream"
                            StationCategory.NEWS_TALK -> "Sinhala News & Talk Radio"
                            else -> "Sri Lanka Sinhala FM Stream"
                        },
                        frequency = if (dto.bitrate > 0) "${dto.bitrate} kbps" else "Online",
                        categoryName = category.name,
                        streamUrl = cleanUrl,
                        artworkUrl = safeFavicon,
                        bitrateKbps = dto.bitrate.takeIf { it > 0 } ?: 128,
                        codec = dto.codec.ifBlank { "MP3" },
                        isFavorite = false,
                        isCustom = false,
                        sortOrder = nextSort++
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
            "lak fm", "sitha", "mihira", "kandurata", "rajarata", "classic",
            "parani", "radio plus", "kothmale", "v fm", "laksara", "freefm"
        )
        return includedKeywords.any { combined.contains(it) }
    }

    private fun inferCategory(dto: RadioBrowserStationDto): StationCategory {
        val combined = "${dto.name} ${dto.tags}".lowercase()
        return when {
            listOf("buddh", "dhamma", "dharma", "pirith", "rangiri", "shraddha", "lakviru", "waharaka", "damsara")
                .any { combined.contains(it) } -> StationCategory.BUDDHIST
            listOf("news", "neth", "lakhanda", "slbc", "talk", "swadeshiya", "kothmale")
                .any { combined.contains(it) } -> StationCategory.NEWS_TALK
            else -> StationCategory.SINHALA_MUSIC
        }
    }

    private fun namesMatch(localName: String, remoteName: String): Boolean {
        val l = localName.lowercase()
        val r = remoteName.lowercase()
        return when {
            l.contains("hiru") && r.contains("hiru") -> true
            l.contains("sirasa") && r.contains("sirasa") -> true
            l.contains("neth") && r.contains("neth") -> true
            l.contains("shaa") && r.contains("shaa") -> true
            l.contains("siyatha") && r.contains("siyatha") -> true
            l.contains("derana") && r.contains("derana") -> true
            l.contains("lakhanda") && r.contains("lakhanda") -> true
            l.contains("rangiri") && r.contains("rangiri") -> true
            l.contains("shraddha") && (r.contains("shraddha") || r.contains("lakviru")) -> true
            l.contains("buddhist") && r.contains("buddhist") -> true
            l.contains("waharaka") && r.contains("waharaka") -> true
            l.contains("shree") && r.contains("shree") -> true
            l.contains("sitha") && r.contains("sitha") -> true
            l.contains("ran fm") && r.contains("ran fm") -> true
            l.contains("city fm") && r.contains("city fm") -> true
            l.contains("y fm") && r.contains("y fm") -> true
            l.contains("rhythm") && r.contains("rhythm") -> true
            l.contains("slbc") && (r.contains("slbc") || r.contains("swadeshiya")) -> true
            l.contains("kandurata") && r.contains("kandurata") -> true
            l.contains("rajarata") && r.contains("rajarata") -> true
            l.contains("classic") && r.contains("classic") -> true
            l.contains("radio plus") && r.contains("radio plus") -> true
            l.contains("parani") && r.contains("parani") -> true
            l.contains("kothmale") && r.contains("kothmale") -> true
            l.contains("v fm") && r.contains("v fm") -> true
            l.contains("laksara") && r.contains("laksara") -> true
            l.contains("freefm") && r.contains("freefm") -> true
            else -> false
        }
    }

    suspend fun toggleFavorite(stationId: String) = withContext(Dispatchers.IO) {
        dao.toggleFavorite(stationId)
    }

    suspend fun markPlayed(stationId: String) = withContext(Dispatchers.IO) {
        dao.updateLastPlayed(stationId, System.currentTimeMillis())
        prefs.setLastStationId(stationId)
    }

    suspend fun updateStationArtwork(stationId: String, artworkUri: String?) = withContext(Dispatchers.IO) {
        dao.updateStationArtwork(stationId, artworkUri)
    }

    suspend fun moveStationInOrder(stationId: String, moveUp: Boolean) = withContext(Dispatchers.IO) {
        val current = dao.getAllStationsOnce().toMutableList()
        val idx = current.indexOfFirst { it.id == stationId }
        if (idx == -1) return@withContext
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in current.indices) return@withContext
        val item = current.removeAt(idx)
        current.add(targetIdx, item)
        dao.updateStationsOrder(current.map { it.id })
    }

    suspend fun addCustomStation(
        name: String,
        streamUrl: String,
        frequency: String,
        category: StationCategory,
        artworkUrl: String? = null
    ): StationEntity = withContext(Dispatchers.IO) {
        val minOrder = (dao.getAllStationsOnce().minOfOrNull { it.sortOrder } ?: 1) - 1
        val station = StationEntity(
            id = "custom_${UUID.randomUUID()}",
            nameSinhala = name.trim(),
            subtitleSinhala = "Custom User Stream",
            frequency = frequency.ifBlank { "Custom URL" },
            categoryName = category.name,
            streamUrl = streamUrl.trim(),
            artworkUrl = artworkUrl,
            isFavorite = true,
            isCustom = true,
            sortOrder = minOrder.coerceAtLeast(0)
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

    // Scheduled Auto-Recordings
    suspend fun saveScheduledRecording(item: ScheduledRecordingEntity): Int = withContext(Dispatchers.IO) {
        dao.upsertScheduledRecording(item).toInt()
    }

    suspend fun setScheduledRecordingEnabled(id: Int, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.setScheduledRecordingEnabled(id, enabled)
    }

    suspend fun deleteScheduledRecording(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteScheduledRecording(id)
    }

    suspend fun getScheduledRecordingById(id: Int): ScheduledRecordingEntity? = withContext(Dispatchers.IO) {
        dao.getScheduledRecordingById(id)
    }

    suspend fun getEnabledScheduledRecordings(): List<ScheduledRecordingEntity> = withContext(Dispatchers.IO) {
        dao.getEnabledScheduledRecordingsOnce()
    }

    // Recordings
    suspend fun saveRecording(clip: RecordedClipEntity): Long = withContext(Dispatchers.IO) {
        dao.insertRecording(clip)
    }

    suspend fun renameRecording(id: Int, newTitle: String) = withContext(Dispatchers.IO) {
        dao.renameRecording(id, newTitle)
    }

    suspend fun deleteRecording(clip: RecordedClipEntity) = withContext(Dispatchers.IO) {
        dao.deleteRecording(clip.id)
    }

    // Local Audio Tracks
    suspend fun addLocalTrack(track: LocalAudioTrackEntity): Long = withContext(Dispatchers.IO) {
        dao.insertLocalTrack(track)
    }

    suspend fun deleteLocalTrack(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteLocalTrack(id)
    }

    suspend fun setNeonTheme(preset: NeonThemePreset) = prefs.setNeonTheme(preset)
    suspend fun setEqEnabled(enabled: Boolean) = prefs.setEqEnabled(enabled)
    suspend fun setEqualizerState(preset: EqualizerPreset, bandsDb: List<Int>) =
        prefs.setEqualizerState(preset, bandsDb)
    suspend fun setBassBoost(strength: Int) = prefs.setBassBoost(strength)
    suspend fun setVirtualizer(strength: Int) = prefs.setVirtualizer(strength)
    suspend fun setLoudnessGain(gainMb: Int) = prefs.setLoudnessGain(gainMb)
    suspend fun setPlayerVolume(volume: Float) = prefs.setPlayerVolume(volume)
    suspend fun setVisualizerEnabled(enabled: Boolean) = prefs.setVisualizerEnabled(enabled)
    suspend fun setCarModeDefault(enabled: Boolean) = prefs.setCarModeDefault(enabled)
    suspend fun setCompactGridMode(compact: Boolean) = prefs.setCompactGridMode(compact)
    suspend fun setAutoReconnect(enabled: Boolean) = prefs.setAutoReconnect(enabled)
    suspend fun setWifiOnlyStreaming(enabled: Boolean) = prefs.setWifiOnlyStreaming(enabled)
    suspend fun setAutoPauseOnNoisy(enabled: Boolean) = prefs.setAutoPauseOnNoisy(enabled)
    suspend fun addDataBytesUsed(deltaBytes: Long) = prefs.addDataBytesUsed(deltaBytes)
    suspend fun resetDataBytesUsed() = prefs.resetDataBytesUsed()
    suspend fun setDataLimit(enabled: Boolean, value: Int, unitMb: Boolean) =
        prefs.setDataLimit(enabled, value, unitMb)
    suspend fun setLowDataMode(enabled: Boolean) = prefs.setLowDataMode(enabled)
}
