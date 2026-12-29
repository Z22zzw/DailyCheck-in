package com.z22zzw.dailycheckin.ui

import androidx.lifecycle.SavedStateHandle
import com.z22zzw.dailycheckin.data.repository.AiRepository
import com.z22zzw.dailycheckin.data.repository.NoteRepository
import com.z22zzw.dailycheckin.ui.ai.AiChatViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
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
import org.mockito.kotlin.doSuspendableAnswer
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

    @Test fun failedSendRetainsDraftAndNewObserverSeesItClearAfterRetry() = runTest {
        val response = CompletableDeferred<Result<String>>()
        whenever(ai.sendMessage("今天")).doSuspendableAnswer { response.await() }
        val chat = AiChatViewModel(ai, notes, SavedStateHandle())
        runCurrent()
        chat.postponeOnboarding()
        chat.updateDraft(" 今天 ")
        chat.sendMessage()
        runCurrent()
        assertTrue(chat.uiState.value.isLoading)
        response.complete(Result.failure(Exception("离线")))
        runCurrent()
        assertEquals("离线", chat.uiState.value.error)
        assertEquals(" 今天 ", chat.draft.value)

        val retry = CompletableDeferred<Result<String>>()
        whenever(ai.sendMessage("今天")).doSuspendableAnswer { retry.await() }
        chat.sendMessage()
        runCurrent()
        assertTrue(chat.uiState.value.isLoading)
        val observed = async { chat.draft.take(2).toList() }
        runCurrent()
        retry.complete(Result.success("好"))
        runCurrent()
        assertTrue(observed.isCompleted)
        assertEquals(listOf(" 今天 ", ""), observed.await())
        assertFalse(chat.uiState.value.isLoading)
        assertNull(chat.uiState.value.error)
    }

    @Test fun skipsOnlyOptionalQuestionAndSavesProfileLocally() = runTest {
        val chat = AiChatViewModel(ai, notes, SavedStateHandle())
        runCurrent()
        chat.sendMessage(skipAnswer = true)
        runCurrent()
        assertEquals("1 / 5", chat.uiState.value.onboardingProgress)
        listOf("阅读", "早晨", "写作", "散步").forEach { answer ->
            assertFalse(chat.uiState.value.canSkipAnswer)
            chat.updateDraft(answer)
            chat.sendMessage()
            runCurrent()
            assertEquals("", chat.draft.value)
        }
        assertTrue(chat.uiState.value.canSkipAnswer)
        chat.sendMessage(skipAnswer = true)
        runCurrent()
        verify(notes).createNote(eq("我的个人画像"), argThat { contains("阅读") && !contains("补充") }, eq("profile"))
        assertNull(chat.uiState.value.onboardingQuestion)
        assertFalse(chat.uiState.value.canSkipAnswer)
        verify(ai, never()).sendMessage(any())
    }

    @Test fun deferringQuestionsDoesNotSavePartialProfileOrSendAnswers() = runTest {
        val chat = AiChatViewModel(ai, notes, SavedStateHandle())
        runCurrent()
        chat.updateDraft("散步")
        chat.sendMessage()
        runCurrent()
        chat.postponeOnboarding()
        assertNull(chat.uiState.value.onboardingQuestion)
        verify(notes, never()).createNote(any(), any(), any())
        verify(ai, never()).sendMessage(any())
    }
}
