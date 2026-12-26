package com.genovich.components

import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select

/**
 * Run [fun1] and [fun2] in parallel. The first one to finish gives the result, the other is cancelled.
 * For more functions, see [race].
 * */
suspend fun <Output> parallel(
    fun1: suspend () -> Output,
    fun2: suspend () -> Output,
): Output = coroutineScope {
    select {
        async { fun1() }.onAwait { it }
        async { fun2() }.onAwait { it }
    }.also {
        coroutineContext.cancelChildren()
    }
}

/**
 * Build a function that runs [fun1] and [fun2] in parallel.
 * */
fun <Output> buildParallel(
    fun1: suspend () -> Output,
    fun2: suspend () -> Output,
): suspend () -> Output {
    return { parallel(fun1, fun2) }
}

/**
 * Run [fun1] and [fun2] in parallel.
 * Feeds [input] to [fun1] and [fun2].
 * */
suspend fun <Input, Output> parallel(
    input: Input,
    fun1: suspend (Input) -> Output,
    fun2: suspend (Input) -> Output
): Output = coroutineScope {
    select {
        async { fun1(input) }.onAwait { it }
        async { fun2(input) }.onAwait { it }
    }.also {
        coroutineContext.cancelChildren()
    }
}

/**
 * Run [fun1], [fun2] and all the [others] in parallel.
 * Feeds [input] to each of them.
 * */
suspend fun <Input, Output> parallel(
    input: Input,
    fun1: suspend (Input) -> Output,
    fun2: suspend (Input) -> Output,
    vararg others: suspend (Input) -> Output
): Output = coroutineScope {
    select {
        async { fun1(input) }.onAwait { it }
        async { fun2(input) }.onAwait { it }
        for (funN in others) {
            async { funN(input) }.onAwait { it }
        }
    }.also {
        coroutineContext.cancelChildren()
    }
}

/**
 * Run [fun1], [fun2] and all the [others] in parallel. The first one to finish gives the result,
 * the rest are cancelled.
 *
 * The same as [parallel] without an input, for any number of functions. It has its own name because
 * `parallel({ … }, { … }, { … })` can also be read as an input and two functions.
 * */
suspend fun <Output> race(
    fun1: suspend () -> Output,
    fun2: suspend () -> Output,
    vararg others: suspend () -> Output
): Output = coroutineScope {
    select {
        async { fun1() }.onAwait { it }
        async { fun2() }.onAwait { it }
        for (funN in others) {
            async { funN() }.onAwait { it }
        }
    }.also {
        coroutineContext.cancelChildren()
    }
}

@Deprecated(
    "Ambiguous with plain lambdas: use race",
    ReplaceWith("race(fun1, fun2, *others)", "com.genovich.components.race"),
)
suspend fun <Output> parallel(
    fun1: suspend () -> Output,
    fun2: suspend () -> Output,
    vararg others: suspend () -> Output
): Output = race(fun1, fun2, *others)

/**
 * Build a function that runs [fun1] and [fun2] in parallel.
 * Feeds [Input] to [fun1] and [fun2].
 * */
fun <Input, Output> buildParallel(
    fun1: suspend (Input) -> Output,
    fun2: suspend (Input) -> Output
): suspend (Input) -> Output {
    return { input -> parallel(input, fun1, fun2) }
}
