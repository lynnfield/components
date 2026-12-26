package com.genovich.components.test

import com.genovich.components.Action
import com.genovich.components.Show
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AnswerTest {

    @Test
    fun answersRequestsInOrder() = runTest {
        val (ask, state) = Show<String, Int>()
        val result = async { ask("first") + ask("second") }

        assertEquals("first", state.answer(1))
        assertEquals("second", state.answer { it.length })

        assertEquals(7, result.await())
        assertNull(state.value)
    }

    @Test
    fun awaitRequestLeavesTheRequestOpen() = runTest {
        val (ask, state) = Show<String, Int>()
        val result = async { ask("question") }

        val request = state.awaitRequest()
        assertEquals("question", request.input)
        assertEquals(request, state.value)

        request.action(42)
        assertEquals(42, result.await())
    }

    @Test
    fun answerEachAnswersUntilCancelled() = runTest {
        val (ask, state) = Show<Int, Int>()
        backgroundScope.launch { state.answerEach { it * 2 } }

        assertEquals(listOf(2, 4, 6), listOf(1, 2, 3).map { ask(it) })
    }

    @Test
    fun recordingActionRemembersInputs() = runTest {
        val load: RecordingAction<Int, String> = RecordingAction { "item $it" }
        val action: Action<Int, String> = load

        assertEquals("item 1", action(1))
        assertEquals("item 2", action(2))
        assertEquals(listOf(1, 2), load.inputs)
    }
}
