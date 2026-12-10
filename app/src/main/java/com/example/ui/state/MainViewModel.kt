package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Birthday
import com.example.data.model.ListColorKey
import com.example.data.model.ListIconKey
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.RepeatMode
import com.example.data.model.TodoItem
import com.example.data.model.TodoList
import com.example.data.repository.NapomniRepository
import com.example.notifications.AlarmScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
    private val repository: NapomniRepository,
    private val alarmScheduler: AlarmScheduler,
    private val currentUserId: String,
) : ViewModel() {

    private fun <T> Flow<List<T>>.toUiStateFlow(tagLabel: String): StateFlow<UiState<List<T>>> =
        map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Ошибка загрузки данных"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val remindersState: StateFlow<UiState<List<Reminder>>> =
        repository.observeReminders(currentUserId).toUiStateFlow("reminders")

    val todoListsState: StateFlow<UiState<List<TodoList>>> =
        repository.observeTodoLists(currentUserId).toUiStateFlow("todoLists")

    val todoItemsState: StateFlow<UiState<List<TodoItem>>> =
        repository.observeTodoItems(currentUserId).toUiStateFlow("todoItems")

    val birthdaysState: StateFlow<UiState<List<Birthday>>> =
        repository.observeBirthdays(currentUserId).toUiStateFlow("birthdays")

    private val _selectedPriorityFilter = MutableStateFlow<PriorityLevel?>(null)
    val selectedPriorityFilter: StateFlow<PriorityLevel?> = _selectedPriorityFilter.asStateFlow()

    private val _showCompletedReminders = MutableStateFlow(false)
    val showCompletedReminders: StateFlow<Boolean> = _showCompletedReminders.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(remindersState, birthdaysState) { remState, bdayState ->
                val rems = (remState as? UiState.Success)?.data
                val bdays = (bdayState as? UiState.Success)?.data
                if (rems != null && bdays != null) rems to bdays else null
            }.collect { pair ->
                if (pair != null) {
                    alarmScheduler.syncAllAlarms(pair.first, pair.second)
                }
            }
        }
    }

    fun setPriorityFilter(priority: PriorityLevel?) {
        _selectedPriorityFilter.value = priority
    }

    fun toggleShowCompletedReminders() {
        _showCompletedReminders.value = !_showCompletedReminders.value
    }

    private fun handleResult(result: Result<*>, successMessage: String? = null) {
        result.onSuccess {
            if (successMessage != null) {
                _snackbarEvents.tryEmit(successMessage)
            }
        }.onFailure { err ->
            _snackbarEvents.tryEmit(err.localizedMessage ?: "Не удалось сохранить изменения")
        }
    }

    // --- Reminders ---

    fun saveReminder(
        editingId: String?,
        title: String,
        notes: String,
        priority: PriorityLevel,
        dueAtMillis: Long,
        notifyEnabled: Boolean,
        repeatMode: RepeatMode,
        completed: Boolean,
    ) {
        viewModelScope.launch {
            val result = if (editingId == null) {
                repository.addReminder(title, notes, priority, dueAtMillis, notifyEnabled, repeatMode)
            } else {
                repository.updateReminder(
                    editingId, title, notes, priority, dueAtMillis, notifyEnabled, repeatMode, completed
                )
            }
            handleResult(
                result,
                if (editingId == null) "Напоминание добавлено" else "Напоминание обновлено"
            )
        }
    }

    fun toggleReminderCompleted(reminder: Reminder) {
        viewModelScope.launch {
            handleResult(repository.toggleReminderCompleted(reminder.id, !reminder.completed))
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteReminder(reminderId), "Напоминание удалено")
        }
    }

    // --- Todo Lists & Items ---

    fun saveTodoList(
        editingId: String?,
        title: String,
        colorKey: ListColorKey,
        iconKey: ListIconKey,
    ) {
        viewModelScope.launch {
            val result = if (editingId == null) {
                repository.addTodoList(title, colorKey, iconKey)
            } else {
                repository.updateTodoList(editingId, title, colorKey, iconKey)
            }
            handleResult(result, if (editingId == null) "Список создан" else "Список обновлён")
        }
    }

    fun deleteTodoList(listId: String, itemIds: List<String>) {
        viewModelScope.launch {
            handleResult(repository.deleteTodoListWithItems(listId, itemIds), "Список удалён")
        }
    }

    fun addTodoItem(listId: String, title: String, priority: PriorityLevel) {
        viewModelScope.launch {
            handleResult(repository.addTodoItem(listId, title, priority))
        }
    }

    fun toggleTodoItem(item: TodoItem) {
        viewModelScope.launch {
            handleResult(repository.toggleTodoItemCompleted(item.id, !item.completed))
        }
    }

    fun deleteTodoItem(itemId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteTodoItem(itemId))
        }
    }

    fun clearCompletedTodoItems(itemIds: List<String>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            handleResult(repository.deleteCompletedTodoItems(itemIds), "Выполненные пункты очищены")
        }
    }

    // --- Birthdays ---

    fun saveBirthday(
        editingId: String?,
        personName: String,
        day: Int,
        month: Int,
        birthYear: Int?,
        relation: String,
        giftIdeas: String,
        notifyDaysBefore: Int,
        notifyEnabled: Boolean,
    ) {
        viewModelScope.launch {
            val result = if (editingId == null) {
                repository.addBirthday(
                    personName, day, month, birthYear, relation, giftIdeas, notifyDaysBefore, notifyEnabled
                )
            } else {
                repository.updateBirthday(
                    editingId, personName, day, month, birthYear, relation, giftIdeas, notifyDaysBefore, notifyEnabled
                )
            }
            handleResult(
                result,
                if (editingId == null) "День рождения добавлен" else "День рождения обновлён"
            )
        }
    }

    fun toggleBirthdayNotify(birthday: Birthday) {
        viewModelScope.launch {
            handleResult(repository.toggleBirthdayNotify(birthday.id, !birthday.notifyEnabled))
        }
    }

    fun deleteBirthday(birthdayId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteBirthday(birthdayId), "Запись удалена")
        }
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
