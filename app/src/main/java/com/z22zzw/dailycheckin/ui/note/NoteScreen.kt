package com.z22zzw.dailycheckin.ui.note

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.z22zzw.dailycheckin.data.db.entity.NoteEntity
import com.z22zzw.dailycheckin.ui.components.*
import org.koin.androidx.compose.koinViewModel

private val categories = listOf("all" to "全部", "manual" to "我的", "ai_report" to "AI 报告", "profile" to "个人画像")

@Composable
fun NoteScreen(viewModel: NoteViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notes = state.notes.filter { state.filterType == "all" || it.type == state.filterType }
    var writing by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf<Long?>(null) }
    Column(Modifier.fillMaxSize()) {
        JournalHeader("随笔", "共 ${state.notes.size} 篇记录") { CreateButton("写随笔") { writing = true } }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { (type, label) ->
                FilterChip(
                    selected = state.filterType == type, onClick = { viewModel.setFilter(type) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
        if (state.isLoading) {
            Loading()
        } else {
            LazyColumn(
                contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (notes.isEmpty()) {
                    item {
                        val help = when (state.filterType) {
                            "ai_report" -> "在 AI 助手中生成周报或学习计划，完成后会自动保存到这里。"
                            "profile" -> "回答 AI 助手的引导问题后，可以在这里查看个人画像。"
                            else -> "点击右上角的「写随笔」，记下一段想法。"
                        }
                        EmptyJournal(Icons.Rounded.EditNote, "这里还没有记录", help)
                    }
                }
                items(notes, key = { it.id }) { note ->
                    NoteCard(note) { reading = note.id }
                }
            }
        }
    }
    if (writing) NewNoteDialog(dismiss = { writing = false }) { title, content ->
        viewModel.createNote(title, content)
        if (state.filterType != "manual") viewModel.setFilter("all")
        writing = false
    }
    state.notes.firstOrNull { it.id == reading }?.let { note ->
        AlertDialog(
            properties = JournalDialogProperties,
            modifier = Modifier.journalDialog(),
            onDismissRequest = { reading = null },
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(note.title, style = MaterialTheme.typography.titleLarge)
                    Text(journalTime(note.createdAt), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                    SelectionContainer { Text(note.content, style = MaterialTheme.typography.bodyLarge) }
                }
            },
            confirmButton = { TextButton(onClick = { reading = null }) { Text("关闭") } }
        )
    }
}

@Composable
private fun NoteCard(note: NoteEntity, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (category, accent) = when (note.type) {
        "profile" -> "个人画像" to colors.tertiary
        "ai_report" -> "AI 报告" to colors.primary
        else -> "随笔" to colors.secondary
    }
    Surface(onClick = open, shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(accent))
            Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(category, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = accent)
                    Text(journalTime(note.createdAt), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (note.content.isNotBlank()) {
                    Text(note.content, style = MaterialTheme.typography.bodyMedium, maxLines = 3,
                        overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun NewNoteDialog(dismiss: () -> Unit, save: (String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        properties = JournalDialogProperties,
        modifier = Modifier.journalDialog(),
        onDismissRequest = dismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("写随笔", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = title, onValueChange = { title = it }, singleLine = true,
                    label = { Text("标题") }, shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = content, onValueChange = { content = it }, minLines = 4, maxLines = 9,
                    label = { Text("正文") }, shape = MaterialTheme.shapes.small
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { save(title.trim(), content.trim()) },
                enabled = title.isNotBlank() && content.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("取消") } }
    )
}
