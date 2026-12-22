package com.example.spotit.core.utils

import android.media.AudioAttributes
import android.media.MediaPlayer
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

data class PlaybackState(
    val activeNoteId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val errorOccurred: Boolean = false
)

/**
 * Wraps Android MediaPlayer for reliable offline voice-note playback
 * supporting play, pause, seek, progress updates, and safe release.
 */
class VoicePlayerManager @Inject constructor() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlayPause(noteId: String, filePath: String) {
        val current = _state.value
        if (current.activeNoteId == noteId && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }
        startNew(noteId, filePath)
    }

    private fun startNew(noteId: String, filePath: String) {
        release()
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            _state.value = PlaybackState(activeNoteId = noteId, errorOccurred = true)
            return
        }

        val created = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = 0
                    )
                    runCatching { seekTo(0) }
                }
                setOnErrorListener { _, _, _ ->
                    progressJob?.cancel()
                    _state.value = PlaybackState(activeNoteId = noteId, errorOccurred = true)
                    true
                }
                prepare()
                start()
            }
        }

        created.onSuccess { mp ->
            mediaPlayer = mp
            _state.value = PlaybackState(
                activeNoteId = noteId,
                isPlaying = true,
                positionMs = 0,
                durationMs = mp.duration.coerceAtLeast(1),
                errorOccurred = false
            )
            startProgressTicker()
        }.onFailure {
            _state.value = PlaybackState(activeNoteId = noteId, errorOccurred = true)
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
        progressJob?.cancel()
        _state.value = _state.value.copy(isPlaying = false)
    }

    private fun resume() {
        runCatching {
            mediaPlayer?.start()
            _state.value = _state.value.copy(isPlaying = true, errorOccurred = false)
            startProgressTicker()
        }.onFailure {
            _state.value = _state.value.copy(isPlaying = false, errorOccurred = true)
        }
    }

    fun seekTo(noteId: String, positionMs: Int) {
        if (_state.value.activeNoteId != noteId) return
        val mp = mediaPlayer ?: return
        val safePos = positionMs.coerceIn(0, mp.duration.coerceAtLeast(0))
        runCatching { mp.seekTo(safePos) }
        _state.value = _state.value.copy(positionMs = safePos)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && mediaPlayer != null) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                val dur = runCatching { mp.duration }.getOrDefault(_state.value.durationMs)
                _state.value = _state.value.copy(
                    isPlaying = playing,
                    positionMs = pos,
                    durationMs = dur.coerceAtLeast(1)
                )
                if (!playing) break
                delay(120L)
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        progressJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.reset() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _state.value = PlaybackState()
    }
}
