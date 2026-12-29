package com.z22zzw.dailycheckin.ui

import com.z22zzw.dailycheckin.data.db.dao.HabitProgress
import com.z22zzw.dailycheckin.data.db.entity.HabitEntity
import com.z22zzw.dailycheckin.data.db.entity.ProjectEntity
import com.z22zzw.dailycheckin.data.db.entity.TaskEntity
import com.z22zzw.dailycheckin.data.repository.CheckInRepository
import com.z22zzw.dailycheckin.data.repository.ProjectRepository
import com.z22zzw.dailycheckin.ui.checkin.CheckInViewModel
import com.z22zzw.dailycheckin.ui.project.ProjectViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressTest {
    @Before
    fun setMain() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun updatesCheckInWithoutClosingAnOpenDialog() = runTest {
        val repository = mock<CheckInRepository>()
        val habit = HabitProgress(HabitEntity(id = 1, name = "散步"), 3, false)
        val rows = MutableStateFlow(listOf(habit))
        whenever(repository.observeProgress(any())).thenReturn(rows)
        val viewModel = CheckInViewModel(repository)
        runCurrent()
        assertFalse(viewModel.uiState.value.habits.single().checkedInToday)
        viewModel.showAddDialog()
        rows.value = listOf(habit.copy(totalCount = 4, checkedInToday = true))
        runCurrent()
        val state = viewModel.uiState.value
        assertTrue(state.habits.single().checkedInToday)
        assertEquals(4, state.habits.single().totalCount)
        assertTrue(state.showAddDialog)
    }

    @Test
    fun followsChangesToTasksEvenWhenProjectRowIsUnchanged() = runTest {
        val repository = mock<ProjectRepository>()
        val project = ProjectEntity(id = 1, name = "旅行")
        val projects = MutableStateFlow(emptyList<ProjectEntity>())
        val tasks = MutableStateFlow(emptyList<TaskEntity>())
        whenever(repository.getActiveProjects()).thenReturn(projects)
        whenever(repository.getTasksByProject(project.id)).thenReturn(tasks)
        val viewModel = ProjectViewModel(repository)
        runCurrent()
        assertFalse(viewModel.uiState.value.isLoading)
        projects.value = listOf(project)
        runCurrent()
        val task = TaskEntity(id = 1, projectId = project.id, title = "整理清单")
        tasks.value = listOf(task)
        runCurrent()
        assertEquals(1, viewModel.uiState.value.projects.single().totalTasks)
        tasks.value = listOf(task.copy(status = "done"))
        runCurrent()
        assertEquals(1, viewModel.uiState.value.projects.single().doneTasks)
        projects.value = emptyList()
        runCurrent()
        assertTrue(viewModel.uiState.value.projects.isEmpty())
    }
}
