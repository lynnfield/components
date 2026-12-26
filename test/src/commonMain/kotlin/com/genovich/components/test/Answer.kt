package com.genovich.components.test

import com.genovich.components.Show
import com.genovich.components.UiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * Waits until a [Show] asks through this flow and returns the request without answering it.
 * */
suspend fun <Input, Output> StateFlow<UiState<Input, Output>?>.awaitRequest(): UiState<Input, Output> =
    filterNotNull().first()

/**
 * Plays the UI once: waits for a request, answers it with [output] and returns what was asked.
 * */
suspend fun <Input, Output> StateFlow<UiState<Input, Output>?>.answer(output: Output): Input =
    answer { output }

/**
 * Plays the UI once: waits for a request, answers it with the result of [output] and returns what was asked.
 * */
suspend fun <Input, Output> StateFlow<UiState<Input, Output>?>.answer(output: (Input) -> Output): Input {
    val (input, action) = awaitRequest()
    action(output(input))
    return input
}

/**
 * Plays the UI until cancelled: answers every request with the result of [output].
 * Run it in `backgroundScope` of `runTest`.
 * */
suspend fun <Input, Output> StateFlow<UiState<Input, Output>?>.answerEach(output: (Input) -> Output): Nothing =
    collect { request -> request?.let { it.action(output(it.input)) } }
