package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.RepeatMode
import com.example.ui.state.UiState
import com.example.ui.theme.LocalPriorityPalette
import com.example.ui.utils.formatReminderDateTime
import com.example.ui.utils.isOverdue
import java.util.Calendar

@Composable
fun RemindersScreen(
    remindersState: UiState<List<Reminder>>,
    selectedFilter: PriorityLevel?,
    showCompleted: Boolean,
    onSelectFilter: (PriorityLevel?) -> Unit,
    onToggleShowCompleted: () -> Unit,
    onToggleCompleted: (Reminder) -> Unit,
    onSaveReminder: (
        editingId: String?,
        title: String,
        notes: String,
        priority: PriorityLevel,
        dueAtMillis: Long,
        notifyEnabled: Boolean,
        repeatMode: RepeatMode,
        completed: Boolean,
    ) -> Unit,
    onDeleteReminder: (String) -> Unit,
) {
    var sheetReminder by remember { mutableStateOf<Reminder?>(null) }
    var isSheetOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        when (remindersState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(message = remindersState.message)
            }
            is UiState.Success -> {
                val allReminders = remindersState.data
                val filtered = remember(allReminders, selectedFilter, showCompleted) {
                    allReminders
                        .filter { rem ->
                            (selectedFilter == null || rem.priorityLevel() == selectedFilter) &&
                                (showCompleted || !rem.completed)
                        }
                        .sortedWith(
                            compareBy<Reminder> { it.completed }
                                .thenByDescending { it.priorityLevel().weight }
                                .thenBy { if (it.dueAtMillis == 0L) Long.MAX_VALUE else it.dueAtMillis }
                        )
                }

                val criticalCount = remember(allReminders) {
                    allReminders.count { !it.completed && it.priorityLevel() == PriorityLevel.CRITICAL }
                }
                val highCount = remember(allReminders) {
                    allReminders.count { !it.completed && it.priorityLevel() == PriorityLevel.HIGH }
                }
                val activeCount = remember(allReminders) {
                    allReminders.count { !it.completed }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        PrioritySummaryStrip(
                            criticalCount = criticalCount,
                            highCount = highCount,
                            activeCount = activeCount,
                        )
                    }

                    item {
                        PriorityFilterBar(
                            selectedFilter = selectedFilter,
                            showCompleted = showCompleted,
                            onSelectFilter = onSelectFilter,
                            onToggleShowCompleted = onToggleShowCompleted,
                        )
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateBanner(
                                icon = Icons.Rounded.NotificationsActive,
                                title = if (allReminders.isEmpty()) {
                                    "Напоминаний пока нет"
                                } else {
                                    "Нет задач по выбранному фильтру"
                                },
                                subtitle = "Нажмите «+», чтобы создать напоминание, выбрать цвет важности и настроить уведомление.",
                            )
                        }
                    } else {
                        items(filtered, key = { it.id.ifBlank { it.title + it.dueAtMillis } }) { reminder ->
                            ReminderPriorityCard(
                                reminder = reminder,
                                onToggleComplete = { onToggleCompleted(reminder) },
                                onClick = {
                                    sheetReminder = reminder
                                    isSheetOpen = true
                                },
                                onDelete = { onDeleteReminder(reminder.id) },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                sheetReminder = null
                isSheetOpen = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_reminder_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Добавить напоминание",
            )
        }
    }

    if (isSheetOpen) {
        AddEditReminderSheet(
            initialReminder = sheetReminder,
            onDismiss = { isSheetOpen = false },
            onSave = { title, notes, priority, dueAtMillis, notifyEnabled, repeatMode ->
                onSaveReminder(
                    sheetReminder?.id,
                    title,
                    notes,
                    priority,
                    dueAtMillis,
                    notifyEnabled,
                    repeatMode,
                    sheetReminder?.completed ?: false,
                )
                isSheetOpen = false
            },
        )
    }
}

@Composable
private fun PrioritySummaryStrip(
    criticalCount: Int,
    highCount: Int,
    activeCount: Int,
) {
    val palette = LocalPriorityPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SummaryStatPill(
            modifier = Modifier.weight(1f),
            label = "Срочно",
            count = criticalCount,
            accentColor = palette.critical.accent,
            containerColor = palette.critical.container,
        )
        SummaryStatPill(
            modifier = Modifier.weight(1f),
            label = "Важно",
            count = highCount,
            accentColor = palette.high.accent,
            containerColor = palette.high.container,
        )
        SummaryStatPill(
            modifier = Modifier.weight(1f),
            label = "Активных",
            count = activeCount,
            accentColor = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        )
    }
}

