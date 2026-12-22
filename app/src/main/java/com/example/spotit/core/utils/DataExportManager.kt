package com.example.spotit.core.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.spotit.core.common.AppConstants
import com.example.spotit.data.local.dao.CategoryDao
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.dao.ReminderDao
import com.example.spotit.data.local.dao.StorageBoxDao
import com.example.spotit.data.local.dao.VoiceNoteDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ExportPayload(
    val exportedAt: Long,
    val appVersion: String = "1.0.0",
    val categories: List<ExportCategory>,
    val locations: List<ExportLocation>,
    val storageBoxes: List<ExportBox>,
    val items: List<ExportItem>,
    val voiceNotes: List<ExportVoiceNote>,
    val reminders: List<ExportReminder>
)

@Serializable
private data class ExportCategory(val id: String, val name: String, val icon: String)

@Serializable
private data class ExportLocation(val id: String, val name: String, val parentLocationId: String?)

@Serializable
private data class ExportBox(val id: String, val name: String, val locationId: String?, val qrCodeId: String)

@Serializable
private data class ExportItem(
    val id: String,
    val name: String,
    val categoryId: String,
    val locationId: String?,
    val boxId: String?,
    val description: String,
    val tags: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
private data class ExportVoiceNote(
    val id: String,
    val itemId: String,
    val title: String,
    val durationMs: Long,
    val fileName: String,
    val createdAt: Long
)

@Serializable
private data class ExportReminder(
    val id: String,
    val itemId: String?,
    val title: String,
    val reminderDate: Long,
    val reminderType: String,
    val isCompleted: Boolean
)

@Singleton
class DataExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val itemDao: ItemDao,
    private val categoryDao: CategoryDao,
    private val locationDao: LocationDao,
    private val storageBoxDao: StorageBoxDao,
    private val voiceNoteDao: VoiceNoteDao,
    private val reminderDao: ReminderDao
) {
    private val json = Json { prettyPrint = true }

    suspend fun exportToJsonAndShare(): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = ExportPayload(
                exportedAt = System.currentTimeMillis(),
                categories = categoryDao.getAll().map { ExportCategory(it.id, it.name, it.icon) },
                locations = locationDao.getAll().map { ExportLocation(it.id, it.name, it.parentLocationId) },
                storageBoxes = storageBoxDao.getAll().map { ExportBox(it.id, it.name, it.locationId, it.qrCodeId) },
                items = itemDao.getAll().map {
                    ExportItem(it.id, it.name, it.categoryId, it.locationId, it.boxId, it.description, it.tags, it.createdAt, it.updatedAt)
                },
                voiceNotes = voiceNoteDao.getAll().map {
                    ExportVoiceNote(it.id, it.itemId, it.title, it.durationMs, File(it.filePath).name, it.createdAt)
                },
                reminders = reminderDao.getAll().map {
                    ExportReminder(it.id, it.itemId, it.title, it.reminderDate, it.reminderType, it.isCompleted)
                }
            )

            val exportDir = File(context.cacheDir, AppConstants.EXPORT_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            val file = File(exportDir, "spotit_backup_${System.currentTimeMillis()}.json")
            file.writeText(json.encodeToString(payload))

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "SpotIt Inventory Backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Export SpotIt Data").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            file
        }
    }
}
