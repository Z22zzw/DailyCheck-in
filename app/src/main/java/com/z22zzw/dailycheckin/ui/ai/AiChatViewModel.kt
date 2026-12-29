package com.z22zzw.dailycheckin.ui.ai

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.z22zzw.dailycheckin.data.db.entity.AiMessageEntity
import com.z22zzw.dailycheckin.data.repository.AiRepository
import com.z22zzw.dailycheckin.data.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

data class AiChatUiState(
    val messages: List<AiMessageEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val onboardingQuestion: String? = null,
    val onboardingProgress: String = "",
    val canSkipAnswer: Boolean = false,
    val feedback: String? = null
)

class AiChatViewModel(
    private val aiRepository: AiRepository,
    private val noteRepository: NoteRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()
    val draft = savedState.getStateFlow("draft", "")

    fun updateDraft(value: String) {
        savedState["draft"] = value
    }

    private var onboardingManager: AiOnboardingManager? = null

    init {
        loadMessages()
        checkOnboarding()
    }

    private fun loadMessages() {
        viewModelScope.launch {
            aiRepository.getMessages().collect { messages ->
                _uiState.value = _uiState.value.copy(messages = messages)
            }
        }
    }

    private fun checkOnboarding() {
        viewModelScope.launch {
            val profileNotes = noteRepository.getProfileNote().firstOrNull() ?: emptyList()
            if (profileNotes.isEmpty()) {
                onboardingManager = AiOnboardingManager()
                _uiState.value = _uiState.value.copy(
                    onboardingQuestion = onboardingManager?.getCurrentQuestion(),
                    onboardingProgress = progressLabel()
                )
            }
        }
    }

    private fun progressLabel(): String = onboardingManager?.let { "${it.step} / ${it.size}" } ?: ""

    fun postponeOnboarding() {
        onboardingManager = null
        updateDraft("")
        _uiState.value = _uiState.value.copy(onboardingQuestion = null, onboardingProgress = "", canSkipAnswer = false)
    }

    fun sendMessage(skipAnswer: Boolean = false) {
        val state = _uiState.value
        val submitted = draft.value
        val content = if (skipAnswer) "" else submitted.trim()
        if (state.isLoading || (content.isBlank() && !state.canSkipAnswer)) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val onboarding = onboardingManager
            if (onboarding != null && !onboarding.isComplete()) {
                val profileContent = onboarding.recordAnswer(content)
                updateDraft("")
                if (profileContent != null) {
                    noteRepository.createNote("我的个人画像", profileContent, "profile")
                    onboardingManager = null
                    _uiState.value = _uiState.value.copy(
                        onboardingQuestion = null,
                        onboardingProgress = "",
                        canSkipAnswer = false,
                        isLoading = false,
                        feedback = "个人画像已保存到随笔"
                    )
                    return@launch
                }
                _uiState.value = _uiState.value.copy(
                    onboardingQuestion = onboarding.getCurrentQuestion(),
                    onboardingProgress = progressLabel(),
                    canSkipAnswer = onboarding.step == onboarding.size,
                    isLoading = false
                )
                return@launch
            }

            val result = aiRepository.sendMessage(content)
            result.fold(
                onSuccess = {
                    if (draft.value == submitted) updateDraft("")
                    _uiState.value = _uiState.value.copy(isLoading = false)
                },
                onFailure = { e -> _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "请求失败") }
            )
        }
    }

    fun generateReport(type: String = "本周") {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = aiRepository.generateReport(type)
            result.fold(
                onSuccess = { report ->
                    noteRepository.createNote("${type}AI 分析报告", report, "ai_report")
                    _uiState.value = _uiState.value.copy(isLoading = false, feedback = "已保存到随笔的 AI 报告中")
                },
                onFailure = { e -> _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "生成报告失败") }
            )
        }
    }

    fun saveMessageToNote(messageContent: String) {
        viewModelScope.launch {
            noteRepository.createNote("AI 回复 · " + java.time.LocalDate.now(), messageContent, "manual")
            _uiState.value = _uiState.value.copy(feedback = "回复已存入随笔")
        }
    }

    fun clearFeedback() { _uiState.value = _uiState.value.copy(feedback = null) }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }
}
