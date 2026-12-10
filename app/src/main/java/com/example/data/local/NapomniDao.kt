package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NapomniDao {
    // --- Reminders ---
    @Query("SELECT * FROM reminders ORDER BY completed ASC, dueAtMillis ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(entity: ReminderEntity)

    @Query("UPDATE reminders SET title = :title, notes = :notes, priority = :priority, dueAtMillis = :dueAtMillis, notifyEnabled = :notifyEnabled, repeatMode = :repeatMode, completed = :completed, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateReminder(
        id: String,
        title: String,
        notes: String,
        priority: String,
        dueAtMillis: Long,
        notifyEnabled: Boolean,
        repeatMode: String,
        completed: Boolean,
        updatedAtMillis: Long,
    )

    @Query("UPDATE reminders SET completed = :completed, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun setReminderCompleted(id: String, completed: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    // --- Todo Lists ---
    @Query("SELECT * FROM todo_lists ORDER BY createdAtMillis DESC")
    fun observeTodoLists(): Flow<List<TodoListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodoList(entity: TodoListEntity)

    @Query("UPDATE todo_lists SET title = :title, colorKey = :colorKey, iconKey = :iconKey, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateTodoList(
        id: String,
        title: String,
        colorKey: String,
        iconKey: String,
        updatedAtMillis: Long,
    )

    @Query("DELETE FROM todo_lists WHERE id = :id")
    suspend fun deleteTodoList(id: String)

    // --- Todo Items ---
    @Query("SELECT * FROM todo_items ORDER BY completed ASC, createdAtMillis DESC")
    fun observeTodoItems(): Flow<List<TodoItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodoItem(entity: TodoItemEntity)

    @Query("UPDATE todo_items SET completed = :completed, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun setTodoItemCompleted(id: String, completed: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteTodoItem(id: String)

    @Query("DELETE FROM todo_items WHERE id IN (:ids)")
    suspend fun deleteTodoItemsByIds(ids: List<String>)

    // --- Birthdays ---
    @Query("SELECT * FROM birthdays ORDER BY month ASC, day ASC")
    fun observeBirthdays(): Flow<List<BirthdayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBirthday(entity: BirthdayEntity)

    @Query("UPDATE birthdays SET personName = :personName, day = :day, month = :month, birthYear = :birthYear, relation = :relation, giftIdeas = :giftIdeas, notifyDaysBefore = :notifyDaysBefore, notifyEnabled = :notifyEnabled, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateBirthday(
        id: String,
        personName: String,
        day: Int,
        month: Int,
        birthYear: Int?,
        relation: String,
        giftIdeas: String,
        notifyDaysBefore: Int,
        notifyEnabled: Boolean,
        updatedAtMillis: Long,
    )

    @Query("UPDATE birthdays SET notifyEnabled = :notifyEnabled, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun setBirthdayNotify(id: String, notifyEnabled: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM birthdays WHERE id = :id")
    suspend fun deleteBirthday(id: String)
}
