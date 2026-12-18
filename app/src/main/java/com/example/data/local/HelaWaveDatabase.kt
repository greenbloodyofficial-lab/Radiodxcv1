package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity

@Database(
    entities = [
        StationEntity::class,
        RadioAlarmEntity::class,
        RecordedClipEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HelaWaveDatabase : RoomDatabase() {
    abstract fun radioDao(): RadioDao

    companion object {
        @Volatile
        private var INSTANCE: HelaWaveDatabase? = null

        fun getInstance(context: Context): HelaWaveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HelaWaveDatabase::class.java,
                    "helawave_radio.db"
                ).build().also { INSTANCE = it }
            }
        }

        val curatedSinhalaBuddhistStations: List<StationEntity> = listOf(
            // Buddhist Channels
            StationEntity(
                id = "rangiri_sl",
                nameSinhala = "රංගිරි ශ්‍රී ලංකා",
                subtitleSinhala = "ප්‍රථම බෞද්ධ ගුවන් විදුලිය • දඹුල්ල",
                frequency = "104.4 / 105.7 FM",
                categoryName = StationCategory.BUDDHIST.name,
                streamUrl = "http://108.61.34.50:7000/stream",
                fallbackUrl = "https://stream.zeno.fm/4d27d6a5m0hvv",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 1
            ),
            StationEntity(
                id = "shraddha_lakviru",
                nameSinhala = "ශ්‍රද්ධා රේඩියෝ (ලක්විරු)",
                subtitleSinhala = "ගෞතම බුදු සසුන බබළවන දහම් හඬ",
                frequency = "107.1 FM",
                categoryName = StationCategory.BUDDHIST.name,
                streamUrl = "http://rd.lakhosting.com:8314/stream",
                fallbackUrl = "https://stream.zeno.fm/79w8s98f5zquv",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 2
            ),
            StationEntity(
                id = "the_buddhist",
                nameSinhala = "ද බුඩිස්ට් රේඩියෝ",
                subtitleSinhala = "ශ්‍රී සම්බෝධි විහාරය • කොළඹ",
                frequency = "101.3 FM",
                categoryName = StationCategory.BUDDHIST.name,
                streamUrl = "https://uk14freenew.listen2myradio.com/live.mp3?typeportmount=s1_20718_stream_532647774",
                fallbackUrl = "https://stream.zeno.fm/d6u2786a2v8uv",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 3
            ),
            StationEntity(
                id = "waharaka_radio",
                nameSinhala = "වහරක සදහම් රේඩියෝ",
                subtitleSinhala = "පැය 24 පුරාම සද්ධර්ම දේශනා",
                frequency = "සදහම් විකාශය",
                categoryName = StationCategory.BUDDHIST.name,
                streamUrl = "https://stream.zeno.fm/f5w6h9b4n0hvv",
                fallbackUrl = "http://108.61.34.50:7000/stream",
                bitrateKbps = 96,
                codec = "MP3",
                sortOrder = 4
            ),
            StationEntity(
                id = "damsara_radio",
                nameSinhala = "දම්සර බෞද්ධ ගුවන්විදුලිය",
                subtitleSinhala = "පිරිත් සජ්ඣායනා සහ භාවනා වැඩසටහන්",
                frequency = "24/7 පිරිත්",
                categoryName = StationCategory.BUDDHIST.name,
                streamUrl = "https://stream.zeno.fm/q4s7d0x9e0hvv",
                fallbackUrl = "http://rd.lakhosting.com:8314/stream",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 5
            ),
            // Sinhala Music & Popular FM
            StationEntity(
                id = "hiru_fm",
                nameSinhala = "හිරු FM",
                subtitleSinhala = "ශ්‍රී ලංකාවේ අංක 1 සිංහල නාලිකාව",
                frequency = "96.1 / 96.3 FM",
                categoryName = StationCategory.SINHALA_MUSIC.name,
                streamUrl = "http://hirufm.asiabroadcasting.stream:7018/;",
                fallbackUrl = "http://cp1.serverse.com:1935/hirufm/hirufm/playlist.m3u8",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 6
            ),
            StationEntity(
                id = "sirasa_fm",
                nameSinhala = "සිරස FM",
                subtitleSinhala = "ඔබේ හිතවතා • සජීවී සිංහල ගීත",
                frequency = "106.5 / 106.7 FM",
                categoryName = StationCategory.SINHALA_MUSIC.name,
                streamUrl = "http://76.164.217.100:7024/stream",
                fallbackUrl = "http://live.trusl.com:1170/;",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 7
            ),
            StationEntity(
                id = "fm_derana",
                nameSinhala = "FM දෙරණ",
                subtitleSinhala = "අපේ දේ රැකගෙන • සිංහල ගීත සහ විනෝදාස්වාදය",
                frequency = "92.2 / 92.4 FM",
                categoryName = StationCategory.SINHALA_MUSIC.name,
                streamUrl = "https://cp12.serverse.com/proxy/fmderana/stream",
                fallbackUrl = "https://str001.peotv.lk/ndrm/live/derana/master.m3u8",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 8
            ),
            StationEntity(
                id = "shaa_fm",
                nameSinhala = "ෂා FM",
                subtitleSinhala = "තාරුණ්‍යයේ සිංහල ගීත සහ රීමික්ස්",
                frequency = "90.9 / 91.1 FM",
                categoryName = StationCategory.SINHALA_MUSIC.name,
                streamUrl = "http://209.133.216.3:7073/;",
                fallbackUrl = "http://209.133.216.3:7073/stream",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 9
            ),
            StationEntity(
                id = "siyatha_fm",
                nameSinhala = "සියත FM",
                subtitleSinhala = "ජනප්‍රිය සිංහල ගීත එකතුව",
                frequency = "98.2 / 98.4 FM",
                categoryName = StationCategory.SINHALA_MUSIC.name,
                streamUrl = "http://s3.voscast.com:8408/;",
                fallbackUrl = "http://s3.voscast.com:8408/stream",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 10
            ),
            StationEntity(
                id = "shree_fm",
                nameSinhala = "ශ්‍රී FM",
                subtitleSinhala = "සිංහල සම්භාව්‍ය සහ නව ගීත",
                frequency = "100.0 / 100.2 FM",
                categoryName = StationCategory.SINHALA_MUSIC.name,
                streamUrl = "https://a3.asurahosting.com/listen/shreefm/radio.mp3",
                fallbackUrl = "http://209.133.216.3:7058/;",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 11
            ),
            // News & Talk Sinhala
            StationEntity(
                id = "neth_fm",
                nameSinhala = "නෙත් FM",
                subtitleSinhala = "බැලුම්ගල සහ උණුසුම් සිංහල ප්‍රවෘත්ති",
                frequency = "95.0 FM",
                categoryName = StationCategory.NEWS_TALK.name,
                streamUrl = "http://69.46.24.226:7669/stream",
                fallbackUrl = "http://69.46.24.226:7669/;",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 12
            ),
            StationEntity(
                id = "lakhanda_radio",
                nameSinhala = "ලක්හඬ ගුවන්විදුලිය",
                subtitleSinhala = "ජාතික සිංහල ප්‍රවෘත්ති සහ සංස්කෘතික විකාශය",
                frequency = "93.5 / 93.7 FM",
                categoryName = StationCategory.NEWS_TALK.name,
                streamUrl = "https://cp12.serverse.com/proxy/lakhanda/stream",
                fallbackUrl = "http://220.247.227.6:8000/Asiastream",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 13
            ),
            StationEntity(
                id = "slbc_sinhala",
                nameSinhala = "ශ්‍රී ලංකා ගුවන්විදුලිය (SLBC)",
                subtitleSinhala = "ජාතික සහ වෙළඳ සේවය • සිංහල",
                frequency = "94.3 / 102.1 FM",
                categoryName = StationCategory.NEWS_TALK.name,
                streamUrl = "http://220.247.227.6:8000/Asiastream",
                fallbackUrl = "http://220.247.227.20:8000",
                bitrateKbps = 128,
                codec = "MP3",
                sortOrder = 14
            )
        )
    }
}
