package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Birthday
import com.example.ui.state.UiState
import com.example.ui.theme.LocalPriorityPalette
import com.example.ui.utils.daysUntilBirthday
import com.example.ui.utils.formatAgeTurningRu
import com.example.ui.utils.formatBirthdayDate
import com.example.ui.utils.formatDaysLeftRu
import com.example.ui.utils.monthNamesNominative
import com.example.ui.utils.nextTurningAge

@Composable
fun BirthdaysScreen(
    birthdaysState: UiState<List<Birthday>>,
    onSaveBirthday: (
        editingId: String?,
        personName: String,
        day: Int,
        month: Int,
        birthYear: Int?,
        relation: String,
        giftIdeas: String,
        notifyDaysBefore: Int,
        notifyEnabled: Boolean,
    ) -> Unit,
    onToggleNotify: (Birthday) -> Unit,
    onDeleteBirthday: (String) -> Unit,
) {
    var sheetBirthday by remember { mutableStateOf<Birthday?>(null) }
    var isSheetOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        when (birthdaysState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(message = birthdaysState.message)
            }
            is UiState.Success -> {
                val sorted = remember(birthdaysState.data) {
                    birthdaysState.data.sortedBy { daysUntilBirthday(it.day, it.month) }
                }
                val nearest = sorted.firstOrNull()

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        BirthdayHeroBanner(nearestBirthday = nearest)
                    }

                    if (sorted.isEmpty()) {
                        item {
                            EmptyStateBanner(
                                icon = Icons.Rounded.Cake,
                                title = "Добавьте важные даты",
                                subtitle = "Сохраните дни рождения друзей и близких, идеи подарков и выберите, за сколько дней напомнить.",
                            )
                        }
                    } else {
                        items(sorted, key = { it.id.ifBlank { it.personName + it.day + it.month } }) { birthday ->
                            BirthdayCard(
                                birthday = birthday,
                                onToggleNotify = { onToggleNotify(birthday) },
                                onClick = {
                                    sheetBirthday = birthday
                                    isSheetOpen = true
                                },
                                onDelete = { onDeleteBirthday(birthday.id) },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                sheetBirthday = null
                isSheetOpen = true
            },
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_birthday_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Добавить день рождения")
        }
    }

    if (isSheetOpen) {
        AddEditBirthdaySheet(
            initialBirthday = sheetBirthday,
            onDismiss = { isSheetOpen = false },
            onSave = { name, day, month, year, relation, gifts, daysBefore, notify ->
                onSaveBirthday(
                    sheetBirthday?.id,
                    name,
                    day,
                    month,
                    year,
                    relation,
                    gifts,
                    daysBefore,
                    notify,
                )
                isSheetOpen = false
            },
        )
    }
}

