package com.example.ui.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val ruLocale = Locale.forLanguageTag("ru-RU")

private val monthNamesGenitive = arrayOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

val monthNamesNominative = arrayOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)

fun formatReminderDateTime(millis: Long): String {
    if (millis <= 0L) return "Без времени"
    val target = Calendar.getInstance().apply { timeInMillis = millis }
    val today = Calendar.getInstance()
    val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

    val timeStr = SimpleDateFormat("HH:mm", ruLocale).format(Date(millis))
    return when {
        isSameDay(target, today) -> "Сегодня, $timeStr"
        isSameDay(target, tomorrow) -> "Завтра, $timeStr"
        target.get(Calendar.YEAR) == today.get(Calendar.YEAR) -> {
            val dayMonth = SimpleDateFormat("d MMM", ruLocale).format(Date(millis))
            "$dayMonth, $timeStr"
        }
        else -> SimpleDateFormat("d MMM yyyy, HH:mm", ruLocale).format(Date(millis))
    }
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

fun isOverdue(millis: Long, completed: Boolean): Boolean =
    !completed && millis > 0L && millis < System.currentTimeMillis()

fun formatBirthdayDate(day: Int, month: Int): String {
    val safeMonth = month.coerceIn(1, 12)
    return "$day ${monthNamesGenitive[safeMonth - 1]}"
}

fun daysUntilBirthday(day: Int, month: Int): Int {
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun buildTarget(year: Int): Calendar = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxDay))
    }

    var target = buildTarget(today.get(Calendar.YEAR))
    if (target.timeInMillis < today.timeInMillis) {
        target = buildTarget(today.get(Calendar.YEAR) + 1)
    }
    val diffMillis = target.timeInMillis - today.timeInMillis
    return (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
}

fun nextTurningAge(birthYear: Int?, day: Int, month: Int): Int? {
    if (birthYear == null) return null
    val today = Calendar.getInstance()
    val currentYear = today.get(Calendar.YEAR)
    val thisYearBirthday = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, currentYear)
        set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxDay))
    }
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val targetYear = if (thisYearBirthday.timeInMillis < todayStart.timeInMillis) {
        currentYear + 1
    } else {
        currentYear
    }
    return (targetYear - birthYear).coerceAtLeast(0)
}

fun formatDaysLeftRu(days: Int): String = when (days) {
    0 -> "Сегодня!"
    1 -> "Завтра"
    else -> "Через $days ${pluralDaysRu(days)}"
}

fun formatAgeTurningRu(age: Int): String = "Исполняется $age ${pluralYearsRu(age)}"

private fun pluralDaysRu(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..19 -> "дней"
        mod10 == 1 -> "день"
        mod10 in 2..4 -> "дня"
        else -> "дней"
    }
}

private fun pluralYearsRu(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..19 -> "лет"
        mod10 == 1 -> "год"
        mod10 in 2..4 -> "года"
        else -> "лет"
    }
}
