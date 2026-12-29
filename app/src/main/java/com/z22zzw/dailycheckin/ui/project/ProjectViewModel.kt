package com.z22zzw.dailycheckin.ui.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.z22zzw.dailycheckin.data.db.entity.ProjectEntity
import com.z22zzw.dailycheckin.data.db.entity.TaskEntity
import com.z22zzw.dailycheckin.data.repository.ProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProjectWithProgress(
    val project: ProjectEntity,
    val totalTasks: Int,
    val doneTasks: Int,
    val tasks: List<TaskEntity>
)

data class ProjectUiState(
    val projects: List<ProjectWithProgress> = emptyList(),
    val isLoading: Boolean = true,
    val showCreateDialog: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectViewModel(
    private val repository: ProjectRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProjectUiState())
    val uiState: StateFlow<ProjectUiState> = _uiState.asStateFlow()

    init { loadProjects() }

    private fun loadProjects() {
        viewModelScope.launch {
            repository.getActiveProjects().flatMapLatest { projects ->
                if (projects.isEmpty()) return@flatMapLatest flowOf(emptyList<ProjectWithProgress>())
                val taskLists = projects.map { project ->
                    repository.getTasksByProject(project.id).map { tasks ->
                        ProjectWithProgress(
                            project = project,
                            totalTasks = tasks.size,
                            doneTasks = tasks.count { it.status == "done" },
                            tasks = tasks
                        )
                    }
                }
                combine(taskLists) { it.toList() }
            }.collect { projects ->
                _uiState.update { it.copy(projects = projects, isLoading = false) }
            }
        }
    }

    fun createProject(name: String, deadline: Long?) {
        viewModelScope.launch {
            repository.createProject(name = name, deadline = deadline)
            _uiState.value = _uiState.value.copy(showCreateDialog = false)
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTask(task) }
    }

    fun addTask(projectId: Long, title: String) {
        viewModelScope.launch { repository.createTask(projectId, title) }
    }

    fun showCreateDialog() { _uiState.value = _uiState.value.copy(showCreateDialog = true) }
    fun dismissCreateDialog() { _uiState.value = _uiState.value.copy(showCreateDialog = false) }
}
