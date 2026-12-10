package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PriorityLevel(val labelRu: String, val shortRu: String, val weight: Int) {
    CRITICAL("Срочно", "Срочно", 4),
    HIGH("Важно", "Важно", 3),
    MEDIUM("Обычно", "Обычно", 2),
    LOW("Неспешно", "Низкий", 1);

    companion object {
        fun fromRaw(raw: String?): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class RepeatMode(val labelRu: String) {
    NONE("Один раз"),
    DAILY("Каждый день"),
    WEEKLY("Каждую неделю"),
    MONTHLY("Каждый месяц");

    companion object {
        fun fromRaw(raw: String?): RepeatMode =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ListColorKey(val labelRu: String) {
    CORAL("Коралл"),
    AMBER("Янтарь"),
    EMERALD("Изумруд"),
    AZURE("Лазурь"),
    VIOLET("Аметист"),
    ROSE("Роза");

    companion object {
        fun fromRaw(raw: String?): ListColorKey =
            entries.firstOrNull { it.name == raw } ?: AZURE
    }
}

enum class ListIconKey(val labelRu: String) {
    LIST("Список"),
    CART("Покупки"),
    WORK("Работа"),
    HOME("Дом"),
    STAR("Важное"),
    HEART("Личное");

    companion object {
        fun fromRaw(raw: String?): ListIconKey =
            entries.firstOrNull { it.name == raw } ?: LIST
    }
}

@Keep
@IgnoreExtraProperties
data class Reminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val priority: String = PriorityLevel.MEDIUM.name,
    val dueAtMillis: Long = 0L,
    val notifyEnabled: Boolean = true,
    val repeatMode: String = RepeatMode.NONE.name,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun priorityLevel(): PriorityLevel = PriorityLevel.fromRaw(priority)
    fun repeat(): RepeatMode = RepeatMode.fromRaw(repeatMode)
}

@Keep
@IgnoreExtraProperties
data class TodoList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val colorKey: String = ListColorKey.AZURE.name,
    val iconKey: String = ListIconKey.LIST.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun color(): ListColorKey = ListColorKey.fromRaw(colorKey)
    fun icon(): ListIconKey = ListIconKey.fromRaw(iconKey)
}

@Keep
@IgnoreExtraProperties
data class TodoItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listId: String = "",
    val title: String = "",
    val completed: Boolean = false,
    val priority: String = PriorityLevel.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun priorityLevel(): PriorityLevel = PriorityLevel.fromRaw(priority)
}

@Keep
@IgnoreExtraProperties
data class Birthday(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val day: Int = 1,
    val month: Int = 1,
    val birthYear: Int? = null,
    val relation: String = "",
    val giftIdeas: String = "",
    val notifyDaysBefore: Int = 1,
    val notifyEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
