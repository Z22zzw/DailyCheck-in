package com.z22zzw.dailycheckin.ui.ai

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.z22zzw.dailycheckin.di.hasSessionKey
import com.z22zzw.dailycheckin.di.setApiKey
import com.z22zzw.dailycheckin.ui.components.EmptyJournal
import com.z22zzw.dailycheckin.ui.components.JournalHeader
import com.z22zzw.dailycheckin.ui.components.JournalDialogProperties
import com.z22zzw.dailycheckin.ui.components.journalDialog
import org.koin.androidx.compose.koinViewModel

@Composable
fun AiChatScreen(viewModel: AiChatViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }
    var configuring by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(hasSessionKey()) }
    val snackbar = remember { SnackbarHostState() }
    val onboarding = state.onboardingQuestion != null
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(state.messages.size, state.onboardingQuestion) {
        if (state.messages.isNotEmpty()) {
            list.animateScrollToItem(state.messages.lastIndex + if (onboarding) 1 else 0)
        }
    }
    LaunchedEffect(state.error, state.feedback) {
        val message = state.error ?: state.feedback ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.clearError()
        viewModel.clearFeedback()
    }

    Column(Modifier.fillMaxSize()) {
        JournalHeader("AI 助手", "DeepSeek") {
            TextButton(onClick = { configuring = true }, enabled = !state.isLoading) {
                Icon(Icons.Rounded.Key, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (connected) "管理密钥" else "设置密钥")
            }
        }
        LazyColumn(
            state = list, modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!onboarding && state.messages.isEmpty()) {
                item {
                    EmptyJournal(
                        Icons.Rounded.AutoAwesome,
                        "今天想聊什么？",
                        if (connected) "可以问问本周的打卡情况，或一起梳理下一步计划。"
                        else "设置 DeepSeek 密钥后即可发送消息、生成周报或制定学习计划。"
                    )
                }
            }
            items(state.messages, key = { it.id }) { message ->
                val mine = message.role == "user"
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (mine) colors.primaryContainer else colors.surface,
                        modifier = Modifier.fillMaxWidth(.9f)
                    ) {
                        SelectionContainer {
                            Text(message.content, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (!mine) TextButton(onClick = { viewModel.saveMessageToNote(message.content) }) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" 存入随笔")
                    }
                }
            }
            state.onboardingQuestion?.let { question ->
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = colors.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Text("  个人画像  ${state.onboardingProgress}", style = MaterialTheme.typography.labelLarge)
                            }
                            Text(question, style = MaterialTheme.typography.titleLarge)
                            Text("回答完成后会保存到本机随笔。填写时无需密钥。", style = MaterialTheme.typography.bodyMedium)
                            if (state.canSkipAnswer) {
                                TextButton(
                                    onClick = { viewModel.sendMessage("") { input = "" } },
                                    enabled = !state.isLoading
                                ) { Text("跳过此题并保存") }
                            } else {
                                TextButton(onClick = {
                                    input = ""
                                    viewModel.postponeOnboarding()
                                }, enabled = !state.isLoading) { Text("稍后再填") }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar)
        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        Surface(color = colors.surface) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                if (!onboarding) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((label, type) in listOf("生成周报" to "本周", "制定计划" to "学习计划")) {
                            OutlinedButton(
                                onClick = { if (connected) viewModel.generateReport(type) else configuring = true },
                                modifier = Modifier.weight(1f),
                                enabled = !state.isLoading
                            ) { Text(label) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                        placeholder = { Text(if (onboarding) "输入你的回答" else "输入问题") },
                        shape = MaterialTheme.shapes.medium, maxLines = 3,
                        readOnly = state.isLoading
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = {
                            if (!onboarding && !connected) configuring = true
                            else viewModel.sendMessage(input.trim()) { input = "" }
                        },
                        modifier = Modifier.size(48.dp),
                        enabled = !state.isLoading && input.isNotBlank()
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = if (onboarding) "提交回答" else "发送")
                    }
                }
            }
        }
    }
    if (configuring) {
        SessionKeyDialog(connected, dismiss = { configuring = false }) { key ->
            setApiKey(key)
            connected = hasSessionKey()
            configuring = false
        }
    }
}

@Composable
private fun SessionKeyDialog(configured: Boolean, dismiss: () -> Unit, save: (String?) -> Unit) {
    // Deliberately excluded from saved instance state and device preferences.
    var key by remember { mutableStateOf("") }
    AlertDialog(
        properties = JournalDialogProperties,
        modifier = Modifier.journalDialog(),
        onDismissRequest = dismiss, containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("DeepSeek 密钥", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("密钥仅用于本次运行，应用进程关闭后需要重新填写。")
                Text("发送消息或生成报告时，相关的打卡、项目、个人画像和对话记录可能会发送给 DeepSeek，并可能产生 API 费用。",
                    style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = key, onValueChange = { key = it }, singleLine = true,
                    label = { Text("API Key") }, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = MaterialTheme.shapes.small
                )
                if (configured) TextButton(onClick = { save(null) }) { Text("清除本次密钥") }
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("取消") } },
        confirmButton = { Button(onClick = { save(key) }, enabled = key.isNotBlank()) { Text("本次使用") } }
    )
}
