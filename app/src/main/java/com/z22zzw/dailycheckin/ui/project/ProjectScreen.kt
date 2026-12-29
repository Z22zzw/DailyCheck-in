package com.z22zzw.dailycheckin.ui.project

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.z22zzw.dailycheckin.data.db.entity.TaskEntity
import com.z22zzw.dailycheckin.ui.components.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.koin.androidx.compose.koinViewModel

@Composable
fun ProjectScreen(viewModel: ProjectViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var addingTo by rememberSaveable { mutableStateOf<Long?>(null) }
    val pending = state.projects.sumOf { it.totalTasks - it.doneTasks }
    Column(Modifier.fillMaxSize()) {
        JournalHeader("我的项目", "${state.projects.size} 个项目  ·  $pending 项待办") {
            if (state.projects.isNotEmpty()) CreateButton("新建项目", viewModel::showCreateDialog)
        }
        if (state.isLoading) {
            Loading()
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.projects.isEmpty()) {
                    item {
                        EmptyJournal(Icons.Rounded.FolderOpen, "创建第一个项目",
                            "把目标拆成小任务，勾选后就能看到进度。") {
                            CreateButton("新建项目", viewModel::showCreateDialog)
                        }
                    }
                }
                items(state.projects, key = { it.project.id }) { item ->
                    ProjectCard(item, viewModel::toggleTask) { addingTo = item.project.id }
                }
            }
        }
    }
    if (state.showCreateDialog) {
        NewProjectDialog(viewModel::dismissCreateDialog, viewModel::createProject)
    }
    addingTo?.let { id ->
        NameDialog(
            title = "添加任务", label = "任务名称", placeholder = "写下下一步要做的事",
            dismiss = { addingTo = null },
            create = { title ->
                viewModel.addTask(id, title)
                addingTo = null
            }
        )
    }
}

@Composable
private fun ProjectCard(
    item: ProjectWithProgress,
    toggle: (TaskEntity) -> Unit,
    add: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val collapsible = item.tasks.size > 3
    val colors = MaterialTheme.colorScheme
    val progress = if (item.totalTasks == 0) 0f else item.doneTasks.toFloat() / item.totalTasks
    Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(enabled = collapsible) { expanded = !expanded }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.project.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (collapsible) Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起任务" else "展开任务"
                )
            }
            item.project.deadline?.let { deadline ->
                val date = Instant.ofEpochMilli(deadline).atZone(ZoneId.systemDefault()).toLocalDate()
                val days = ChronoUnit.DAYS.between(LocalDate.now(), date)
                val suffix = when {
                    days < 0 -> "已逾期 ${-days} 天"
                    days == 0L -> "今天截止"
                    else -> "还剩 $days 天"
                }
                Text(
                    "${journalDay(date)}  ·  $suffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (days < 0) colors.error else colors.secondary
                )
            }
            if (item.totalTasks > 0) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { progress }, modifier = Modifier.weight(1f).height(7.dp),
                        trackColor = colors.surfaceVariant, drawStopIndicator = {}
                    )
                    Text("  ${item.doneTasks} / ${item.totalTasks}", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                }
                val visible = if (expanded) item.tasks else item.tasks.take(3)
                visible.forEach { task ->
                    val done = task.status == "done"
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(done, role = Role.Checkbox) { toggle(task) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = done, onCheckedChange = null)
                        Text(
                            task.title, Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (done) TextDecoration.LineThrough else null,
                            color = if (done) colors.onSurfaceVariant else colors.onSurface
                        )
                    }
                }
            } else {
                Text("添加第一项任务后就能跟踪进度。", Modifier.padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = add) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                    Text("添加任务")
                }
                if (collapsible) TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "收起" else "全部 ${item.totalTasks} 项")
                }
            }
        }
    }
}

@Composable
private fun NewProjectDialog(dismiss: () -> Unit, create: (String, Long?) -> Unit) {
    val context = LocalContext.current
    var deadline by rememberSaveable { mutableStateOf<Long?>(null) }
    NameDialog(
        title = "新建项目", label = "项目名称", placeholder = "例如，准备一次旅行",
        dismiss = dismiss, create = { create(it, deadline) }
    ) {
        val zone = ZoneId.systemDefault()
        val date = deadline?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                val start = date ?: LocalDate.now()
                DatePickerDialog(context, { _, year, month, day ->
                    deadline = LocalDate.of(year, month + 1, day).atStartOfDay(zone).toInstant().toEpochMilli()
                }, start.year, start.monthValue - 1, start.dayOfMonth).show()
            }) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                Text(if (date != null) "  ${journalDay(date)}" else "  截止日期（选填）")
            }
            if (date != null) TextButton(onClick = { deadline = null }) { Text("清除") }
        }
    }
}
