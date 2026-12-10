package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.Birthday
import com.example.data.model.Reminder
import com.example.data.model.TodoItem
import com.example.data.model.TodoList

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val priority: String,
    val dueAtMillis: Long,
    val notifyEnabled: Boolean,
    val repeatMode: String,
    val completed: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain() = Reminder(
        id = id,
        title = title,
        notes = notes,
        priority = priority,
        dueAtMillis = dueAtMillis,
        notifyEnabled = notifyEnabled,
        repeatMode = repeatMode,
        completed = completed,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}

@Entity(tableName = "todo_lists")
data class TodoListEntity(
    @PrimaryKey val id: String,
    val title: String,
    val colorKey: String,
    val iconKey: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain() = TodoList(
        id = id,
        title = title,
        colorKey = colorKey,
        iconKey = iconKey,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}

@Entity(
    tableName = "todo_items",
    foreignKeys = [
        ForeignKey(
            entity = TodoListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("listId")],
)
data class TodoItemEntity(
    @PrimaryKey val id: String,
    val listId: String,
    val title: String,
    val completed: Boolean,
    val priority: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain() = TodoItem(
        id = id,
        listId = listId,
        title = title,
        completed = completed,
        priority = priority,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}

@Entity(tableName = "birthdays")
data class BirthdayEntity(
    @PrimaryKey val id: String,
    val personName: String,
    val day: Int,
    val month: Int,
    val birthYear: Int?,
    val relation: String,
    val giftIdeas: String,
    val notifyDaysBefore: Int,
    val notifyEnabled: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain() = Birthday(
        id = id,
        personName = personName,
        day = day,
        month = month,
        birthYear = birthYear,
        relation = relation,
        giftIdeas = giftIdeas,
        notifyDaysBefore = notifyDaysBefore,
        notifyEnabled = notifyEnabled,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}
