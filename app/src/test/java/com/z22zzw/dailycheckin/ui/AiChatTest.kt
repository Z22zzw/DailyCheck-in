package com.z22zzw.dailycheckin.ui

import com.z22zzw.dailycheckin.data.repository.AiRepository
import com.z22zzw.dailycheckin.data.repository.NoteRepository
import com.z22zzw.dailycheckin.ui.ai.AiChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AiChatTest {
    private val ai = mock<AiRepository>()
    private val notes = mock<NoteRepository>()

    @Before fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        whenever(ai.getMessages()).thenReturn(flowOf(emptyList()))
        whenever(notes.getProfileNote()).thenReturn(flowOf(emptyList()))
    }

    @After fun reset() = Dispatchers.resetMain()

    @Test fun skipsOnlyOptionalQuestionAndSavesProfileLocally() = runTest {
        val chat = AiChatViewModel(ai, notes)
        runCurrent()
        chat.sendMessage("")
        runCurrent()
        assertEquals("1 / 5", chat.uiState.value.onboardingProgress)
        listOf("阅读", "早晨", "写作", "散步").forEach { answer ->
            assertFalse(chat.uiState.value.canSkipAnswer)
            chat.sendMessage(answer)
            runCurrent()
        }
        assertTrue(chat.uiState.value.canSkipAnswer)
        chat.sendMessage("")
        runCurrent()
        verify(notes).createNote(eq("我的个人画像"), argThat { contains("阅读") && !contains("补充") }, eq("profile"))
        assertNull(chat.uiState.value.onboardingQuestion)
        assertFalse(chat.uiState.value.canSkipAnswer)
        verify(ai, never()).sendMessage(any())
    }

    @Test fun deferringQuestionsDoesNotSavePartialProfileOrSendAnswers() = runTest {
        val chat = AiChatViewModel(ai, notes)
        runCurrent()
        chat.sendMessage("散步")
        runCurrent()
        chat.postponeOnboarding()
        assertNull(chat.uiState.value.onboardingQuestion)
        verify(notes, never()).createNote(any(), any(), any())
        verify(ai, never()).sendMessage(any())
    }
}
