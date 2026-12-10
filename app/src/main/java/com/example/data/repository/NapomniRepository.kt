package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Birthday
import com.example.data.model.ListColorKey
import com.example.data.model.ListIconKey
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.RepeatMode
import com.example.data.model.TodoItem
import com.example.data.model.TodoList
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NapomniRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Требуется вход через Google для работы с данными.")
    }

    private fun <T> observeCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>,
    ): Flow<List<T>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val uid = requireUserId()
        check(uid == userId) { "Active user mismatch" }
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeReminders(userId: String): Flow<List<Reminder>> =
        observeCollection(userId, "reminders", Reminder::class.java)

    fun observeTodoLists(userId: String): Flow<List<TodoList>> =
        observeCollection(userId, "todoLists", TodoList::class.java)

    fun observeTodoItems(userId: String): Flow<List<TodoItem>> =
        observeCollection(userId, "todoItems", TodoItem::class.java)

    fun observeBirthdays(userId: String): Flow<List<Birthday>> =
        observeCollection(userId, "birthdays", Birthday::class.java)

    // --- Reminders CRUD ---

    suspend fun addReminder(
        title: String,
        notes: String,
        priority: PriorityLevel,
        dueAtMillis: Long,
        notifyEnabled: Boolean,
        repeatMode: RepeatMode,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanNotes = notes.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "Название должно быть от 1 до 120 символов"
            }
            require(cleanNotes.length <= 500) { "Заметка слишком длинная (макс. 500 символов)" }
            require(dueAtMillis >= 0L) { "Некорректное время напоминания" }

            val docRef = db.collection("users").document(uid).collection("reminders").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "notes" to cleanNotes,
                "priority" to priority.name,
                "dueAtMillis" to dueAtMillis,
                "notifyEnabled" to notifyEnabled,
                "repeatMode" to repeatMode.name,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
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
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            require(reminderId.isNotBlank()) { "ID напоминания не указан" }
            val cleanTitle = title.trim()
            val cleanNotes = notes.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "Название должно быть от 1 до 120 символов"
            }
            require(cleanNotes.length <= 500) { "Заметка слишком длинная" }
            require(dueAtMillis >= 0L) { "Некорректное время напоминания" }

            val docRef = db.collection("users").document(uid)
                .collection("reminders").document(reminderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "notes" to cleanNotes,
                    "priority" to priority.name,
                    "dueAtMillis" to dueAtMillis,
                    "notifyEnabled" to notifyEnabled,
                    "repeatMode" to repeatMode.name,
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            require(reminderId.isNotBlank()) { "ID напоминания не указан" }
            val docRef = db.collection("users").document(uid)
                .collection("reminders").document(reminderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            require(reminderId.isNotBlank()) { "ID напоминания не указан" }
            val docRef = db.collection("users").document(uid)
                .collection("reminders").document(reminderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Todo Lists & Items CRUD ---

    suspend fun addTodoList(
        title: String,
        colorKey: ListColorKey,
        iconKey: ListIconKey,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/todoLists"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 80) {
                "Название списка должно быть от 1 до 80 символов"
            }
            val docRef = db.collection("users").document(uid).collection("todoLists").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "colorKey" to colorKey.name,
                    "iconKey" to iconKey.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTodoList(
        listId: String,
        title: String,
        colorKey: ListColorKey,
        iconKey: ListIconKey,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/todoLists/$listId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(listId.isNotBlank()) { "ID списка не указан" }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 80) {
                "Название списка должно быть от 1 до 80 символов"
            }
            val docRef = db.collection("users").document(uid).collection("todoLists").document(listId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "colorKey" to colorKey.name,
                    "iconKey" to iconKey.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTodoListWithItems(listId: String, itemIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/todoLists/$listId"
        return try {
            val uid = requireUserId()
            require(listId.isNotBlank()) { "ID списка не указан" }
            val userDoc = db.collection("users").document(uid)
            docPath = userDoc.collection("todoLists").document(listId).path
            val batch = db.batch()
            itemIds.forEach { itemId ->
                if (itemId.isNotBlank()) {
                    batch.delete(userDoc.collection("todoItems").document(itemId))
                }
            }
            batch.delete(userDoc.collection("todoLists").document(listId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTodoItem(
        listId: String,
        title: String,
        priority: PriorityLevel,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/todoItems"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(listId.isNotBlank()) { "ID списка не указан" }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 140) {
                "Задача должна быть от 1 до 140 символов"
            }
            val docRef = db.collection("users").document(uid).collection("todoItems").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "listId" to listId,
                    "title" to cleanTitle,
                    "completed" to false,
                    "priority" to priority.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTodoItemCompleted(itemId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/todoItems/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "ID задачи не указан" }
            val docRef = db.collection("users").document(uid).collection("todoItems").document(itemId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTodoItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/todoItems/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "ID задачи не указан" }
            val docRef = db.collection("users").document(uid).collection("todoItems").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCompletedTodoItems(itemIds: List<String>): Result<Unit> {
        val docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/todoItems"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val batch = db.batch()
            itemIds.forEach { itemId ->
                if (itemId.isNotBlank()) {
                    batch.delete(userDoc.collection("todoItems").document(itemId))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Birthdays CRUD ---

    suspend fun addBirthday(
        personName: String,
        day: Int,
        month: Int,
        birthYear: Int?,
        relation: String,
        giftIdeas: String,
        notifyDaysBefore: Int,
        notifyEnabled: Boolean,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/birthdays"
        return try {
            val uid = requireUserId()
            val cleanName = personName.trim()
            val cleanRelation = relation.trim()
            val cleanGifts = giftIdeas.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) {
                "Имя должно быть от 1 до 80 символов"
            }
            require(day in 1..31 && month in 1..12) { "Некорректная дата рождения" }
            if (birthYear != null) {
                require(birthYear in 1900..2026) { "Год рождения должен быть от 1900 до 2026" }
            }
            require(cleanRelation.length <= 40) { "Поле «Кем приходится» слишком длинное" }
            require(cleanGifts.length <= 400) { "Идеи подарков слишком длинные" }
            require(notifyDaysBefore in 0..30) { "Уведомление: от 0 до 30 дней" }

            val docRef = db.collection("users").document(uid).collection("birthdays").document()
            docPath = docRef.path
            @Suppress("UNCHECKED_CAST")
            val payload = mapOf(
                "userId" to uid,
                "personName" to cleanName,
                "day" to day,
                "month" to month,
                "birthYear" to birthYear,
                "relation" to cleanRelation,
                "giftIdeas" to cleanGifts,
                "notifyDaysBefore" to notifyDaysBefore,
                "notifyEnabled" to notifyEnabled,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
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
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/birthdays/$birthdayId"
        return try {
            val uid = requireUserId()
            require(birthdayId.isNotBlank()) { "ID дня рождения не указан" }
            val cleanName = personName.trim()
            val cleanRelation = relation.trim()
            val cleanGifts = giftIdeas.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) {
                "Имя должно быть от 1 до 80 символов"
            }
            require(day in 1..31 && month in 1..12) { "Некорректная дата рождения" }
            if (birthYear != null) {
                require(birthYear in 1900..2026) { "Год рождения должен быть от 1900 до 2026" }
            }
            require(cleanRelation.length <= 40) { "Поле «Кем приходится» слишком длинное" }
            require(cleanGifts.length <= 400) { "Идеи подарков слишком длинные" }
            require(notifyDaysBefore in 0..30) { "Уведомление: от 0 до 30 дней" }

            val docRef = db.collection("users").document(uid)
                .collection("birthdays").document(birthdayId)
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "personName" to cleanName,
                "day" to day,
                "month" to month,
                "birthYear" to (birthYear ?: FieldValue.delete()),
                "relation" to cleanRelation,
                "giftIdeas" to cleanGifts,
                "notifyDaysBefore" to notifyDaysBefore,
                "notifyEnabled" to notifyEnabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBirthdayNotify(birthdayId: String, notifyEnabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/birthdays/$birthdayId"
        return try {
            val uid = requireUserId()
            require(birthdayId.isNotBlank()) { "ID дня рождения не указан" }
            val docRef = db.collection("users").document(uid)
                .collection("birthdays").document(birthdayId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "notifyEnabled" to notifyEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBirthday(birthdayId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/birthdays/$birthdayId"
        return try {
            val uid = requireUserId()
            require(birthdayId.isNotBlank()) { "ID дня рождения не указан" }
            val docRef = db.collection("users").document(uid)
                .collection("birthdays").document(birthdayId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
