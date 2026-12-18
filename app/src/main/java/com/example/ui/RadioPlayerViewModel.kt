package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HelaWaveApp
import com.example.alarm.RadioAlarmScheduler
import com.example.data.local.UserAudioPreferences
import com.example.data.model.EqualizerPreset
import com.example.data.model.NeonThemePreset
import com.example.data.model.PlaybackStatus
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.example.player.LivePlaybackSnapshot
import com.example.player.PlaybackStateBus
import com.example.player.RadioPlaybackService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class StationFilter(val label: String) {
    ALL("සියල්ල"),
    BUDDHIST("බෞද්ධ"),
    SINHALA_MUSIC("සිංහල ගීත"),
    NEWS_TALK("ප්‍රවෘත්ති"),
    FAVORITES("ප්‍රියතම"),
    CUSTOM("මගේ නාලිකා")
}

data class RadioMainUiState(
    val stations: List<StationEntity> = emptyList(),
    val filteredStations: List<StationEntity> = emptyList(),
    val recentStations: List<StationEntity> = emptyList(),
    val selectedFilter: StationFilter = StationFilter.ALL,
    val searchQuery: String = "",
    val alarms: List<RadioAlarmEntity> = emptyList(),
    val recordings: List<RecordedClipEntity> = emptyList(),
    val preferences: UserAudioPreferences = UserAudioPreferences(),
    val playback: LivePlaybackSnapshot = LivePlaybackSnapshot(),
    val isSyncingDirectory: Boolean = false,
    val toastMessage: String? = null
)

class RadioPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HelaWaveApp
    private val repository = app.radioRepository

    private val _selectedFilter = MutableStateFlow(StationFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _isSyncing = MutableStateFlow(false)
    private val _toastMessage = MutableStateFlow<String?>(null)

    val spectrumBars: StateFlow<List<Float>> = PlaybackStateBus.spectrumBars

    private val baseFlow = combine(
        repository.stationsFlow,
        _selectedFilter,
        _searchQuery,
        repository.preferencesFlow,
        PlaybackStateBus.snapshot
    ) { stations, filter, query, prefs, playback ->
        val filtered = stations.filter { station ->
            val matchesFilter = when (filter) {
                StationFilter.ALL -> true
                StationFilter.BUDDHIST -> station.category == StationCategory.BUDDHIST
                StationFilter.SINHALA_MUSIC -> station.category == StationCategory.SINHALA_MUSIC
                StationFilter.NEWS_TALK -> station.category == StationCategory.NEWS_TALK
                StationFilter.FAVORITES -> station.isFavorite
                StationFilter.CUSTOM -> station.isCustom
            }
            val q = query.trim()
            val matchesSearch = q.isEmpty() ||
                station.nameSinhala.contains(q, ignoreCase = true) ||
                station.subtitleSinhala.contains(q, ignoreCase = true) ||
                station.frequency.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
        }

        val recent = stations
            .filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }
            .take(5)

        val resolvedPlayback = if (playback.activeStation == null && !playback.isPlayingClip) {
            val fallbackStation = stations.firstOrNull { it.id == prefs.lastStationId }
                ?: stations.firstOrNull()
            playback.copy(activeStation = fallbackStation)
        } else {
            playback
        }

        RadioMainUiState(
            stations = stations,
            filteredStations = filtered,
            recentStations = recent,
            selectedFilter = filter,
            searchQuery = query,
            preferences = prefs,
            playback = resolvedPlayback
        )
    }

    val uiState: StateFlow<RadioMainUiState> = combine(
        baseFlow,
        repository.alarmsFlow,
        repository.recordingsFlow,
        _isSyncing,
        _toastMessage
    ) { base, alarms, recordings, syncing, toast ->
        base.copy(
            alarms = alarms,
            recordings = recordings,
            isSyncingDirectory = syncing,
            toastMessage = toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RadioMainUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Quietly enrich Sinhala/Buddhist directory on startup if network is available
            repository.syncSinhalaBuddhistDirectory()
        }
    }

    fun selectFilter(filter: StationFilter) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun playStation(station: StationEntity) {
        RadioPlaybackService.playStation(app, station.id)
    }

    fun togglePlayPause() {
        val current = uiState.value.playback
        if (current.status == PlaybackStatus.IDLE && current.activeStation != null) {
            RadioPlaybackService.playStation(app, current.activeStation.id)
        } else {
            RadioPlaybackService.togglePlayPause(app)
        }
    }

    fun playNextStation() {
        val list = uiState.value.filteredStations.ifEmpty { uiState.value.stations }
        if (list.isEmpty()) return
        val currentId = uiState.value.playback.activeStation?.id
        val idx = list.indexOfFirst { it.id == currentId }
        val next = list[(idx + 1).mod(list.size)]
        playStation(next)
    }

    fun playPreviousStation() {
        val list = uiState.value.filteredStations.ifEmpty { uiState.value.stations }
        if (list.isEmpty()) return
        val currentId = uiState.value.playback.activeStation?.id
        val idx = list.indexOfFirst { it.id == currentId }
        val prev = list[(idx - 1).mod(list.size)]
        playStation(prev)
    }

    fun toggleFavorite(stationId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(stationId)
        }
    }

    fun syncDirectory() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.syncSinhalaBuddhistDirectory()
            _isSyncing.value = false
            _toastMessage.value = result.fold(
                onSuccess = { count ->
                    if (count > 0) "නාලිකා $count ක් යාවත්කාලීන කරන ලදී"
                    else "සියලුම සිංහල සහ බෞද්ධ නාලිකා යාවත්කාලීනයි"
                },
                onFailure = {
                    "නාලිකා යාවත්කාලීන කිරීමට අන්තර්ජාලය පරීක්ෂා කරන්න"
                }
            )
        }
    }

    fun addCustomStation(
        name: String,
        url: String,
        frequency: String,
        category: StationCategory
    ) {
        viewModelScope.launch {
            val cleanUrl = url.trim()
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                _toastMessage.value = "කරුණාකර වලංගු http:// හෝ https:// URL එකක් ඇතුළත් කරන්න"
                return@launch
            }
            val added = repository.addCustomStation(name, cleanUrl, frequency, category)
            _toastMessage.value = "${added.nameSinhala} එකතු කරන ලදී"
            playStation(added)
        }
    }

    fun deleteCustomStation(stationId: String) {
        viewModelScope.launch {
            repository.deleteCustomStation(stationId)
            _toastMessage.value = "අභිරුචි නාලිකාව ඉවත් කරන ලදී"
        }
    }

    // Recording
    fun toggleRecording() {
        val snap = uiState.value.playback
        if (snap.isRecording) {
            app.streamRecorderManager.stopRecording()
            _toastMessage.value = "පටිගත කිරීම සුරකින ලදී"
        } else {
            val station = snap.activeStation
            if (station == null) {
                _toastMessage.value = "පටිගත කිරීමට පෙර නාලිකාවක් තෝරන්න"
                return
            }
            app.streamRecorderManager.startRecording(station)
            _toastMessage.value = "${station.nameSinhala} සජීවීව පටිගත වෙමින් පවතී"
        }
    }

    fun playRecording(clip: RecordedClipEntity) {
        RadioPlaybackService.playClip(app, clip.filePath, clip.title)
    }

    fun renameRecording(clip: RecordedClipEntity, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameRecording(clip.id, newTitle.trim())
        }
    }

    fun deleteRecording(clip: RecordedClipEntity) {
        viewModelScope.launch {
            repository.deleteRecording(clip)
            _toastMessage.value = "පටිගත කිරීම මකා දමන ලදී"
        }
    }

    fun createShareRecordingIntent(clip: RecordedClipEntity): Intent? {
        val file = File(clip.filePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, clip.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createShareStationIntent(station: StationEntity): Intent {
        val text = "හෙළවේව් FM හරහා ${station.nameSinhala} (${station.frequency}) සජීවීව අසන්න!\n${station.streamUrl}"
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    // Sleep timer
    fun startSleepTimer(minutes: Int) {
        app.sleepTimerController.start(minutes)
        _toastMessage.value = "මිනිත්තු $minutes කින් රේඩියෝව ස්වයංක්‍රීයව නතර වේ"
    }

    fun cancelSleepTimer() {
        app.sleepTimerController.cancel()
        _toastMessage.value = "නින්ද කාල ගණකය අවලංගු කරන ලදී"
    }

    // Alarms
    fun addOrUpdateAlarm(
        station: StationEntity,
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        label: String
    ) {
        viewModelScope.launch {
            val entity = RadioAlarmEntity(
                stationId = station.id,
                stationName = station.nameSinhala,
                hour = hour,
                minute = minute,
                repeatDaysMask = repeatDaysMask,
                isEnabled = true,
                labelSinhala = label.ifBlank { "උදෑසන රේඩියෝ එලාමය" }
            )
            val id = repository.saveAlarm(entity)
            RadioAlarmScheduler.schedule(app, entity.copy(id = id))
            _toastMessage.value = String.format(
                "%02d:%02d සඳහා %s එලාමය සකසන ලදී",
                hour,
                minute,
                station.nameSinhala
            )
        }
    }

    fun toggleAlarm(alarm: RadioAlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAlarmEnabled(alarm.id, enabled)
            if (enabled) {
                RadioAlarmScheduler.schedule(app, alarm.copy(isEnabled = true))
            } else {
                RadioAlarmScheduler.cancel(app, alarm.id)
            }
        }
    }

    fun deleteAlarm(alarm: RadioAlarmEntity) {
        viewModelScope.launch {
            RadioAlarmScheduler.cancel(app, alarm.id)
            repository.deleteAlarm(alarm.id)
            _toastMessage.value = "එලාමය ඉවත් කරන ලදී"
        }
    }

    // Audio FX & Theme Preferences
    fun setNeonTheme(preset: NeonThemePreset) {
        viewModelScope.launch { repository.setNeonTheme(preset) }
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setEqEnabled(enabled) }
    }

    fun selectEqPreset(preset: EqualizerPreset) {
        viewModelScope.launch {
            repository.setEqualizerState(preset, preset.bandOffsetsDb)
        }
    }

    fun updateEqBand(bandIndex: Int, dbValue: Int) {
        viewModelScope.launch {
            val current = uiState.value.preferences.eqBandsDb.toMutableList()
            if (bandIndex in current.indices) {
                current[bandIndex] = dbValue.coerceIn(-12, 12)
                repository.setEqualizerState(EqualizerPreset.CUSTOM, current)
            }
        }
    }

    fun setBassBoost(strength: Int) {
        viewModelScope.launch { repository.setBassBoost(strength) }
    }

    fun setLoudnessGain(gainMb: Int) {
        viewModelScope.launch { repository.setLoudnessGain(gainMb) }
    }

    fun setVisualizerEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setVisualizerEnabled(enabled) }
    }

    fun setCarModeDefault(enabled: Boolean) {
        viewModelScope.launch { repository.setCarModeDefault(enabled) }
    }
}
