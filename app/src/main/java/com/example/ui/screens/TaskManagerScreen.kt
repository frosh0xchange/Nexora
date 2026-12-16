package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskItemType
import com.example.data.model.TaskPriority
import com.example.data.model.UiState
import com.example.ui.AiStreamState
import com.example.ui.components.AiOutputCard
import com.example.ui.components.NexoraCard
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.NexoraTheme

private enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    NOTES("Notes"),
    GOALS("Goals"),
    PLANNER("Planner")
}

@Composable
fun TaskManagerScreen(
    tasksState: UiState<List<TaskItem>>,
    helperInsightState: AiStreamState,
    onAddTask: (title: String, notes: String, category: TaskCategory, priority: TaskPriority) -> Unit,
    onUpdateTask: (taskId: String, title: String, notes: String, category: TaskCategory, priority: TaskPriority) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onBreakDownTask: (TaskItem) -> Unit,
    onDismissInsight: () -> Unit,
    onAddTaskFull: ((title: String, notes: String, category: TaskCategory, priority: TaskPriority, itemType: TaskItemType, dueDateLabel: String, reminderText: String) -> Unit)? = null,
    onUpdateTaskFull: ((taskId: String, title: String, notes: String, category: TaskCategory, priority: TaskPriority, itemType: TaskItemType, dueDateLabel: String, reminderText: String) -> Unit)? = null
) {
    val colors = NexoraTheme.colors
    var filter by remember { mutableStateOf(TaskFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val filteredTasks = remember(tasks, filter, searchQuery) {
        val byTab = when (filter) {
            TaskFilter.ALL -> tasks
            TaskFilter.ACTIVE -> tasks.filter { !it.completed }
            TaskFilter.COMPLETED -> tasks.filter { it.completed }
            TaskFilter.NOTES -> tasks.filter { TaskItemType.fromRaw(it.itemType) == TaskItemType.NOTE }
            TaskFilter.GOALS -> tasks.filter { TaskItemType.fromRaw(it.itemType) == TaskItemType.GOAL }
            TaskFilter.PLANNER -> tasks.filter { !it.completed }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            byTab
        } else {
            byTab.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.notes.contains(q, ignoreCase = true) ||
                    it.category.contains(q, ignoreCase = true) ||
                    it.dueDateLabel.contains(q, ignoreCase = true) ||
                    it.reminderText.contains(q, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tasks_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search tasks, notes, goals...", color = colors.silverMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.silverMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.electricBlue,
                            unfocusedBorderColor = colors.slateBorder,
                            focusedTextColor = colors.silver,
                            unfocusedTextColor = colors.silver,
                            focusedContainerColor = colors.graphite,
                            unfocusedContainerColor = colors.graphite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_search_input")
                    )
                    Button(
                        onClick = {
                            editingTask = null
                            showTaskDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.electricBlue,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("add_task_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add task")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Task")
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TaskFilter.entries) { f ->
                        val active = filter == f
                        FilterChip(
                            selected = active,
                            onClick = { filter = f },
                            label = { Text(f.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active),
                            modifier = Modifier.testTag("task_filter_${f.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (helperInsightState !is AiStreamState.Idle) {
            item {
                AiOutputCard(
                    state = helperInsightState,
                    headerTitle = "AI Execution Breakdown",
                    modifier = Modifier.widthIn(max = 860.dp),
                    trailingAction = {
                        TextButton(onClick = onDismissInsight) {
                            Text("Dismiss", color = colors.electricBlue)
                        }
                    }
                )
            }
        }

        when (tasksState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(color = colors.electricBlue) }
            }
            is UiState.Error -> {
                item {
                    NexoraCard(modifier = Modifier.widthIn(max = 860.dp)) {
                        Text(tasksState.message, color = colors.rose)
                    }
                }
            }
            is UiState.Success -> {
                if (filteredTasks.isEmpty()) {
                    item {
                        NexoraCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TaskAlt,
                                contentDescription = null,
                                tint = colors.electricBlue,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No items in this view",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.silver
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Add Task to create a task, note, or personal goal with due date & reminder.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.silverMuted
                            )
                        }
                    }
                } else if (filter == TaskFilter.PLANNER) {
                    val grouped = filteredTasks.groupBy {
                        it.dueDateLabel.ifBlank { "Unscheduled" }
                    }
                    grouped.forEach { (bucket, itemsInBucket) ->
                        item(key = "planner_header_$bucket") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 860.dp)
                                    .padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${bucket.uppercase()} (${itemsInBucket.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.electricBlue
                                )
                            }
                        }
                        items(itemsInBucket, key = { it.id.ifBlank { it.hashCode().toString() } }) { task ->
                            TaskItemCard(
                                task = task,
                                onToggleTask = onToggleTask,
                                onEdit = {
                                    editingTask = task
                                    showTaskDialog = true
                                },
                                onDelete = { onDeleteTask(task.id) },
                                onBreakDown = { onBreakDownTask(task) }
                            )
                        }
                    }
                } else {
                    items(filteredTasks, key = { it.id.ifBlank { it.hashCode().toString() } }) { task ->
                        TaskItemCard(
                            task = task,
                            onToggleTask = onToggleTask,
                            onEdit = {
                                editingTask = task
                                showTaskDialog = true
                            },
                            onDelete = { onDeleteTask(task.id) },
                            onBreakDown = { onBreakDownTask(task) }
                        )
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initialTask = editingTask,
            onDismiss = { showTaskDialog = false },
            onSave = { title, notes, category, priority, itemType, dueDateLabel, reminderText ->
                val existing = editingTask
                if (existing == null) {
                    if (onAddTaskFull != null) {
                        onAddTaskFull(title, notes, category, priority, itemType, dueDateLabel, reminderText)
                    } else {
                        onAddTask(title, notes, category, priority)
                    }
                } else {
                    if (onUpdateTaskFull != null) {
                        onUpdateTaskFull(existing.id, title, notes, category, priority, itemType, dueDateLabel, reminderText)
                    } else {
                        onUpdateTask(existing.id, title, notes, category, priority)
                    }
                }
                showTaskDialog = false
            }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: TaskItem,
    onToggleTask: (TaskItem) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBreakDown: () -> Unit
) {
    val colors = NexoraTheme.colors
    val priorityColor = when (TaskPriority.fromRaw(task.priority)) {
        TaskPriority.HIGH -> colors.rose
        TaskPriority.MEDIUM -> colors.amber
        TaskPriority.LOW -> colors.emerald
    }
    val type = TaskItemType.fromRaw(task.itemType)

    NexoraCard(
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 860.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggleTask(task) },
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.electricBlue,
                    uncheckedColor = colors.silverMuted,
                    checkmarkColor = colors.onAccent
                ),
                modifier = Modifier
                    .testTag("task_checkbox_${task.id}")
                    .semantics {
                        contentDescription = if (task.completed) {
                            "Mark ${task.title} incomplete"
                        } else {
                            "Mark ${task.title} complete"
                        }
                    }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.completed) colors.silverMuted else colors.silver
                )
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.silverMuted
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = priorityColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, priorityColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = task.priority,
                                style = MaterialTheme.typography.labelSmall,
                                color = priorityColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.blueContainer
                        ) {
                            Text(
                                text = "${type.label.uppercase()} • ${task.category.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.electricBlue,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (task.dueDateLabel.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Text(
                                    text = task.dueDateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.silverMuted,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (task.reminderText.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.amber.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Outlined.Alarm, contentDescription = null, tint = colors.amber, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = task.reminderText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.amber
                                    )
                                }
                            }
                        }
                    }
                }
            }
            IconButton(onClick = onBreakDown) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "AI Breakdown",
                    tint = colors.electricBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_task_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit task",
                    tint = colors.silverMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete task",
                    tint = colors.rose,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    initialTask: TaskItem?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        itemType: TaskItemType,
        dueDateLabel: String,
        reminderText: String
    ) -> Unit
) {
    val colors = NexoraTheme.colors
    var title by remember(initialTask) { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember(initialTask) { mutableStateOf(initialTask?.notes ?: "") }
    var category by remember(initialTask) {
        mutableStateOf(TaskCategory.fromRaw(initialTask?.category))
    }
    var priority by remember(initialTask) {
        mutableStateOf(TaskPriority.fromRaw(initialTask?.priority))
    }
    var itemType by remember(initialTask) {
        mutableStateOf(TaskItemType.fromRaw(initialTask?.itemType))
    }
    var dueDateLabel by remember(initialTask) { mutableStateOf(initialTask?.dueDateLabel ?: "") }
    var reminderText by remember(initialTask) { mutableStateOf(initialTask?.reminderText ?: "") }

    val quickDueDates = remember { listOf("Today", "Tomorrow", "This Week") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = { Text(if (initialTask == null) "New Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Type", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskItemType.entries) { t ->
                        val active = itemType == t
                        FilterChip(
                            selected = active,
                            onClick = { itemType = t },
                            label = { Text(t.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Due Date / Schedule", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickDueDates) { quick ->
                        val active = dueDateLabel == quick
                        FilterChip(
                            selected = active,
                            onClick = { dueDateLabel = if (active) "" else quick },
                            label = { Text(quick) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                OutlinedTextField(
                    value = reminderText,
                    onValueChange = { reminderText = it },
                    label = { Text("Reminder note (optional)") },
                    placeholder = { Text("e.g. Review at 18:00", color = colors.silverMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { c ->
                        val active = category == c
                        FilterChip(
                            selected = active,
                            onClick = { category = c },
                            label = { Text(c.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Text("Priority", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskPriority.entries) { p ->
                        val active = priority == p
                        FilterChip(
                            selected = active,
                            onClick = { priority = p },
                            label = { Text(p.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, notes, category, priority, itemType, dueDateLabel, reminderText) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text(if (initialTask == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.silverMuted)
            }
        }
    )
}
