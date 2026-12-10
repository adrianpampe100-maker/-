package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ListColorKey
import com.example.data.model.ListIconKey
import com.example.data.model.PriorityLevel
import com.example.data.model.TodoItem
import com.example.data.model.TodoList
import com.example.ui.state.UiState
import com.example.ui.theme.LocalPriorityPalette
import com.example.ui.theme.toAccentColor

@Composable
fun TodoListsScreen(
    listsState: UiState<List<TodoList>>,
    itemsState: UiState<List<TodoItem>>,
    selectedListId: String?,
    onSelectList: (String?) -> Unit,
    onSaveList: (editingId: String?, title: String, colorKey: ListColorKey, iconKey: ListIconKey) -> Unit,
    onDeleteList: (listId: String, itemIds: List<String>) -> Unit,
    onAddItem: (listId: String, title: String, priority: PriorityLevel) -> Unit,
    onToggleItem: (TodoItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearCompleted: (List<String>) -> Unit,
) {
    var editingList by remember { mutableStateOf<TodoList?>(null) }
    var isListSheetOpen by remember { mutableStateOf(false) }

    val lists = (listsState as? UiState.Success)?.data.orEmpty()
    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()
    val activeList = remember(lists, selectedListId) {
        lists.firstOrNull { it.id == selectedListId }
    }

    AnimatedContent(targetState = activeList, label = "todo_navigation") { currentList ->
        if (currentList != null) {
            BackHandler { onSelectList(null) }
            val listItems = remember(allItems, currentList.id) {
                allItems.filter { it.listId == currentList.id }
                    .sortedWith(
                        compareBy<TodoItem> { it.completed }
                            .thenByDescending { it.priorityLevel().weight }
                    )
            }
            TodoListDetailView(
                todoList = currentList,
                items = listItems,
                onBack = { onSelectList(null) },
                onEditList = {
                    editingList = currentList
                    isListSheetOpen = true
                },
                onDeleteList = {
                    onDeleteList(currentList.id, listItems.map { it.id })
                    onSelectList(null)
                },
                onAddItem = { title, priority -> onAddItem(currentList.id, title, priority) },
                onToggleItem = onToggleItem,
                onDeleteItem = onDeleteItem,
                onClearCompleted = {
                    onClearCompleted(listItems.filter { it.completed }.map { it.id })
                },
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    listsState is UiState.Loading || itemsState is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    listsState is UiState.Error -> {
                        ErrorStateCard(message = listsState.message)
                    }
                    itemsState is UiState.Error -> {
                        ErrorStateCard(message = itemsState.message)
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (lists.isEmpty()) {
                                item {
                                    EmptyStateBanner(
                                        icon = Icons.Rounded.Checklist,
                                        title = "Создайте первый список дел",
                                        subtitle = "Списки покупок, рабочие задачи, сборы в поездку или идеи — всё с прогрессом выполнения.",
                                    )
                                }
                            } else {
                                items(lists, key = { it.id.ifBlank { it.title } }) { list ->
                                    val itemsInList = remember(allItems, list.id) {
                                        allItems.filter { it.listId == list.id }
                                    }
                                    TodoListOverviewCard(
                                        todoList = list,
                                        totalCount = itemsInList.size,
                                        completedCount = itemsInList.count { it.completed },
                                        onClick = { onSelectList(list.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                FloatingActionButton(
                    onClick = {
                        editingList = null
                        isListSheetOpen = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(20.dp)
                        .testTag("add_todo_list_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Создать список дел")
                }
            }
        }
    }

    if (isListSheetOpen) {
        AddEditTodoListSheet(
            initialList = editingList,
            onDismiss = { isListSheetOpen = false },
            onSave = { title, colorKey, iconKey ->
                onSaveList(editingList?.id, title, colorKey, iconKey)
                isListSheetOpen = false
            },
        )
    }
}

@Composable
private fun TodoListOverviewCard(
    todoList: TodoList,
    totalCount: Int,
    completedCount: Int,
    onClick: () -> Unit,
) {
    val accent = todoList.color().toAccentColor()
    val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("todo_list_card_${todoList.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = todoList.icon().toImageVector(),
                        contentDescription = todoList.title,
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = todoList.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (totalCount == 0) {
                            "Пустой список"
                        } else {
                            "Выполнено $completedCount из $totalCount"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = accent.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun TodoListDetailView(
    todoList: TodoList,
    items: List<TodoItem>,
    onBack: () -> Unit,
    onEditList: () -> Unit,
    onDeleteList: () -> Unit,
    onAddItem: (title: String, priority: PriorityLevel) -> Unit,
    onToggleItem: (TodoItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearCompleted: () -> Unit,
) {
    val accent = todoList.color().toAccentColor()
    val palette = LocalPriorityPalette.current
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskPriority by remember { mutableStateOf(PriorityLevel.MEDIUM) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val completedCount = items.count { it.completed }

    Column(modifier = Modifier.fillMaxSize()) {
        // Detail Header
        Surface(
            color = accent.copy(alpha = 0.12f),
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад к спискам",
                        )
                    }
                    Icon(
                        imageVector = todoList.icon().toImageVector(),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = todoList.title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (completedCount > 0) {
                        IconButton(
                            onClick = onClearCompleted,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = "Очистить выполненные",
                                tint = accent,
                            )
                        }
                    }
                    IconButton(
                        onClick = onEditList,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Изменить список")
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Удалить список",
                            tint = palette.critical.accent,
                        )
                    }
                }

                // Inline Quick-Add Bar with Priority Color Dots
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = newTaskTitle,
                                onValueChange = { if (it.length <= 140) newTaskTitle = it },
                                placeholder = { Text("Добавить пункт в список...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("todo_item_input"),
                            )
                            Button(
                                onClick = {
                                    if (newTaskTitle.trim().isNotEmpty()) {
                                        onAddItem(newTaskTitle, newTaskPriority)
                                        newTaskTitle = ""
                                    }
                                },
                                enabled = newTaskTitle.trim().isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("add_todo_item_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Добавить дело")
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Важность:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            PriorityLevel.entries.forEach { level ->
                                val vis = palette.forLevel(level)
                                val selected = newTaskPriority == level
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { newTaskPriority = level },
                                    color = if (selected) vis.accent else vis.container,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = level.shortRu,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) vis.onAccent else vis.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (items.isEmpty()) {
                item {
                    EmptyStateBanner(
                        icon = Icons.Rounded.Checklist,
                        title = "В этом списке пока пусто",
                        subtitle = "Добавьте первый пункт выше и выберите его важность.",
                    )
                }
            } else {
                items(items, key = { it.id.ifBlank { it.title } }) { item ->
                    val vis = palette.forLevel(item.priorityLevel())
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (item.completed) 0.58f else 1f)
                            .animateContentSize(animationSpec = spring()),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = vis.container),
                        border = BorderStroke(1.dp, vis.border),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onToggleItem(item) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = if (item.completed) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = "Отметить",
                                    tint = vis.accent,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = if (item.completed) TextDecoration.LineThrough else null,
                                )
                                Text(
                                    text = item.priorityLevel().labelRu,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vis.accent,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteItem(item.id) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Удалить пункт",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить список «${todoList.title}»?") },
            text = { Text("Все пункты внутри этого списка также будут удалены.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteList()
                    }
                ) {
                    Text("Удалить", color = palette.critical.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditTodoListSheet(
    initialList: TodoList?,
    onDismiss: () -> Unit,
    onSave: (title: String, colorKey: ListColorKey, iconKey: ListIconKey) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialList?.title ?: "") }
    var colorKey by remember { mutableStateOf(initialList?.color() ?: ListColorKey.AZURE) }
    var iconKey by remember { mutableStateOf(initialList?.icon() ?: ListIconKey.LIST) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (initialList == null) "Новый список дел" else "Настройки списка",
                style = MaterialTheme.typography.headlineSmall,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Название (например: Покупки, Работа)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("todo_list_title_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Цвет списка", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ListColorKey.entries.forEach { key ->
                        val color = key.toAccentColor()
                        val selected = colorKey == key
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { colorKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = key.labelRu,
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Иконка", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ListIconKey.entries.forEach { key ->
                        val selected = iconKey == key
                        val accent = colorKey.toAccentColor()
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { iconKey = key },
                            color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = key.toImageVector(),
                                    contentDescription = key.labelRu,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = key.labelRu,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (title.trim().isNotEmpty()) {
                        onSave(title, colorKey, iconKey)
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = colorKey.toAccentColor()),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_todo_list_button"),
            ) {
                Text(
                    text = if (initialList == null) "Создать список" else "Сохранить",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

private fun ListIconKey.toImageVector(): ImageVector = when (this) {
    ListIconKey.LIST -> Icons.AutoMirrored.Rounded.List
    ListIconKey.CART -> Icons.Rounded.ShoppingCart
    ListIconKey.WORK -> Icons.Rounded.Work
    ListIconKey.HOME -> Icons.Rounded.Home
    ListIconKey.STAR -> Icons.Rounded.Star
    ListIconKey.HEART -> Icons.Rounded.Favorite
}
