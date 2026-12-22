package com.example.spotit

import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.ReminderDao
import com.example.spotit.data.local.entities.ReminderEntity
import com.example.spotit.data.repository.ReminderRepositoryImpl
import com.example.spotit.data.worker.ReminderScheduler
import com.example.spotit.domain.model.Reminder
import com.example.spotit.domain.model.ReminderType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderRepositoryImplTest {

    private val reminderDao = mockk<ReminderDao>(relaxed = true)
    private val itemDao = mockk<ItemDao>(relaxed = true)
    private val scheduler = mockk<ReminderScheduler>(relaxed = true)
    private val repository = ReminderRepositoryImpl(reminderDao, itemDao, scheduler)

    @Test
    fun upsertReminder_persistsAndSchedulesWorkManager() = runTest {
        val saved = repository.upsertReminder(
            Reminder(
                id = "",
                itemId = "item_1",
                title = "  Renew Passport  ",
                reminderDate = System.currentTimeMillis() + 86_400_000L,
                reminderType = ReminderType.DOCUMENT_EXPIRY,
                isCompleted = false,
                createdAt = 0L
            )
        )

        assertTrue(saved.id.isNotBlank())
        assertEquals("Renew Passport", saved.title)
        coVerify(exactly = 1) { reminderDao.upsert(any()) }
        verify(exactly = 1) { scheduler.schedule(saved) }
    }

    @Test
    fun markCompletedAndDismiss_cancelScheduledWork() = runTest {
        repository.markCompleted("rem_1", true)
        coVerify { reminderDao.setCompleted("rem_1", true) }
        verify { scheduler.cancel("rem_1") }

        repository.dismissReminder("rem_2")
        coVerify { reminderDao.dismiss("rem_2") }
        verify { scheduler.cancel("rem_2") }
    }

    @Test
    fun markIncomplete_reschedulesReminder() = runTest {
        coEvery { reminderDao.getById("rem_3") } returns ReminderEntity(
            id = "rem_3",
            itemId = null,
            title = "Return ladder",
            reminderDate = System.currentTimeMillis() + 3_600_000L,
            reminderType = "BORROWED_ITEM",
            isCompleted = false,
            isDismissed = false,
            createdAt = 1000L
        )

        repository.markCompleted("rem_3", false)
        verify { scheduler.schedule(match { it.id == "rem_3" && !it.isCompleted }) }
    }
}
