package com.example.spotit.data.repository

import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.ReminderDao
import com.example.spotit.data.mapper.toDomain
import com.example.spotit.data.mapper.toEntity
import com.example.spotit.data.worker.ReminderScheduler
import com.example.spotit.domain.model.Reminder
import com.example.spotit.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao,
    private val itemDao: ItemDao,
    private val reminderScheduler: ReminderScheduler
) : ReminderRepository {

    override fun observeActiveReminders(): Flow<List<Reminder>> = combine(
        reminderDao.observeActive(),
        itemDao.observeAll()
    ) { reminders, items ->
        val names = items.associateBy({ it.id }, { it.name })
        reminders.map { it.toDomain(itemName = it.itemId?.let { id -> names[id] }) }
    }

    override fun observeCompletedReminders(): Flow<List<Reminder>> = combine(
        reminderDao.observeCompleted(),
        itemDao.observeAll()
    ) { reminders, items ->
        val names = items.associateBy({ it.id }, { it.name })
        reminders.map { it.toDomain(itemName = it.itemId?.let { id -> names[id] }) }
    }

    override suspend fun getReminderById(id: String): Reminder? {
        val entity = reminderDao.getById(id) ?: return null
        val itemName = entity.itemId?.let { itemDao.getById(it)?.name }
        return entity.toDomain(itemName = itemName)
    }

    override suspend fun upsertReminder(reminder: Reminder): Reminder {
        val id = reminder.id.ifBlank { UUID.randomUUID().toString() }
        val toSave = reminder.copy(
            id = id,
            title = reminder.title.trim(),
            createdAt = if (reminder.createdAt == 0L) System.currentTimeMillis() else reminder.createdAt
        )
        reminderDao.upsert(toSave.toEntity())
        reminderScheduler.schedule(toSave)
        return toSave
    }

    override suspend fun markCompleted(id: String, completed: Boolean) {
        reminderDao.setCompleted(id, completed)
        if (completed) {
            reminderScheduler.cancel(id)
        } else {
            getReminderById(id)?.let { reminderScheduler.schedule(it) }
        }
    }

    override suspend fun dismissReminder(id: String) {
        reminderDao.dismiss(id)
        reminderScheduler.cancel(id)
    }

    override suspend fun deleteReminder(id: String) {
        reminderDao.deleteById(id)
        reminderScheduler.cancel(id)
    }
}
