package com.example.player

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
import java.io.OutputStream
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
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private var recordJob: Job? = null
    private var timerJob: Job? = null
    private var autoStopJob: Job? = null

    @Volatile
    private var activeTargetUri: Uri? = null
    @Volatile
    private var activeLegacyFile: File? = null
    @Volatile
    private var activeStation: StationEntity? = null
    @Volatile
    private var activeDisplayTitle: String = ""
    @Volatile
    private var bytesWritten: Long = 0L
    @Volatile
    private var startedAtMs: Long = 0L

    fun startRecording(
        station: StationEntity,
        autoStopDurationMinutes: Int? = null,
        customLabel: String? = null
    ) {
        if (PlaybackStateBus.snapshot.value.isRecording) {
            if (autoStopDurationMinutes != null) {
                stopRecording()
            } else {
                return
            }
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeName = station.nameSinhala.replace(Regex("[^A-Za-z0-9]"), "_").take(18)
        val isAac = station.codec.equals("AAC", ignoreCase = true)
        val ext = if (isAac) "aac" else "mp3"
        val mimeType = if (isAac) "audio/aac" else "audio/mpeg"
        val fileName = "DXCRADIO_${safeName}_$stamp.$ext"

        activeStation = station
        val prefix = customLabel?.takeIf { it.isNotBlank() } ?: station.nameSinhala
        activeDisplayTitle = "$prefix • ${SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date())}"
        startedAtMs = System.currentTimeMillis()
        bytesWritten = 0L
        activeTargetUri = null
        activeLegacyFile = null

        val outputTarget = createOutputStream(fileName, mimeType)
        if (outputTarget == null) {
            activeStation = null
            return
        }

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

        autoStopJob?.cancel()
        if (autoStopDurationMinutes != null && autoStopDurationMinutes > 0) {
            autoStopJob = scope.launch {
                delay(autoStopDurationMinutes * 60_000L)
                stopRecording()
            }
        }

        recordJob = scope.launch {
            val urls = listOfNotNull(station.streamUrl, station.fallbackUrl).distinct()
            var succeeded = false
            try {
                outputTarget.use { out ->
                    for (url in urls) {
                        if (!isActive) break
                        try {
                            val request = Request.Builder()
                                .url(url)
                                .header("User-Agent", "DXCRADIO/1.0 (Android)")
                                .build()

                            okHttp.newCall(request).execute().use { response ->
                                if (!response.isSuccessful) return@use
                                val body = response.body ?: return@use
                                body.byteStream().use { input ->
                                    val buffer = ByteArray(8192)
                                    while (isActive) {
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        out.write(buffer, 0, read)
                                        bytesWritten += read
                                        succeeded = true
                                    }
                                    out.flush()
                                }
                            }
                            if (succeeded) break
                        } catch (_: Exception) {
                            // Try fallback URL
                        }
                    }
                }
            } catch (_: Exception) {
                // Handled in finally / stopRecording
            } finally {
                if (isActive && (!succeeded || bytesWritten == 0L) && PlaybackStateBus.snapshot.value.isRecording) {
                    scope.launch {
                        stopRecording()
                    }
                }
            }
        }
    }

    private fun createOutputStream(fileName: String, mimeType: String): OutputStream? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Radio")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                activeTargetUri = uri
                return runCatching { resolver.openOutputStream(uri) }.getOrNull()
            }
        }

        val radioDir = runCatching {
            val pub = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            File(pub, "Radio").apply { mkdirs() }
        }.getOrNull()?.takeIf { it.canWrite() }
            ?: File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Radio").apply { mkdirs() }

        val file = File(radioDir, fileName)
        activeLegacyFile = file
        return runCatching { FileOutputStream(file) }.getOrNull()
    }

    fun stopRecording() {
        if (!PlaybackStateBus.snapshot.value.isRecording) return

        val station = activeStation
        val uri = activeTargetUri
        val legacyFile = activeLegacyFile
        val title = activeDisplayTitle
        val recordedBytes = bytesWritten
        val durationMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(1000L)

        autoStopJob?.cancel()
        timerJob?.cancel()
        recordJob?.cancel()
        autoStopJob = null
        timerJob = null
        recordJob = null
        activeStation = null
        activeTargetUri = null
        activeLegacyFile = null

        PlaybackStateBus.updateSnapshot {
            it.copy(
                isRecording = false,
                recordingSeconds = 0,
                recordingStationName = null
            )
        }

        scope.launch {
            delay(150L)
            val savedPath: String? = if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (recordedBytes > 1024L) {
                    runCatching {
                        val doneValues = ContentValues().apply {
                            put(MediaStore.Downloads.IS_PENDING, 0)
                        }
                        context.contentResolver.update(uri, doneValues, null, null)
                    }
                    uri.toString()
                } else {
                    runCatching { context.contentResolver.delete(uri, null, null) }
                    null
                }
            } else if (legacyFile != null && legacyFile.exists() && legacyFile.length() > 1024L) {
                Uri.fromFile(legacyFile).toString()
            } else {
                runCatching { legacyFile?.delete() }
                null
            }

            if (station != null && savedPath != null) {
                val finalSize = legacyFile?.length() ?: recordedBytes
                repository.saveRecording(
                    RecordedClipEntity(
                        stationId = station.id,
                        stationName = station.nameSinhala,
                        title = title,
                        filePath = savedPath,
                        durationMs = durationMs,
                        fileSizeBytes = finalSize
                    )
                )
            }
        }
    }
}
