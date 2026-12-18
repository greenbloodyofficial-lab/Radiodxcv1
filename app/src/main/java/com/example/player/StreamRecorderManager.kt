package com.example.player

import android.content.Context
import com.example.data.model.RecordedClipEntity
import com.example.data.model.StationEntity
import com.example.data.repository.RadioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class StreamRecorderManager(
    private val context: Context,
    private val repository: RadioRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private var recordJob: Job? = null
    private var timerJob: Job? = null
    @Volatile
    private var activeFile: File? = null
    @Volatile
    private var activeStation: StationEntity? = null
    @Volatile
    private var startedAtMs: Long = 0L

    fun startRecording(station: StationEntity) {
        if (PlaybackStateBus.snapshot.value.isRecording) return

        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val ext = if (station.codec.equals("AAC", ignoreCase = true)) "aac" else "mp3"
        val file = File(dir, "helawave_${station.id}_$stamp.$ext")

        activeFile = file
        activeStation = station
        startedAtMs = System.currentTimeMillis()

        PlaybackStateBus.updateSnapshot {
            it.copy(
                isRecording = true,
                recordingSeconds = 0,
                recordingStationName = station.nameSinhala
            )
        }

        timerJob = scope.launch {
            while (isActive && PlaybackStateBus.snapshot.value.isRecording) {
                delay(1000L)
                val sec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt()
                PlaybackStateBus.updateSnapshot { it.copy(recordingSeconds = sec) }
            }
        }

        recordJob = scope.launch {
            val urls = listOfNotNull(station.streamUrl, station.fallbackUrl).distinct()
            var recorded = false
            for (url in urls) {
                if (!isActive) break
                try {
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "HelaWaveFM/1.0")
                        .build()

                    okHttp.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use
                        val body = response.body ?: return@use
                        body.byteStream().use { input ->
                            FileOutputStream(file).use { output ->
                                val buffer = ByteArray(8192)
                                while (isActive) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    output.write(buffer, 0, read)
                                    recorded = true
                                }
                                output.flush()
                            }
                        }
                    }
                    if (recorded) break
                } catch (_: Exception) {
                    // Try fallback URL or stop gracefully
                }
            }
        }
    }

    fun stopRecording() {
        if (!PlaybackStateBus.snapshot.value.isRecording) return

        val station = activeStation
        val file = activeFile
        val durationMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(1000L)

        timerJob?.cancel()
        recordJob?.cancel()
        timerJob = null
        recordJob = null
        activeStation = null
        activeFile = null

        PlaybackStateBus.updateSnapshot {
            it.copy(
                isRecording = false,
                recordingSeconds = 0,
                recordingStationName = null
            )
        }

        if (station != null && file != null && file.exists() && file.length() > 1024L) {
            val readableTime = SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date())
            scope.launch {
                repository.saveRecording(
                    RecordedClipEntity(
                        stationId = station.id,
                        stationName = station.nameSinhala,
                        title = "${station.nameSinhala} • $readableTime",
                        filePath = file.absolutePath,
                        durationMs = durationMs,
                        fileSizeBytes = file.length()
                    )
                )
            }
        } else {
            runCatching { file?.delete() }
        }
    }
}
