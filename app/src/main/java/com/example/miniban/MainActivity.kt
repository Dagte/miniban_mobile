package com.example.miniban

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.miniban.ui.whiteToAlpha
import com.example.miniban.network.RetrofitClient
import com.example.miniban.network.Task
import com.example.miniban.network.CreateTaskRequest
import com.example.miniban.ui.theme.MinibanTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MinibanTheme {
                KanbanBoard()
            }
        }
    }
}

@Composable
fun KanbanBoard(modifier: Modifier = Modifier) {
    // State for tasks, columns, current column, and current task
    val tasks = remember { mutableStateOf<List<Task>>(emptyList()) }
    val columns = listOf("To Do", "In Progress", "Done")
    val currentColumn = remember { mutableStateOf(0) }
    val currentTask = remember { mutableStateOf(0) }
    val isLoading = remember { mutableStateOf(true) }
    val error = remember { mutableStateOf<String?>(null) }
    
    // Fetch tasks from the backend
    LaunchedEffect(Unit) {
        try {
            val response = withContext(Dispatchers.IO) {
                RetrofitClient.apiService.getTasks()
            }
            if (response.isSuccessful) {
                tasks.value = response.body() ?: emptyList()
            } else {
                error.value = "Failed to fetch tasks: ${response.message()}"
            }
        } catch (e: Exception) {
            error.value = "Error: ${e.message}"
        } finally {
            isLoading.value = false
        }
    }
    
    // Filter tasks by current column
    val filteredTasks = tasks.value.filter { task ->
        task.status == columns[currentColumn.value]
    }
    
    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
        )
    )

    // Shared controls for navigation
    val onPrevColumn = {
        currentColumn.value = (currentColumn.value - 1 + columns.size) % columns.size
        currentTask.value = 0
    }
    val onNextColumn = {
        currentColumn.value = (currentColumn.value + 1) % columns.size
        currentTask.value = 0
    }
    val onPrevTask = {
        val size = filteredTasks.size
        if (size > 1) {
            currentTask.value = (currentTask.value - 1 + size) % size
        }
    }
    val onNextTask = {
        val size = filteredTasks.size
        if (size > 1) {
            currentTask.value = (currentTask.value + 1) % size
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            ControlBar(
                onPrevColumn = onPrevColumn,
                onPrevTask = onPrevTask,
                onNextTask = onNextTask,
                onNextColumn = onNextColumn,
                enableTaskNav = filteredTasks.size > 1
            )
        }
    ) { innerPadding ->
        // Manual refresh via header action
        val scope = rememberCoroutineScope()
        val refreshing = remember { mutableStateOf(false) }
        val triggerRefresh: () -> Unit = {
            scope.launch {
                refreshing.value = true
                try {
                    val response = withContext(Dispatchers.IO) { RetrofitClient.apiService.getTasks() }
                    if (response.isSuccessful) {
                        tasks.value = response.body() ?: emptyList()
                        error.value = null
                        val size = tasks.value.count { it.status == columns[currentColumn.value] }
                        currentTask.value = if (size > 0) currentTask.value.coerceAtMost(size - 1) else 0
                    } else {
                        error.value = "Failed to fetch tasks: ${response.message()}"
                    }
                } catch (e: Exception) {
                    error.value = "Error: ${e.message}"
                } finally {
                    refreshing.value = false
                    isLoading.value = false
                }
            }
        }

        if (isLoading.value) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundGradient)
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading...", style = MaterialTheme.typography.headlineMedium)
            }
        } else if (error.value != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundGradient)
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Error: ${error.value}", style = MaterialTheme.typography.headlineMedium, color = Color.Red)
            }
        } else {
            // State for dropdown menu and task update (only used when tasks exist)
            val isDropdownExpanded = remember { mutableStateOf(false) }
            val taskUpdateKey = remember { mutableStateOf(0) }
            val selectedColumnIndex = remember { mutableStateOf(-1) }
            val showCreateDialog = remember { mutableStateOf(false) }
            val creatingTask = remember { mutableStateOf(false) }

            // Handle task update when triggered
            LaunchedEffect(taskUpdateKey.value) {
                if (taskUpdateKey.value > 0 && selectedColumnIndex.value != -1 && filteredTasks.isNotEmpty()) {
                    try {
                        val task = filteredTasks[currentTask.value]
                        val response = withContext(Dispatchers.IO) {
                            RetrofitClient.apiService.updateTask(
                                task.id,
                                mapOf("status" to columns[selectedColumnIndex.value])
                            )
                        }
                        if (response.isSuccessful) {
                            currentColumn.value = selectedColumnIndex.value
                            currentTask.value = 0
                            // Ensure data reflects server
                            triggerRefresh()
                        }
                    } catch (e: Exception) {
                        error.value = "Error updating task: ${e.message}"
                    } finally {
                        taskUpdateKey.value = 0
                        selectedColumnIndex.value = -1
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundGradient)
                    .padding(innerPadding)
            ) {
                ColumnHeader(
                    title = columns[currentColumn.value],
                    allColumns = columns,
                    onColumnSelected = { index ->
                        if (filteredTasks.isEmpty()) {
                            // When no tasks, treat selection as a simple column switch
                            currentColumn.value = index
                            currentTask.value = 0
                        } else if (index != currentColumn.value) {
                            selectedColumnIndex.value = index
                            taskUpdateKey.value++
                        }
                    },
                    enableDropdown = filteredTasks.isNotEmpty(),
                    dropdownExpanded = if (filteredTasks.isNotEmpty()) isDropdownExpanded.value else null,
                    onDropdownToggle = if (filteredTasks.isNotEmpty()) ({ isDropdownExpanded.value = it }) else null,
                    onRefresh = triggerRefresh,
                    refreshing = refreshing.value
                )

                if (filteredTasks.isEmpty()) {
                    ElevatedEmptyCard(modifier = Modifier.weight(1f))
                } else {
                    Crossfade(
                        targetState = Pair(currentColumn.value, filteredTasks[currentTask.value].id)
                    ) { _ ->
                        TaskCard(
                            modifier = Modifier.weight(1f),
                            task = filteredTasks[currentTask.value],
                            columnIndex = currentColumn.value
                        )
                    }
                }

                // Create Task button (full width), above navigation bar
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { showCreateDialog.value = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) { Text("Create Task") }
            }

            if (showCreateDialog.value) {
                CreateTaskDialog(
                    columns = columns,
                    defaultStatusIndex = currentColumn.value,
                    onDismiss = { if (!creatingTask.value) showCreateDialog.value = false },
                    onCreate = { title, desc, statusIdx, pr, due ->
                        creatingTask.value = true
                        scope.launch {
                            try {
                                val payload = CreateTaskRequest(
                                    title = title,
                                    description = desc,
                                    status = columns[statusIdx],
                                    priority = pr,
                                    dueDate = due
                                )
                                val resp = withContext(Dispatchers.IO) { RetrofitClient.apiService.createTask(payload) }
                                if (resp.isSuccessful) {
                                    showCreateDialog.value = false
                                    currentColumn.value = statusIdx
                                    currentTask.value = 0
                                    triggerRefresh()
                                } else {
                                    error.value = "Failed to create task: ${resp.message()}"
                                }
                            } catch (e: Exception) {
                                error.value = "Error creating task: ${e.message}"
                            } finally {
                                creatingTask.value = false
                            }
                        }
                    },
                    submitting = creatingTask.value
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun KanbanBoardPreview() {
    MinibanTheme {
        KanbanBoard()
    }
}

@Composable
private fun ColumnHeader(
    title: String,
    allColumns: List<String>,
    onColumnSelected: (Int) -> Unit,
    enableDropdown: Boolean,
    dropdownExpanded: Boolean? = null,
    onDropdownToggle: ((Boolean) -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
    refreshing: Boolean = false
) {
    // Pill-like header with optional dropdown
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clickable(enabled = enableDropdown) {
                        onDropdownToggle?.invoke(!(dropdownExpanded ?: false))
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (enableDropdown) {
                    Spacer(modifier = Modifier.size(6.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Change column",
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (onRefresh != null) {
                    Spacer(modifier = Modifier.size(10.dp))
                    if (refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh"
                            )
                        }
                    }
                }
            }
        }

        if (enableDropdown && dropdownExpanded != null && onDropdownToggle != null) {
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { onDropdownToggle(false) },
            ) {
                allColumns.forEachIndexed { index, column ->
                    DropdownMenuItem(
                        text = { Text(text = column) },
                        onClick = {
                            onDropdownToggle(false)
                            onColumnSelected(index)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateTaskDialog(
    columns: List<String>,
    defaultStatusIndex: Int,
    onDismiss: () -> Unit,
    onCreate: (title: String, description: String?, statusIndex: Int, priority: String, dueDate: String?) -> Unit,
    submitting: Boolean
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    val priorities = listOf("Low", "Medium", "High")
    var priorityIndex by remember { mutableStateOf(1) } // default Medium
    var statusIndex by remember { mutableStateOf(defaultStatusIndex) }
    var statusMenu by remember { mutableStateOf(false) }
    var priorityMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text("Create Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (required)") },
                    singleLine = true,
                    enabled = !submitting,
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    enabled = !submitting,
                )
                // Status selector
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .clickable(enabled = !submitting) { statusMenu = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Status: ${columns[statusIndex]}")
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = statusMenu,
                        onDismissRequest = { statusMenu = false }
                    ) {
                        columns.forEachIndexed { i, s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = {
                                statusIndex = i; statusMenu = false
                            })
                        }
                    }
                }
                // Priority selector
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                        .clickable(enabled = !submitting) { priorityMenu = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Priority: ${priorities[priorityIndex]}")
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = priorityMenu,
                        onDismissRequest = { priorityMenu = false }
                    ) {
                        priorities.forEachIndexed { i, s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = {
                                priorityIndex = i; priorityMenu = false
                            })
                        }
                    }
                }
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due date (YYYY-MM-DD, optional)") },
                    singleLine = true,
                    enabled = !submitting
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pr = priorities[priorityIndex]
                    val dd = dueDate.ifBlank { null }
                    onCreate(title.trim(), description.ifBlank { null }, statusIndex, pr, dd)
                },
                enabled = title.isNotBlank() && !submitting
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = { if (!submitting) onDismiss() }, enabled = !submitting) { Text("Cancel") }
        }
    )
}

