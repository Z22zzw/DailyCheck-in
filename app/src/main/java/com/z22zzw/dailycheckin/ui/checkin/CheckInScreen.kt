package com.z22zzw.dailycheckin.ui.checkin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.z22zzw.dailycheckin.data.db.dao.HabitProgress
import com.z22zzw.dailycheckin.ui.components.*
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel

private val suggestions = listOf(
    "阅读 15 分钟" to Icons.AutoMirrored.Rounded.MenuBook,
    "出门散步" to Icons.AutoMirrored.Rounded.DirectionsWalk,
    "睡前写日记" to Icons.Rounded.EditNote
)

@Composable
fun CheckInScreen(viewModel: CheckInViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var template by rememberSaveable { mutableStateOf("") }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshDate() }
    LaunchedEffect(state.day) {
        val now = ZonedDateTime.now()
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        delay(Duration.between(now, midnight).toMillis() + 100)
        viewModel.refreshDate()
    }

    Column(Modifier.fillMaxSize()) {
        JournalHeader("今日打卡", journalDay(state.day)) {
            CreateButton("新建习惯") {
                template = ""
                viewModel.showAddDialog()
            }
        }
        if (state.isLoading) {
            Loading()
        } else {
            val done = state.habits.count { it.checkedInToday }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { DawnProgress(done, state.habits.size) }
                item {
                    Text(
                        if (state.habits.isEmpty()) "试试这些习惯" else "习惯清单",
                        Modifier.padding(top = 12.dp, bottom = 2.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (state.habits.isEmpty()) {
                    items(suggestions) { (label, icon) ->
                        Suggestion(label, icon) {
                            template = label
                            viewModel.showAddDialog()
                        }
                    }
                } else {
                    items(state.habits, key = { it.habit.id }) { item ->
                        HabitRow(item) { viewModel.checkIn(item.habit.id) }
                    }
                }
            }
        }
    }
    if (state.showAddDialog) {
        NameDialog(
            title = "新建习惯",
            label = "习惯名称",
            placeholder = "例如，晨跑 20 分钟",
            initial = template,
            dismiss = viewModel::dismissAddDialog,
            create = viewModel::addHabit
        )
    }
}

@Composable
private fun Suggestion(label: String, icon: ImageVector, add: () -> Unit) {
    Surface(onClick = add, shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.Rounded.Add, contentDescription = "添加习惯", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun HabitRow(item: HabitProgress, checkIn: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (item.checkedInToday) colors.primaryContainer else colors.surface
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.habit.icon.isNotBlank()) Text(item.habit.icon, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.habit.name, style = MaterialTheme.typography.titleMedium)
                Text("累计打卡 ${item.totalCount} 次", color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
            }
            if (item.checkedInToday) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.primary)
                Text("已打卡", color = colors.primary, style = MaterialTheme.typography.labelLarge)
            } else {
                Button(onClick = checkIn, shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.heightIn(min = 48.dp)) { Text("打卡") }
            }
        }
    }
}
