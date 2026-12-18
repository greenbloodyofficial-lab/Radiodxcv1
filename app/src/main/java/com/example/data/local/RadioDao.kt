package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.StationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RadioDao {
    // Stations
    @Query("SELECT * FROM stations ORDER BY isFavorite DESC, sortOrder ASC, nameSinhala ASC")
    fun observeAllStations(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations")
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
}