@Composable
private fun BirthdayHeroBanner(nearestBirthday: Birthday?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(24.dp)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_birthday_banner_1796920260107),
            contentDescription = "Дни рождения",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xD9121324),
                            Color(0x55121324),
                        )
                    )
                )
                .padding(18.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            if (nearestBirthday != null) {
                val daysLeft = daysUntilBirthday(nearestBirthday.day, nearestBirthday.month)
                val age = nextTurningAge(nearestBirthday.birthYear, nearestBirthday.day, nearestBirthday.month)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = formatDaysLeftRu(daysLeft).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = nearestBirthday.personName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = buildString {
                            append(formatBirthdayDate(nearestBirthday.day, nearestBirthday.month))
                            if (age != null) {
                                append(" • ")
                                append(formatAgeTurningRu(age))
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Календарь праздников",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "Уведомления придут заранее в 09:00, чтобы вы успели выбрать подарок",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BirthdayCard(
    birthday: Birthday,
    onToggleNotify: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalPriorityPalette.current
    val daysLeft = remember(birthday.day, birthday.month) {
        daysUntilBirthday(birthday.day, birthday.month)
    }
    val turningAge = remember(birthday.birthYear, birthday.day, birthday.month) {
        nextTurningAge(birthday.birthYear, birthday.day, birthday.month)
    }
    val isSoon = daysLeft <= 3

    val containerColor = if (isSoon) palette.high.container else MaterialTheme.colorScheme.surface
    val borderColor = if (isSoon) palette.high.border else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val badgeColor = when {
        daysLeft == 0 -> palette.critical.accent
        daysLeft <= 7 -> palette.high.accent
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("birthday_card_${birthday.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = badgeColor.copy(alpha = 0.14f),
                modifier = Modifier.size(54.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = birthday.day.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = monthNamesNominative[(birthday.month - 1).coerceIn(0, 11)].take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = birthday.personName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        color = badgeColor,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = formatDaysLeftRu(daysLeft),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                val metaParts = buildList {
                    if (birthday.relation.isNotBlank()) add(birthday.relation)
                    if (turningAge != null) add(formatAgeTurningRu(turningAge))
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (birthday.giftIdeas.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = birthday.giftIdeas,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleNotify,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (birthday.notifyEnabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Outlined.NotificationsOff
                    },
                    contentDescription = "Переключить уведомление",
                    tint = if (birthday.notifyEnabled) badgeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditBirthdaySheet(
    initialBirthday: Birthday?,
    onDismiss: () -> Unit,
    onSave: (
        personName: String,
        day: Int,
        month: Int,
        birthYear: Int?,
        relation: String,
        giftIdeas: String,
        notifyDaysBefore: Int,
        notifyEnabled: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var personName by remember { mutableStateOf(initialBirthday?.personName ?: "") }
    var day by remember { mutableIntStateOf(initialBirthday?.day ?: 15) }
    var month by remember { mutableIntStateOf(initialBirthday?.month ?: 5) }
    var birthYearText by remember { mutableStateOf(initialBirthday?.birthYear?.toString() ?: "") }
    var relation by remember { mutableStateOf(initialBirthday?.relation ?: "") }
    var giftIdeas by remember { mutableStateOf(initialBirthday?.giftIdeas ?: "") }
    var notifyDaysBefore by remember { mutableIntStateOf(initialBirthday?.notifyDaysBefore ?: 1) }
    var notifyEnabled by remember { mutableStateOf(initialBirthday?.notifyEnabled ?: true) }

    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }

    val parsedYear = birthYearText.toIntOrNull()?.takeIf { it in 1900..2026 }
    val yearValid = birthYearText.isBlank() || parsedYear != null

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (initialBirthday == null) "Новый день рождения" else "Редактировать дату",
                style = MaterialTheme.typography.headlineSmall,
            )

            OutlinedTextField(
                value = personName,
                onValueChange = { if (it.length <= 80) personName = it },
                label = { Text("Имя именинника") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("birthday_name_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExposedDropdownMenuBox(
                    expanded = dayExpanded,
                    onExpandedChange = { dayExpanded = it },
                    modifier = Modifier.weight(0.9f),
                ) {
                    OutlinedTextField(
                        value = day.toString(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("День") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = dayExpanded,
                        onDismissRequest = { dayExpanded = false },
                    ) {
                        (1..31).forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d.toString()) },
                                onClick = {
                                    day = d
                                    dayExpanded = false
                                },
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = it },
                    modifier = Modifier.weight(1.4f),
                ) {
                    OutlinedTextField(
                        value = monthNamesNominative[(month - 1).coerceIn(0, 11)],
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Месяц") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false },
                    ) {
                        monthNamesNominative.forEachIndexed { index, name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    month = index + 1
                                    monthExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = birthYearText,
                onValueChange = { input ->
                    if (input.length <= 4 && input.all { it.isDigit() }) {
                        birthYearText = input
                    }
                },
                label = { Text("Год рождения (необязательно)") },
                isError = !yearValid,
                supportingText = if (!yearValid) {
                    { Text("Укажите год от 1900 до 2026") }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = relation,
                    onValueChange = { if (it.length <= 40) relation = it },
                    label = { Text("Кто это (Семья, Друг, Коллега)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Семья", "Друг", "Коллега", "Близкие").forEach { tag ->
                        FilterChip(
                            selected = relation == tag,
                            onClick = { relation = tag },
                            label = { Text(tag) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = giftIdeas,
                onValueChange = { if (it.length <= 400) giftIdeas = it },
                label = { Text("Идеи подарка (необязательно)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Уведомление в 09:00", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = notifyEnabled,
                    onCheckedChange = { notifyEnabled = it },
                )
            }

            if (notifyEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0 to "В день", 1 to "За 1 день", 3 to "За 3 дня", 7 to "За 7 дней").forEach { (days, label) ->
                        FilterChip(
                            selected = notifyDaysBefore == days,
                            onClick = { notifyDaysBefore = days },
                            label = { Text(label) },
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (personName.trim().isNotEmpty() && yearValid) {
                        onSave(personName, day, month, parsedYear, relation, giftIdeas, notifyDaysBefore, notifyEnabled)
                    }
                },
                enabled = personName.trim().isNotEmpty() && yearValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_birthday_button"),
            ) {
                Text(
                    text = if (initialBirthday == null) "Сохранить дату" else "Обновить",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
