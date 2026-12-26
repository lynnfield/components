package com.genovich.components.test

import com.genovich.components.Action

/**
 * An [Action] for tests that remembers its [inputs] and answers with [answer].
 * */
class RecordingAction<Input, Output>(
    private val answer: suspend (Input) -> Output,
) : Action<Input, Output>() {

    private val recorded = mutableListOf<Input>()

    /**
     * What the action was called with, in order.
     * */
    val inputs: List<Input> get() = recorded.toList()

    override suspend fun invoke(input: Input): Output {
        recorded += input
        return answer(input)
    }
}
