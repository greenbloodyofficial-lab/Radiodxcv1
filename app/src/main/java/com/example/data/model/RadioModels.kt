package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

enum class StationCategory(val displayLabel: String) {
    BUDDHIST("Buddhist"),
    SINHALA_MUSIC("Sinhala Music"),
    NEWS_TALK("News & Talk"),
    CUSTOM("My Channels")
}

enum class NeonThemePreset(
    val title: String,
    val subtitle: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val surfaceTintHex: Long
) {
    CYAN_PURPLE(
        title = "Cyan & Electric Purple",
        subtitle = "AMOLED Neon Cyan • Violet",
        primaryHex = 0xFF00F5FF,
        secondaryHex = 0xFFBF5AF2,
        surfaceTintHex = 0xFF091B26
    ),
    SAFFRON_AMBER(
        title = "Saffron Gold & Amber",
        subtitle = "Buddhist Gold • Warm Neon",
        primaryHex = 0xFFFFD60A,
        secondaryHex = 0xFFFF9F0A,
        surfaceTintHex = 0xFF211704
    ),
    CYBER_PINK(
        title = "Cyber Pink & Laser Blue",
        subtitle = "Hyper Pink • Electric Blue",
        primaryHex = 0xFFFF2D55,
        secondaryHex = 0xFF0A84FF,
        surfaceTintHex = 0xFF220718
    ),
    NEON_EMERALD(
        title = "Neon Emerald & Mint",
        subtitle = "Matrix Green • Ice Mint",
        primaryHex = 0xFF30D158,
        secondaryHex = 0xFF64D2FF,
        surfaceTintHex = 0xFF052113
    )
}

@Entity(tableName = "stations")
@Serializable
data class StationEntity(
    @PrimaryKey val id: String,
    val nameSinhala: String,
    val subtitleSinhala: String,
    val frequency: String,
    val categoryName: String,
    val streamUrl: String,
    val fallbackUrl: String? = null,
    val artworkUrl: String? = null,
    val bitrateKbps: Int = 128,
    val codec: String = "MP3",
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val sortOrder: Int = 100
) {
    val category: StationCategory
        get() = StationCategory.entries.firstOrNull { it.name == categoryName }
            ?: StationCategory.SINHALA_MUSIC
}

@Entity(tableName = "radio_alarms")
data class RadioAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val stationId: String,
    val stationName: String,
    val hour: Int,
    val minute: Int,
    val repeatDaysMask: Int = 0,
    val isEnabled: Boolean = true,
    val labelSinhala: String = "Morning Radio Alarm"
)

@Entity(tableName = "recorded_clips")
data class RecordedClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val stationId: String,
    val stationName: String,
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_recordings")
data class ScheduledRecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val stationId: String,
    val stationName: String,
    val hour: Int,
    val minute: Int,
    val durationMinutes: Int = 30,
    val repeatDaysMask: Int = 0,
    val isEnabled: Boolean = true,
    val label: String = "Scheduled Program Recording"
)

@Entity(tableName = "local_audio_tracks")
data class LocalAudioTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val artist: String,
    val contentUri: String,
    val durationMs: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)

enum class EqualizerPreset(
    val displayName: String,
    val bandOffsetsDb: List<Int>
) {
    NORMAL("Normal", listOf(0, 0, 0, 0, 0)),
    DHAMMA_CLEAR("Dhamma Clear", listOf(-2, 1, 4, 3, 1)),
    DEEP_BASS("Deep Bass", listOf(6, 4, 0, 1, 2)),
    SINHALA_HITS("Sinhala Hits", listOf(3, 2, 0, 3, 4)),
    STUDIO_VOCAL("Studio Vocal", listOf(-1, 2, 5, 3, 2)),
    NIGHT_SOFT("Soft Night", listOf(-3, 0, 2, 0, -2)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}
