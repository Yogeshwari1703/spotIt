package com.example.spotit.core.utils

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.spotit.core.common.AppConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class RecordingResult(
    val filePath: String,
    val durationMs: Long
)

data class RecorderState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitudeNormalized: Float = 0f,
    val activeFilePath: String? = null
)

/**
 * Wraps Android MediaRecorder with safe lifecycle cleanup, timer updates,
 * amplitude feedback, and proper handling of recording interruptions.
 */
class VoiceRecorderManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val audioStorageManager: AudioStorageManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var timerJob: Job? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    private val _state = MutableStateFlow(RecorderState())
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    fun startRecording(onMaxDurationReached: ((RecordingResult) -> Unit)? = null): Result<File> = runCatching {
        stopAndDiscard()
        val outputFile = audioStorageManager.createNewRecordingFile()
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(96_000)
            setAudioSamplingRate(44_100)
            setMaxDuration(AppConstants.MAX_VOICE_NOTE_DURATION_MS.toInt())
            setOutputFile(outputFile.absolutePath)
            setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                    stopRecording()?.let { result -> onMaxDurationReached?.invoke(result) }
                }
            }
            prepare()
            start()
        }

        recorder = mediaRecorder
        currentFile = outputFile
        startTimeMs = System.currentTimeMillis()
        _state.value = RecorderState(
            isRecording = true,
            elapsedMs = 0L,
            amplitudeNormalized = 0f,
            activeFilePath = outputFile.absolutePath
        )

        timerJob = scope.launch {
            while (isActive && recorder != null) {
                val elapsed = System.currentTimeMillis() - startTimeMs
                val amp = runCatching {
                    ((recorder?.maxAmplitude ?: 0) / 32767f).coerceIn(0f, 1f)
                }.getOrDefault(0f)
                _state.value = _state.value.copy(
                    elapsedMs = elapsed,
                    amplitudeNormalized = amp
                )
                delay(100L)
            }
        }

        outputFile
    }.onFailure {
        cleanupRecorderOnly()
        currentFile?.absolutePath?.let { path -> audioStorageManager.deleteFile(path) }
        currentFile = null
        _state.value = RecorderState()
    }

    fun stopRecording(): RecordingResult? {
        val file = currentFile ?: return null
        val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(300L)
        timerJob?.cancel()
        timerJob = null

        val stoppedOk = runCatching {
            recorder?.stop()
        }.isSuccess
        cleanupRecorderOnly()
        currentFile = null
        _state.value = RecorderState()

        return if (stoppedOk && file.exists() && file.length() > 0L) {
            RecordingResult(filePath = file.absolutePath, durationMs = elapsed)
        } else {
            audioStorageManager.deleteFile(file.absolutePath)
            null
        }
    }

    fun stopAndDiscard() {
        val file = currentFile
        timerJob?.cancel()
        timerJob = null
        runCatching { recorder?.stop() }
        cleanupRecorderOnly()
        if (file != null) {
            audioStorageManager.deleteFile(file.absolutePath)
        }
        currentFile = null
        _state.value = RecorderState()
    }

    fun release() {
        stopAndDiscard()
    }

    private fun cleanupRecorderOnly() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }
}