@Composable
private fun SummaryStatPill(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    accentColor: Color,
    containerColor: Color,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PriorityFilterBar(
    selectedFilter: PriorityLevel?,
    showCompleted: Boolean,
    onSelectFilter: (PriorityLevel?) -> Unit,
    onToggleShowCompleted: () -> Unit,
) {
    val palette = LocalPriorityPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = selectedFilter == null,
            onClick = { onSelectFilter(null) },
            label = { Text("Все") },
        )
        PriorityLevel.entries.forEach { level ->
            val visual = palette.forLevel(level)
            val isSelected = selectedFilter == level
            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(if (isSelected) null else level) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(visual.accent)
                    )
                },
                label = { Text(level.labelRu) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = visual.container,
                    selectedLabelColor = visual.accent,
                ),
            )
        }
        FilterChip(
            selected = showCompleted,
            onClick = onToggleShowCompleted,
            label = { Text(if (showCompleted) "Скрыть готовые" else "Готовые") },
        )
    }
}

@Composable
private fun ReminderPriorityCard(
    reminder: Reminder,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalPriorityPalette.current
    val level = reminder.priorityLevel()
    val visual = palette.forLevel(level)
    val overdue = isOverdue(reminder.dueAtMillis, reminder.completed)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (reminder.completed) 0.62f else 1f)
            .animateContentSize(animationSpec = spring())
            .clickable(onClick = onClick)
            .testTag("reminder_card_${reminder.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = visual.container),
        border = BorderStroke(1.2.dp, visual.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            // Vivid vertical importance accent bar
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .fillMaxHeight()
                    .background(visual.accent)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reminder_toggle_${reminder.id}"),
                ) {
                    Icon(
                        imageVector = if (reminder.completed) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.RadioButtonUnchecked
                        },
                        contentDescription = if (reminder.completed) "Снять отметку" else "Выполнить",
                        tint = visual.accent,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = visual.accent,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = level.labelRu.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = visual.onAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }

                        if (reminder.notifyEnabled && reminder.dueAtMillis > 0L) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Уведомление включено",
                                tint = visual.accent,
                                modifier = Modifier.size(16.dp),
                            )
                        } else if (!reminder.notifyEnabled) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsOff,
                                contentDescription = "Без уведомления",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        if (reminder.repeat() != RepeatMode.NONE) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = reminder.repeat().labelRu,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    Text(
                        text = reminder.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (reminder.completed) TextDecoration.LineThrough else null,
                    )

                    if (reminder.notes.isNotBlank()) {
                        Text(
                            text = reminder.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (reminder.dueAtMillis > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = null,
                                tint = if (overdue) palette.critical.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = formatReminderDateTime(reminder.dueAtMillis) +
                                    if (overdue) " • Просрочено" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (overdue) palette.critical.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (overdue) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Удалить напоминание",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditReminderSheet(
    initialReminder: Reminder?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        priority: PriorityLevel,
        dueAtMillis: Long,
        notifyEnabled: Boolean,
        repeatMode: RepeatMode,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = LocalPriorityPalette.current

    var title by remember { mutableStateOf(initialReminder?.title ?: "") }
    var notes by remember { mutableStateOf(initialReminder?.notes ?: "") }
    var priority by remember { mutableStateOf(initialReminder?.priorityLevel() ?: PriorityLevel.HIGH) }
    var dueAtMillis by remember {
        mutableLongStateOf(
            initialReminder?.dueAtMillis ?: (System.currentTimeMillis() + 60 * 60 * 1000L)
        )
    }
    var notifyEnabled by remember { mutableStateOf(initialReminder?.notifyEnabled ?: true) }
    var repeatMode by remember { mutableStateOf(initialReminder?.repeat() ?: RepeatMode.NONE) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (initialReminder == null) "Новое напоминание" else "Редактировать",
                style = MaterialTheme.typography.headlineSmall,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Что нужно напомнить?") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_title_input"),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 500) notes = it },
                label = { Text("Заметка или детали (необязательно)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Важность и цвет подсветки",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(PriorityLevel.CRITICAL, PriorityLevel.HIGH).forEach { level ->
                        PriorityChoiceCard(
                            modifier = Modifier.weight(1f),
                            level = level,
                            selected = priority == level,
                            onClick = { priority = level },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(PriorityLevel.MEDIUM, PriorityLevel.LOW).forEach { level ->
                        PriorityChoiceCard(
                            modifier = Modifier.weight(1f),
                            level = level,
                            selected = priority == level,
                            onClick = { priority = level },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Дата и время: ${formatReminderDateTime(dueAtMillis)}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { dueAtMillis = System.currentTimeMillis() + 15 * 60 * 1000L },
                        label = { Text("+15 мин") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = { dueAtMillis = System.currentTimeMillis() + 60 * 60 * 1000L },
                        label = { Text("+1 час") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                add(Calendar.DAY_OF_YEAR, 1)
                                set(Calendar.HOUR_OF_DAY, 9)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                            }
                            dueAtMillis = cal.timeInMillis
                        },
                        label = { Text("Завтра 09:00") },
                    )
                    FilterChip(
                        selected = dueAtMillis == 0L,
                        onClick = {
                            dueAtMillis = 0L
                            notifyEnabled = false
                        },
                        label = { Text("Без времени") },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Дата")
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Время")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Отправить уведомление", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (dueAtMillis > 0L) "Напомнит точно в указанное время" else "Укажите время для уведомления",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = notifyEnabled && dueAtMillis > 0L,
                    onCheckedChange = { enabled ->
                        if (enabled && dueAtMillis == 0L) {
                            dueAtMillis = System.currentTimeMillis() + 60 * 60 * 1000L
                        }
                        notifyEnabled = enabled
                    },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Повтор", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RepeatMode.entries.forEach { mode ->
                        FilterChip(
                            selected = repeatMode == mode,
                            onClick = { repeatMode = mode },
                            label = { Text(mode.labelRu) },
                        )
                    }
                }
            }

            val selectedVisual = palette.forLevel(priority)
            Button(
                onClick = {
                    if (title.trim().isNotEmpty()) {
                        onSave(title, notes, priority, dueAtMillis, notifyEnabled && dueAtMillis > 0L, repeatMode)
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedVisual.accent,
                    contentColor = selectedVisual.onAccent,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_reminder_button"),
            ) {
                Text(
                    text = if (initialReminder == null) "Сохранить напоминание" else "Обновить",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }

    if (showDatePicker) {
        val baseMillis = if (dueAtMillis > 0L) dueAtMillis else System.currentTimeMillis()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = baseMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            val currentCal = Calendar.getInstance().apply {
                                timeInMillis = if (dueAtMillis > 0L) dueAtMillis else System.currentTimeMillis()
                            }
                            val pickedCal = Calendar.getInstance().apply { timeInMillis = picked }
                            pickedCal.set(Calendar.HOUR_OF_DAY, currentCal.get(Calendar.HOUR_OF_DAY))
                            pickedCal.set(Calendar.MINUTE, currentCal.get(Calendar.MINUTE))
                            pickedCal.set(Calendar.SECOND, 0)
                            dueAtMillis = pickedCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = if (dueAtMillis > 0L) dueAtMillis else System.currentTimeMillis()
        }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updatedCal = Calendar.getInstance().apply {
                            timeInMillis = if (dueAtMillis > 0L) dueAtMillis else System.currentTimeMillis()
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                        }
                        dueAtMillis = updatedCal.timeInMillis
                        showTimePicker = false
                    }
                ) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Отмена") }
            },
            title = { Text("Выберите время") },
            text = { TimePicker(state = timeState) },
        )
    }
}

@Composable
private fun PriorityChoiceCard(
    modifier: Modifier = Modifier,
    level: PriorityLevel,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val visual = LocalPriorityPalette.current.forLevel(level)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("priority_choice_${level.name}"),
        color = if (selected) visual.accent else visual.container,
        border = BorderStroke(if (selected) 2.dp else 1.dp, visual.accent),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (selected) visual.onAccent else visual.accent)
            )
            Text(
                text = level.labelRu,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) visual.onAccent else visual.accent,
            )
        }
    }
}
