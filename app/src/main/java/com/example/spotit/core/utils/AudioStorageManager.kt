package com.example.spotit.core.utils

import android.content.Context
import com.example.spotit.core.common.AppConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages app-private internal storage for voice note audio files.
 */
@Singleton
class AudioStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val voiceNotesDir: File
        get() = File(context.filesDir, AppConstants.VOICE_NOTE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun createNewRecordingFile(): File =
        File(voiceNotesDir, "vn_${UUID.randomUUID()}.m4a")

    fun deleteFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(voiceNotesDir.canonicalPath)) {
                file.delete()
            }
        }
    }

    fun fileExists(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return File(path).let { it.exists() && it.length() > 0L }
    }

    fun deleteAllRecordings() {
        runCatching { voiceNotesDir.listFiles()?.forEach { it.delete() } }
    }
}
