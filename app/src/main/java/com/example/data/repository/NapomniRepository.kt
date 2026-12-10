package com.example.data.repository

import com.example.data.local.BirthdayEntity
import com.example.data.local.NapomniDao
import com.example.data.local.ReminderEntity
import com.example.data.local.TodoItemEntity
import com.example.data.local.TodoListEntity
import com.example.data.model.Birthday
import com.example.data.model.ListColorKey
import com.example.data.model.ListIconKey
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.RepeatMode
import com.example.data.model.TodoItem
import com.example.data.model.TodoList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class NapomniRepository(private val dao: NapomniDao) {

    fun observeReminders(): Flow<List<Reminder>> =
        dao.observeReminders().map { list -> list.map { it.toDomain() } }

    fun observeTodoLists(): Flow<List<TodoList>> =
        dao.observeTodoLists().map { list -> list.map { it.toDomain() } }

    fun observeTodoItems(): Flow<List<TodoItem>> =
        dao.observeTodoItems().map { list -> list.map { it.toDomain() } }

    fun observeBirthdays(): Flow<List<Birthday>> =
        dao.observeBirthdays().map { list -> list.map { it.toDomain() } }

    suspend fun addReminder(
        title: String,
        notes: String,
        priority: PriorityLevel,
        dueAtMillis: Long,
        notifyEnabled: Boolean,
        repeatMode: RepeatMode,
    ): Result<String> = safeCall {
        val cleanTitle = title.trim()
        val cleanNotes = notes.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
            "Название должно быть от 1 до 120 символов"
        }
        require(cleanNotes.length <= 500) { "Заметка слишком длинная" }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsertReminder(
            ReminderEntity(
                id = id,
                title = cleanTitle,
                notes = cleanNotes,
                priority = priority.name,
                dueAtMillis = dueAtMillis.coerceAtLeast(0L),
                notifyEnabled = notifyEnabled,
                repeatMode = repeatMode.name,
                completed = false,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        id
    }

    suspend fun updateReminder(
        reminderId: String,
        title: String,
        notes: String,
        priority: PriorityLevel,
        dueAtMillis: Long,
        notifyEnabled: Boolean,
        repeatMode: RepeatMode,
        completed: Boolean,
    ): Result<Unit> = safeCall {
        val cleanTitle = title.trim()
        val cleanNotes = notes.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
            "Название должно быть от 1 до 120 символов"
        }
        dao.updateReminder(
            id = reminderId,
            title = cleanTitle,
            notes = cleanNotes,
            priority = priority.name,
            dueAtMillis = dueAtMillis.coerceAtLeast(0L),
            notifyEnabled = notifyEnabled,
            repeatMode = repeatMode.name,
            completed = completed,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> =
        safeCall {
            dao.setReminderCompleted(reminderId, completed, System.currentTimeMillis())
        }

    suspend fun deleteReminder(reminderId: String): Result<Unit> = safeCall {
        dao.deleteReminder(reminderId)
    }

    suspend fun addTodoList(
        title: String,
        colorKey: ListColorKey,
        iconKey: ListIconKey,
    ): Result<String> = safeCall {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 80) {
            "Название списка должно быть от 1 до 80 символов"
        }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsertTodoList(
            TodoListEntity(
                id = id,
                title = cleanTitle,
                colorKey = colorKey.name,
                iconKey = iconKey.name,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        id
    }

    suspend fun updateTodoList(
        listId: String,
        title: String,
        colorKey: ListColorKey,
        iconKey: ListIconKey,
    ): Result<Unit> = safeCall {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 80) {
            "Название списка должно быть от 1 до 80 символов"
        }
        dao.updateTodoList(
            id = listId,
            title = cleanTitle,
            colorKey = colorKey.name,
            iconKey = iconKey.name,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    suspend fun deleteTodoList(listId: String): Result<Unit> = safeCall {
        dao.deleteTodoList(listId)
    }

    suspend fun addTodoItem(
        listId: String,
        title: String,
        priority: PriorityLevel,
    ): Result<String> = safeCall {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 140) {
            "Задача должна быть от 1 до 140 символов"
        }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsertTodoItem(
            TodoItemEntity(
                id = id,
                listId = listId,
                title = cleanTitle,
                completed = false,
                priority = priority.name,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        id
    }

    suspend fun toggleTodoItemCompleted(itemId: String, completed: Boolean): Result<Unit> =
        safeCall {
            dao.setTodoItemCompleted(itemId, completed, System.currentTimeMillis())
        }

    suspend fun deleteTodoItem(itemId: String): Result<Unit> = safeCall {
        dao.deleteTodoItem(itemId)
    }

    suspend fun deleteCompletedTodoItems(itemIds: List<String>): Result<Unit> = safeCall {
        if (itemIds.isNotEmpty()) {
            dao.deleteTodoItemsByIds(itemIds)
        }
    }

    suspend fun addBirthday(
        personName: String,
        day: Int,
        month: Int,
        birthYear: Int?,
        relation: String,
        giftIdeas: String,
        notifyDaysBefore: Int,
        notifyEnabled: Boolean,
    ): Result<String> = safeCall {
        val cleanName = personName.trim()
        require(cleanName.isNotEmpty() && cleanName.length <= 80) {
            "Имя должно быть от 1 до 80 символов"
        }
        require(day in 1..31 && month in 1..12) { "Некорректная дата рождения" }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsertBirthday(
            BirthdayEntity(
                id = id,
                personName = cleanName,
                day = day,
                month = month,
                birthYear = birthYear,
                relation = relation.trim(),
                giftIdeas = giftIdeas.trim(),
                notifyDaysBefore = notifyDaysBefore.coerceIn(0, 30),
                notifyEnabled = notifyEnabled,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        id
    }

    suspend fun updateBirthday(
        birthdayId: String,
        personName: String,
        day: Int,
        month: Int,
        birthYear: Int?,
        relation: String,
        giftIdeas: String,
        notifyDaysBefore: Int,
        notifyEnabled: Boolean,
    ): Result<Unit> = safeCall {
        val cleanName = personName.trim()
        require(cleanName.isNotEmpty() && cleanName.length <= 80) {
            "Имя должно быть от 1 до 80 символов"
        }
        require(day in 1..31 && month in 1..12) { "Некорректная дата рождения" }
        dao.updateBirthday(
            id = birthdayId,
            personName = cleanName,
            day = day,
            month = month,
            birthYear = birthYear,
            relation = relation.trim(),
            giftIdeas = giftIdeas.trim(),
            notifyDaysBefore = notifyDaysBefore.coerceIn(0, 30),
            notifyEnabled = notifyEnabled,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    suspend fun toggleBirthdayNotify(birthdayId: String, notifyEnabled: Boolean): Result<Unit> =
        safeCall {
            dao.setBirthdayNotify(birthdayId, notifyEnabled, System.currentTimeMillis())
        }

    suspend fun deleteBirthday(birthdayId: String): Result<Unit> = safeCall {
        dao.deleteBirthday(birthdayId)
    }

    private inline fun <T> safeCall(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
