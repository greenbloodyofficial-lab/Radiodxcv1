package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

enum class StationCategory(val sinhalaLabel: String) {
    BUDDHIST("බෞද්ධ"),
    SINHALA_MUSIC("සිංහල ගීත"),
    NEWS_TALK("ප්‍රවෘත්ති සහ කතා"),
    CUSTOM("මගේ නාලිකා")
}

enum class NeonThemePreset(
    val sinhalaTitle: String,
    val sinhalaSubtitle: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val surfaceTintHex: Long
) {
    CYAN_PURPLE(
        sinhalaTitle = "සයන් සහ දම්",
        sinhalaSubtitle = "Neon Cyan • Electric Purple",
        primaryHex = 0xFF00F5FF,
        secondaryHex = 0xFFBF5AF2,
        surfaceTintHex = 0xFF091B26
    ),
    SAFFRON_AMBER(
        sinhalaTitle = "රන්වන් කහ",
        sinhalaSubtitle = "Saffron Gold • Neon Amber",
        primaryHex = 0xFFFFD60A,
        secondaryHex = 0xFFFF9F0A,
        surfaceTintHex = 0xFF211704
    ),
    CYBER_PINK(
        sinhalaTitle = "සයිබර් රෝස සහ නිල්",
        sinhalaSubtitle = "Cyber Pink • Laser Blue",
        primaryHex = 0xFFFF2D55,
        secondaryHex = 0xFF0A84FF,
        surfaceTintHex = 0xFF220718
    ),
    NEON_EMERALD(
        sinhalaTitle = "නියොන් කොළ",
        sinhalaSubtitle = "Neon Emerald • Cyber Mint",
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
    val repeatDaysMask: Int = 0, // Bit 0 = Mon .. Bit 6 = Sun, 0 = One-time
    val isEnabled: Boolean = true,
    val labelSinhala: String = "උදෑසන රේඩියෝ එලාමය"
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

enum class EqualizerPreset(
    val sinhalaName: String,
    val bandOffsetsDb: List<Int>
) {
    NORMAL("සාමාන්‍ය", listOf(0, 0, 0, 0, 0)),
    DHAMMA_CLEAR("ධර්ම දේශනා", listOf(-2, 1, 4, 3, 1)),
    DEEP_BASS("ගැඹුරු බේස්", listOf(6, 4, 0, 1, 2)),
    SINHALA_HITS("සිංහල ගීත", listOf(3, 2, 0, 3, 4)),
    NIGHT_SOFT("රාත්‍රී සුවය", listOf(-3, 0, 2, 0, -2)),
    CUSTOM("අභිරුචි", listOf(0, 0, 0, 0, 0))
}

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}