@Composable
private fun TaskCard(modifier: Modifier = Modifier, task: Task, columnIndex: Int) {
    Card(
        modifier = modifier
            .padding(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val titleHeight = (maxHeight * 0.16f).coerceIn(72.dp, 100.dp)
            val bannerHeight = (maxHeight * 0.40f).coerceIn(220.dp, 350.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Prominent centered title area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = titleHeight)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }

                // Cat banner representing status (local PNG)
                CatLocalBanner(columnIndex = columnIndex, height = bannerHeight)

                // Description immediately below the cat
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Bottom badges: Priority and Due Date
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PriorityBadgeLarge(task.priority)
                    task.dueDate?.takeIf { it.isNotBlank() }?.let { DueDateBadgeLarge(it) }
                }
            }
        }
    }
}

@Composable
private fun PriorityPill(priority: String) {
    val (bg, fg) = when (priority.lowercase()) {
        "high" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        "medium" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(50),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = "Priority: ${priority}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DueDatePill(date: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(50),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = "Due: $date",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PriorityBadgeLarge(priority: String) {
    val (bg, fg) = when (priority.lowercase()) {
        "high" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        "medium" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(50),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = "Priority: ${priority}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun DueDateBadgeLarge(date: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(50),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = "Due: $date",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun CatLocalBanner(columnIndex: Int, height: androidx.compose.ui.unit.Dp) {
    val resId = when (columnIndex) {
        0 -> R.drawable.cat_todo
        1 -> R.drawable.cat_in_progress
        else -> R.drawable.cat_done
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        val context = LocalContext.current
        var img by remember(resId) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
        LaunchedEffect(resId) {
            withContext(Dispatchers.Default) {
                val bmp = BitmapFactory.decodeResource(context.resources, resId)
                val processed = bmp.whiteToAlpha(245)
                img = processed.asImageBitmap()
            }
        }
        img?.let { bitmap ->
            androidx.compose.foundation.Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .padding(horizontal = 16.dp),
                contentScale = ContentScale.Fit
            )
        }
        if (columnIndex == 2) {
            Text(
                text = "zzz",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 24.dp, top = 8.dp)
            )
        }
    }
}

@Composable
private fun ElevatedEmptyCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .padding(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No tasks in this column",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ControlBar(
    onPrevColumn: () -> Unit,
    onPrevTask: () -> Unit,
    onNextTask: () -> Unit,
    onNextColumn: () -> Unit,
    enableTaskNav: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CircleIconButton(
            onClick = onPrevColumn,
            icon = Icons.Default.ArrowBack,
            contentDescription = "Previous Column"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CircleIconButton(
                onClick = onPrevTask,
                enabled = enableTaskNav,
                icon = Icons.Default.KeyboardArrowUp,
                contentDescription = "Previous Task"
            )
            CircleIconButton(
                onClick = onNextTask,
                enabled = enableTaskNav,
                icon = Icons.Default.KeyboardArrowDown,
                contentDescription = "Next Task"
            )
        }
        CircleIconButton(
            onClick = onNextColumn,
            icon = Icons.Default.ArrowForward,
            contentDescription = "Next Column"
        )
    }
}

@Composable
private fun CircleIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String
) {
    Surface(
        shape = CircleShape,
        color = if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = if (enabled) 3.dp else 0.dp,
        shadowElevation = if (enabled) 3.dp else 0.dp
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(28.dp))
        }
    }
}
