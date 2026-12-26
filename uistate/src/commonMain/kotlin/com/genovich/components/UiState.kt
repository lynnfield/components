package com.genovich.components

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.CoroutineContext

/**
 * A badly-named request from a logic "layer" to another asynchronous system.
 * It is expected that requesting side is forming [UiState] of a context (state)
 * represented as [Input] type and a callback that the responding side should call
 * providing [Output] in order to respond for the request.
 * */
 // should be a class for better Obj-C compatibility
class UiState<Input, Output>(val value: Pair<Input, (Output) -> Unit>) {

    val input: Input get() = value.first

    val action: (Output) -> Unit get() = value.second

    constructor(input: Input, action: (Output) -> Unit) : this(input to action)

    operator fun component1() = input
    operator fun component2() = action
}

/**
 * A T-function: publishes its input as a [UiState] through [update]
 * and suspends until the callback of that [UiState] is called with an answer.
 * The state is cleared (`null`) when the request is answered or cancelled.
 *
 * Only one request can be visible at a time: if two coroutines ask through the same flow,
 * the later one replaces the earlier one, which then waits until it is cancelled.
 * */
data class Show<Input, Output>(
    val update: (UiState<Input, Output>?) -> Unit
) : Action<Input, Output>() {

    private var flow: MutableStateFlow<UiState<Input, Output>?>? = null

    constructor(
        mutableStateFlow: MutableStateFlow<UiState<Input, Output>?>
    ) : this({ value -> mutableStateFlow.update { value } }) {
        flow = mutableStateFlow
    }

    override suspend fun invoke(input: Input): Output {
        val updateForRequest = flow?.let(::updateOwnRequest) ?: update
        return updateForRequest.showAndGetResult(input)
    }
}

/**
 * An update function for a single request: it clears [flow] only while the request
 * it has published is still there, so it can't wipe a newer one.
 * */
private fun <Input, Output> updateOwnRequest(
    flow: MutableStateFlow<UiState<Input, Output>?>
): (UiState<Input, Output>?) -> Unit {
    var own: UiState<Input, Output>? = null
    return { value ->
        if (value != null) {
            own = value
            flow.value = value
        } else {
            flow.update { current -> if (current === own) null else current }
        }
    }
}

typealias UiStateFlow<Input, Output> = StateFlow<UiState<Input, Output>?>

typealias UiStateBinding<Input, Output> = Pair<Action<Input, Output>, UiStateFlow<Input, Output>>

/**
 * Creates a [Show] together with the [StateFlow] it publishes to.
 * */
fun <Input, Output> Show(): UiStateBinding<Input, Output> {
    val mutableStateFlow = MutableStateFlow<UiState<Input, Output>?>(null)
    return Show(mutableStateFlow) to mutableStateFlow
}

suspend fun <Input, Output> ((UiState<Input, Output>?) -> Unit).showAndGetResult(input: Input): Output {
    return suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { this@showAndGetResult(null) }
        this@showAndGetResult(UiState(input, continuation.asCallback(this@showAndGetResult)))
    }
}

fun <Input, Output> CancellableContinuation<Output>.asCallback(update: (UiState<Input, Output>?) -> Unit): (Output) -> Unit {
    // Only the first answer counts: a stale callback (e.g. a double tap before recomposition)
    // must neither resume twice nor clear the state a newer request has published.
    // The same goes for an answer to a request that is already cancelled.
    val answered = CompletableDeferred<Unit>()
    return { value: Output ->
        if (isActive && answered.complete(Unit)) {
            update(null)
            resume(value) { cause, resumedValue, coroutineContext ->
                coroutineContext[Logger]?.log(
                    "cannot resume with $resumedValue, because continuation is cancelled",
                    cause
                )
            }
        } else {
            context[Logger]?.log("ignoring $value, because the request is already answered or cancelled")
        }
    }
}

// todo move it to it's own module
interface Logger : CoroutineContext.Element {

    companion object Key : CoroutineContext.Key<Logger>

    fun log(message: String, cause: Throwable? = null)

    override val key: CoroutineContext.Key<*> get() = Logger
}
