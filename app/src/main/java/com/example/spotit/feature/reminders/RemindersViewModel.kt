package com.example.spotit.feature.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.domain.model.Item
import com.example.spotit.domain.model.Reminder
import com.example.spotit.domain.model.ReminderType
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemindersUiState(
    val isLoading: Boolean = true,
    val activeReminders: List<Reminder> = emptyList(),
    val completedReminders: List<Reminder> = emptyList(),
    val items: List<Item> = emptyList()
)

@HiltViewModel
class RemindersViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository,
    itemRepository: ItemRepository
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = combine(
        reminderRepository.observeActiveReminders(),
        reminderRepository.observeCompletedReminders(),
        itemRepository.observeAllItems()
    ) { active, completed, items ->
        RemindersUiState(
            isLoading = false,
            activeReminders = active,
            completedReminders = completed,
            items = items.map { it.item }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RemindersUiState()
    )

    fun saveReminder(
        id: String?,
        title: String,
        itemId: String?,
        type: ReminderType,
        reminderDateMs: Long
    ) {
        viewModelScope.launch {
            reminderRepository.upsertReminder(
                Reminder(
                    id = id ?: "",
                    itemId = itemId,
                    title = title,
                    reminderDate = reminderDateMs,
                    reminderType = type,
                    isCompleted = false,
                    isDismissed = false,
                    createdAt = 0L
                )
            )
        }
    }

    fun markCompleted(id: String, completed: Boolean) {
        viewModelScope.launch { reminderRepository.markCompleted(id, completed) }
    }

    fun dismiss(id: String) {
        viewModelScope.launch { reminderRepository.dismissReminder(id) }
    }

    fun delete(id: String) {
        viewModelScope.launch { reminderRepository.deleteReminder(id) }
    }
}
