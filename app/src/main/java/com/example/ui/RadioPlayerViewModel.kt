package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.HelaWaveApp
import com.example.alarm.RadioAlarmScheduler
import com.example.alarm.ScheduledRecordingScheduler
import com.example.data.local.UserAudioPreferences
import com.example.data.model.DhammaProgramSlot
import com.example.data.model.EqualizerPreset
import com.example.data.model.LocalAudioTrackEntity
import com.example.data.model.NeonThemePreset
import com.example.data.model.PlaybackStatus
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.ScheduledRecordingEntity
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.example.player.ClipPlaybackState
import com.example.player.LivePlaybackSnapshot
import com.example.player.PlaybackStateBus
import com.example.player.RadioPlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class StationFilter(val label: String) {
    ALL("All"),
    BUDDHIST("Buddhist"),
    SINHALA_MUSIC("Sinhala Music"),
    NEWS_TALK("News & Talk"),
    FAVORITES("Favorites"),
    CUSTOM("Custom")
}

data class RadioMainUiState(
    val stations: List<StationEntity> = emptyList(),
    val filteredStations: List<StationEntity> = emptyList(),
    val recentStations: List<StationEntity> = emptyList(),
    val selectedFilter: StationFilter = StationFilter.ALL,
    val searchQuery: String = "",
    val alarms: List<RadioAlarmEntity> = emptyList(),
    val scheduledRecordings: List<ScheduledRecordingEntity> = emptyList(),
    val recordings: List<RecordedClipEntity> = emptyList(),
    val localTracks: List<LocalAudioTrackEntity> = emptyList(),
    val preferences: UserAudioPreferences = UserAudioPreferences(),
    val playback: LivePlaybackSnapshot = LivePlaybackSnapshot(),
    val clipPlayback: ClipPlaybackState = ClipPlaybackState(),
    val isSyncingDirectory: Boolean = false,
    val toastMessage: String? = null
)

private data class ExtraCollections(
    val alarms: List<RadioAlarmEntity>,
    val scheduledRecordings: List<ScheduledRecordingEntity>,
    val recordings: List<RecordedClipEntity>,
    val localTracks: List<LocalAudioTrackEntity>
)

class RadioPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HelaWaveApp
    private val repository = app.radioRepository

    private val _selectedFilter = MutableStateFlow(StationFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _isSyncing = MutableStateFlow(false)
    private val _toastMessage = MutableStateFlow<String?>(null)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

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
            .take(6)

        val resolvedPlayback = if (playback.activeStation == null) {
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

    private val collectionsFlow = combine(
        repository.alarmsFlow,
        repository.scheduledRecordingsFlow,
        repository.recordingsFlow,
        repository.localTracksFlow
    ) { alarms, schedRecs, recordings, tracks ->
        ExtraCollections(alarms, schedRecs, recordings, tracks)
    }

    val uiState: StateFlow<RadioMainUiState> = combine(
        baseFlow,
        collectionsFlow,
        app.clipPlayerManager.state,
        combine(_isSyncing, _toastMessage) { syncing, toast -> syncing to toast }
    ) { base, collections, clipState, statusPair ->
        base.copy(
            alarms = collections.alarms,
            scheduledRecordings = collections.scheduledRecordings,
            recordings = collections.recordings,
            localTracks = collections.localTracks,
            clipPlayback = clipState,
            isSyncingDirectory = statusPair.first,
            toastMessage = statusPair.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RadioMainUiState()
    )

    init {
        connectMediaController()
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.syncSinhalaBuddhistDirectory()
        }
    }

    private fun ensureMediaControllerConnected() {
        if (mediaController?.isConnected == true) return
        val existing = controllerFuture
        if (existing != null && !existing.isDone) return
        existing?.let { MediaController.releaseFuture(it) }
        connectMediaController()
    }

    private fun connectMediaController() {
        val token = SessionToken(app, ComponentName(app, RadioPlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    mediaController = future.get()
                }
            },
            ContextCompat.getMainExecutor(app)
        )
    }

    override fun onCleared() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
        super.onCleared()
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
        app.clipPlayerManager.stopClip()
        ensureMediaControllerConnected()
        val ctrl = mediaController
        if (ctrl != null && ctrl.isConnected) {
            val args = Bundle().apply {
                putString(RadioPlaybackService.EXTRA_STATION_ID, station.id)
            }
            ctrl.sendCustomCommand(
                SessionCommand(RadioPlaybackService.CMD_PLAY_STATION, Bundle.EMPTY),
                args
            )
        } else {
            RadioPlaybackService.playStationFromBackground(app, station.id)
        }
    }

    fun playStationById(stationId: String) {
        val found = uiState.value.stations.firstOrNull { it.id == stationId }
        if (found != null) {
            playStation(found)
        } else {
            viewModelScope.launch {
                repository.getStationById(stationId)?.let { playStation(it) }
            }
        }
    }

    fun togglePlayPause() {
        app.clipPlayerManager.stopClip()
        ensureMediaControllerConnected()
        val ctrl = mediaController
        val current = uiState.value.playback
        val isActive = current.status == PlaybackStatus.PLAYING ||
            current.status == PlaybackStatus.BUFFERING ||
            (ctrl?.isConnected == true && (ctrl.isPlaying || ctrl.playWhenReady))

        if (isActive) {
            if (ctrl != null && ctrl.isConnected) {
                ctrl.sendCustomCommand(
                    SessionCommand(RadioPlaybackService.CMD_PAUSE, Bundle.EMPTY),
                    Bundle.EMPTY
                )
                ctrl.pause()
            } else {
                PlaybackStateBus.onPauseRequested?.invoke()
            }
        } else {
            if (ctrl != null && ctrl.isConnected) {
                ctrl.sendCustomCommand(
                    SessionCommand(RadioPlaybackService.CMD_RESUME, Bundle.EMPTY),
                    Bundle.EMPTY
                )
            } else if (current.activeStation != null) {
                playStation(current.activeStation)
            }
        }
    }

    fun reconnectStream() {
        val ctrl = mediaController
        if (ctrl != null && ctrl.isConnected) {
            ctrl.sendCustomCommand(
                SessionCommand(RadioPlaybackService.CMD_RECONNECT, Bundle.EMPTY),
                Bundle.EMPTY
            )
            _toastMessage.value = "Reconnecting live stream..."
        } else {
            uiState.value.playback.activeStation?.let { playStation(it) }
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

    fun playRandomStation() {
        val list = uiState.value.filteredStations.ifEmpty { uiState.value.stations }
        if (list.isEmpty()) return
        val currentId = uiState.value.playback.activeStation?.id
        val candidates = list.filter { it.id != currentId }.ifEmpty { list }
        playStation(candidates.random())
    }

    fun toggleFavorite(stationId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(stationId)
        }
    }

    fun moveStation(stationId: String, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveStationInOrder(stationId, moveUp)
        }
    }

    fun setStationArtworkFromPicker(stationId: String, pickedUri: Uri) {
        viewModelScope.launch {
            val savedPath = copyLogoToInternalStorage(pickedUri)
            if (savedPath != null) {
                repository.updateStationArtwork(stationId, savedPath)
                _toastMessage.value = "Channel logo updated"
            } else {
                _toastMessage.value = "Could not load selected image"
            }
        }
    }

    private suspend fun copyLogoToInternalStorage(pickedUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(app.filesDir, "station_logos").apply { mkdirs() }
            val dest = File(dir, "logo_${UUID.randomUUID()}.jpg")
            app.contentResolver.openInputStream(pickedUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    fun syncDirectory() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.syncSinhalaBuddhistDirectory()
            _isSyncing.value = false
            _toastMessage.value = result.fold(
                onSuccess = { count ->
                    if (count > 0) "Synced $count Sinhala & Buddhist channels"
                    else "All Sri Lankan channels are up to date"
                },
                onFailure = {
                    "Check your internet connection to sync channels"
                }
            )
        }
    }

    fun addCustomStation(
        name: String,
        url: String,
        frequency: String,
        category: StationCategory,
        pickedLogoUri: Uri? = null
    ) {
        viewModelScope.launch {
            val cleanUrl = url.trim()
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                _toastMessage.value = "Please enter a valid http:// or https:// stream URL"
                return@launch
            }
            val savedLogo = pickedLogoUri?.let { copyLogoToInternalStorage(it) }
            val added = repository.addCustomStation(name, cleanUrl, frequency, category, savedLogo)
            _toastMessage.value = "${added.nameSinhala} added to My Channels"
            playStation(added)
        }
    }

    fun deleteCustomStation(stationId: String) {
        viewModelScope.launch {
            repository.deleteCustomStation(stationId)
            _toastMessage.value = "Custom channel removed"
        }
    }

    // Live Stream Recording -> Downloads/Radio
    fun toggleRecording() {
        val snap = uiState.value.playback
        if (snap.isRecording) {
            app.streamRecorderManager.stopRecording()
            _toastMessage.value = "Recording saved to Downloads/Radio"
        } else {
            val station = snap.activeStation
            if (station == null) {
                _toastMessage.value = "Select a radio channel before recording"
                return
            }
            app.streamRecorderManager.startRecording(station)
            _toastMessage.value = "Recording ${station.nameSinhala} to Downloads/Radio..."
        }
    }

    // Scheduled Auto-Recordings
    fun addScheduledRecording(
        station: StationEntity,
        hour: Int,
        minute: Int,
        durationMinutes: Int,
        repeatDaysMask: Int,
        label: String
    ) {
        viewModelScope.launch {
            val entity = ScheduledRecordingEntity(
                stationId = station.id,
                stationName = station.nameSinhala,
                hour = hour,
                minute = minute,
                durationMinutes = durationMinutes.coerceIn(5, 240),
                repeatDaysMask = repeatDaysMask,
                isEnabled = true,
                label = label.ifBlank { "Scheduled Recording" }
            )
            val id = repository.saveScheduledRecording(entity)
            ScheduledRecordingScheduler.schedule(app, entity.copy(id = id))
            _toastMessage.value = String.format(
                "Auto-Record scheduled %02d:%02d (%dm) • %s",
                hour,
                minute,
                durationMinutes,
                station.nameSinhala
            )
        }
    }

    fun scheduleDhammaProgramAutoRecord(slot: DhammaProgramSlot) {
        viewModelScope.launch {
            val station = repository.getStationById(slot.stationId)
                ?: uiState.value.stations.firstOrNull()
                ?: return@launch
            addScheduledRecording(
                station = station,
                hour = slot.hour,
                minute = slot.minute,
                durationMinutes = slot.durationMinutes,
                repeatDaysMask = 0b1111111,
                label = slot.title
            )
        }
    }

    fun setDhammaProgramAlarm(slot: DhammaProgramSlot) {
        viewModelScope.launch {
            val station = repository.getStationById(slot.stationId)
                ?: uiState.value.stations.firstOrNull()
                ?: return@launch
            addOrUpdateAlarm(
                station = station,
                hour = slot.hour,
                minute = slot.minute,
                repeatDaysMask = 0b1111111,
                label = slot.title
            )
        }
    }

    fun toggleScheduledRecording(item: ScheduledRecordingEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setScheduledRecordingEnabled(item.id, enabled)
            if (enabled) {
                ScheduledRecordingScheduler.schedule(app, item.copy(isEnabled = true))
            } else {
                ScheduledRecordingScheduler.cancel(app, item.id)
            }
        }
    }

    fun deleteScheduledRecording(item: ScheduledRecordingEntity) {
        viewModelScope.launch {
            ScheduledRecordingScheduler.cancel(app, item.id)
            repository.deleteScheduledRecording(item.id)
            _toastMessage.value = "Scheduled recording deleted"
        }
    }

    // Local MP3 / Pirith File Player (Zero-permission SAF)
    fun importLocalAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var addedCount = 0
            withContext(Dispatchers.IO) {
                uris.forEach { uri ->
                    runCatching {
                        app.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val meta = extractAudioMetadata(uri)
                    repository.addLocalTrack(
                        LocalAudioTrackEntity(
                            title = meta.first,
                            artist = meta.second,
                            contentUri = uri.toString(),
                            durationMs = meta.third
                        )
                    )
                    addedCount++
                }
            }
            _toastMessage.value = "Added $addedCount local audio file(s) to library"
        }
    }

    private fun extractAudioMetadata(uri: Uri): Triple<String, String, Long> {
        var displayName = "Local Audio Track"
        runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx)
                                ?.substringBeforeLast('.')
                                ?: displayName
                        }
                    }
                }
        }

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(app, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: displayName
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Local MP3 / Pirith"
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            Triple(title, artist, durationMs)
        } catch (_: Exception) {
            Triple(displayName, "Local Audio", 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun playLocalTrack(track: LocalAudioTrackEntity) {
        app.clipPlayerManager.playLocalTrack(track, uiState.value.localTracks)
    }

    fun playNextLocalTrack() {
        app.clipPlayerManager.playNextLocalTrack()
    }

    fun playPreviousLocalTrack() {
        app.clipPlayerManager.playPreviousLocalTrack()
    }

    fun deleteLocalTrack(track: LocalAudioTrackEntity) {
        viewModelScope.launch {
            if (uiState.value.clipPlayback.activeTrackId == track.id) {
                app.clipPlayerManager.stopClip()
            }
            repository.deleteLocalTrack(track.id)
            _toastMessage.value = "Removed from local audio library"
        }
    }

    // Independent Recorded Clip Player controls
    fun playRecording(clip: RecordedClipEntity) {
        app.clipPlayerManager.playClip(clip)
    }

    fun toggleClipPlayPause() {
        app.clipPlayerManager.togglePlayPause()
    }

    fun seekClipTo(positionMs: Long) {
        app.clipPlayerManager.seekTo(positionMs)
    }

    fun seekClipBy(deltaMs: Long) {
        app.clipPlayerManager.seekBy(deltaMs)
    }

    fun stopClipAndResumeRadio() {
        app.clipPlayerManager.stopClip()
        uiState.value.playback.activeStation?.let { playStation(it) }
    }

    fun stopClipOnly() {
        app.clipPlayerManager.stopClip()
    }

    fun renameRecording(clip: RecordedClipEntity, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameRecording(clip.id, newTitle.trim())
            _toastMessage.value = "Recording renamed"
        }
    }

    fun deleteRecording(clip: RecordedClipEntity) {
        viewModelScope.launch {
            if (uiState.value.clipPlayback.activeClipId == clip.id) {
                app.clipPlayerManager.stopClip()
            }
            runCatching {
                if (clip.filePath.startsWith("content://")) {
                    app.contentResolver.delete(Uri.parse(clip.filePath), null, null)
                } else {
                    val path = clip.filePath.removePrefix("file://")
                    File(path).delete()
                }
            }
            repository.deleteRecording(clip)
            _toastMessage.value = "Recording deleted"
        }
    }

    fun createShareRecordingIntent(clip: RecordedClipEntity): Intent? {
        val uri = if (clip.filePath.startsWith("content://")) {
            Uri.parse(clip.filePath)
        } else {
            val file = File(clip.filePath.removePrefix("file://"))
            if (!file.exists()) return null
            FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, clip.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createShareStationIntent(station: StationEntity): Intent {
        val text = "Listen to ${station.nameSinhala} (${station.frequency}) live on DXCRADIO!\n${station.streamUrl}"
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    // Sleep timer (Custom Hours + Minutes)
    fun startSleepTimer(totalMinutes: Int) {
        if (totalMinutes <= 0) {
            _toastMessage.value = "Select at least 1 minute for the sleep timer"
            return
        }
        app.sleepTimerController.start(totalMinutes)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        val label = when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
        _toastMessage.value = "Sleep timer set for $label (with smooth fade-out)"
    }

    fun addSleepMinutes(extraMinutes: Int) {
        val currentSec = uiState.value.playback.sleepTimerRemainingSec ?: 0
        val newTotalMin = ((currentSec + extraMinutes * 60) / 60).coerceAtLeast(1)
        startSleepTimer(newTotalMin)
    }

    fun cancelSleepTimer() {
        app.sleepTimerController.cancel()
        _toastMessage.value = "Sleep timer cancelled"
    }

    // Wake-up Radio Alarms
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
                labelSinhala = label.ifBlank { "Morning Radio Alarm" }
            )
            val id = repository.saveAlarm(entity)
            RadioAlarmScheduler.schedule(app, entity.copy(id = id))
            _toastMessage.value = String.format(
                "Alarm set for %02d:%02d • %s",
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
            _toastMessage.value = "Alarm deleted"
        }
    }

    // Audio FX, Theme & Network Preferences
    fun setNeonTheme(preset: NeonThemePreset) {
        viewModelScope.launch { repository.setNeonTheme(preset) }
    }

    fun cycleNeonTheme() {
        val entries = NeonThemePreset.entries
        val currentIdx = entries.indexOf(uiState.value.preferences.neonTheme)
        val next = entries[(currentIdx + 1) % entries.size]
        setNeonTheme(next)
        _toastMessage.value = "Theme: ${next.title}"
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setEqEnabled(enabled) }
    }

    fun selectEqPreset(preset: EqualizerPreset) {
        viewModelScope.launch {
            repository.setEqualizerState(preset, preset.bandOffsetsDb)
        }
    }

    fun resetEqualizerFlat() {
        selectEqPreset(EqualizerPreset.NORMAL)
        viewModelScope.launch {
            repository.setBassBoost(0)
            repository.setVirtualizer(0)
            repository.setLoudnessGain(0)
        }
        _toastMessage.value = "Equalizer & FX reset to flat"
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

    fun setVirtualizer(strength: Int) {
        viewModelScope.launch { repository.setVirtualizer(strength) }
    }

    fun setLoudnessGain(gainMb: Int) {
        viewModelScope.launch { repository.setLoudnessGain(gainMb) }
    }

    fun setPlayerVolume(volume: Float) {
        viewModelScope.launch { repository.setPlayerVolume(volume) }
    }

    fun setVisualizerEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setVisualizerEnabled(enabled) }
    }

    fun setCarModeDefault(enabled: Boolean) {
        viewModelScope.launch { repository.setCarModeDefault(enabled) }
    }

    fun setCompactGridMode(compact: Boolean) {
        viewModelScope.launch { repository.setCompactGridMode(compact) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoReconnect(enabled) }
    }

    fun setWifiOnlyStreaming(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWifiOnlyStreaming(enabled)
            _toastMessage.value = if (enabled) "Wi-Fi Only Streaming enabled" else "Mobile & Wi-Fi streaming enabled"
        }
    }

    fun setAutoPauseOnNoisy(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoPauseOnNoisy(enabled) }
    }

    fun setDataLimit(enabled: Boolean, value: Int, unitMb: Boolean) {
        viewModelScope.launch {
            val safeValue = value.coerceAtLeast(1)
            repository.setDataLimit(enabled, safeValue, unitMb)
            val multiplier = if (unitMb) 1024L * 1024L else 1024L * 1024L * 1024L
            val newLimitBytes = safeValue.toLong() * multiplier
            if (!enabled || PlaybackStateBus.snapshot.value.sessionDataBytes < newLimitBytes) {
                PlaybackStateBus.updateSnapshot {
                    if (it.errorMessage?.contains("Data limit", ignoreCase = true) == true) {
                        it.copy(errorMessage = null)
                    } else it
                }
            }
            val unitLabel = if (unitMb) "MB" else "GB"
            _toastMessage.value = if (enabled) {
                "Auto-stop data limit set to $safeValue $unitLabel"
            } else {
                "Data limit disabled"
            }
        }
    }

    fun setLowDataMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLowDataMode(enabled)
            _toastMessage.value = if (enabled) {
                "Low Data Mode enabled (minimal mobile data usage)"
            } else {
                "Standard high-quality audio streaming restored"
            }
        }
    }

    fun resetDataUsageCounter() {
        viewModelScope.launch {
            repository.resetDataBytesUsed()
            PlaybackStateBus.updateSnapshot {
                it.copy(
                    sessionDataBytes = 0L,
                    errorMessage = if (it.errorMessage?.contains("Data limit", ignoreCase = true) == true) null else it.errorMessage
                )
            }
            _toastMessage.value = "Data usage counter reset"
        }
    }
}
