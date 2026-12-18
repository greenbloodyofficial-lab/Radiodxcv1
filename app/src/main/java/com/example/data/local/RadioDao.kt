package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.LocalAudioTrackEntity
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.ScheduledRecordingEntity
import com.example.data.model.StationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RadioDao {
    @Query("SELECT * FROM stations ORDER BY sortOrder ASC, nameSinhala ASC")
    fun observeAllStations(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations ORDER BY sortOrder ASC, nameSinhala ASC")
    suspend fun getAllStationsOnce(): List<StationEntity>

    @Query("SELECT * FROM stations WHERE id = :id LIMIT 1")
    suspend fun getStationById(id: String): StationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStationsIgnore(stations: List<StationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStation(station: StationEntity)

    @Query("UPDATE stations SET isFavorite = NOT isFavorite WHERE id = :stationId")
    suspend fun toggleFavorite(stationId: String)

    @Query("UPDATE stations SET lastPlayedAt = :timestamp WHERE id = :stationId")
    suspend fun updateLastPlayed(stationId: String, timestamp: Long)

    @Query("UPDATE stations SET artworkUrl = :artworkUrl WHERE id = :stationId")
    suspend fun updateStationArtwork(stationId: String, artworkUrl: String?)

    @Query("UPDATE stations SET sortOrder = :sortOrder WHERE id = :stationId")
    suspend fun updateStationSortOrder(stationId: String, sortOrder: Int)

    @Transaction
    suspend fun updateStationsOrder(orderedIds: List<String>) {
        orderedIds.forEachIndexed { index, id ->
            updateStationSortOrder(id, index + 1)
        }
    }

    @Query("DELETE FROM stations WHERE id = :stationId AND isCustom = 1")
    suspend fun deleteCustomStation(stationId: String)

    // Alarms
    @Query("SELECT * FROM radio_alarms ORDER BY hour ASC, minute ASC")
    fun observeAlarms(): Flow<List<RadioAlarmEntity>>

    @Query("SELECT * FROM radio_alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarmsOnce(): List<RadioAlarmEntity>

    @Query("SELECT * FROM radio_alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Int): RadioAlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: RadioAlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: RadioAlarmEntity)

    @Query("UPDATE radio_alarms SET isEnabled = :enabled WHERE id = :id")
    suspend fun setAlarmEnabled(id: Int, enabled: Boolean)

    @Query("DELETE FROM radio_alarms WHERE id = :id")
    suspend fun deleteAlarm(id: Int)

    // Recorded clips
    @Query("SELECT * FROM recorded_clips ORDER BY createdAt DESC")
    fun observeRecordings(): Flow<List<RecordedClipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(clip: RecordedClipEntity): Long

    @Query("UPDATE recorded_clips SET title = :title WHERE id = :id")
    suspend fun renameRecording(id: Int, title: String)

    @Query("DELETE FROM recorded_clips WHERE id = :id")
    suspend fun deleteRecording(id: Int)

    // Scheduled Auto-Recordings
    @Query("SELECT * FROM scheduled_recordings ORDER BY hour ASC, minute ASC")
    fun observeScheduledRecordings(): Flow<List<ScheduledRecordingEntity>>

    @Query("SELECT * FROM scheduled_recordings WHERE isEnabled = 1")
    suspend fun getEnabledScheduledRecordingsOnce(): List<ScheduledRecordingEntity>

    @Query("SELECT * FROM scheduled_recordings WHERE id = :id LIMIT 1")
    suspend fun getScheduledRecordingById(id: Int): ScheduledRecordingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScheduledRecording(item: ScheduledRecordingEntity): Long

    @Query("UPDATE scheduled_recordings SET isEnabled = :enabled WHERE id = :id")
    suspend fun setScheduledRecordingEnabled(id: Int, enabled: Boolean)

    @Query("DELETE FROM scheduled_recordings WHERE id = :id")
    suspend fun deleteScheduledRecording(id: Int)

    // Local MP3 / Pirith Audio Tracks
    @Query("SELECT * FROM local_audio_tracks ORDER BY addedAt DESC")
    fun observeLocalTracks(): Flow<List<LocalAudioTrackEntity>>

    @Query("SELECT * FROM local_audio_tracks ORDER BY addedAt DESC")
    suspend fun getLocalTracksOnce(): List<LocalAudioTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalTrack(track: LocalAudioTrackEntity): Long

    @Query("DELETE FROM local_audio_tracks WHERE id = :id")
    suspend fun deleteLocalTrack(id: Int)
}
