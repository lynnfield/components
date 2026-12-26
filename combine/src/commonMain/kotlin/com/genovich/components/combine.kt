@file:OptIn(ExperimentalForInheritanceCoroutinesApi::class)

package com.genovich.components

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine as kotlinCombine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy as kotlinDistinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull as kotlinFilterNotNull
import kotlinx.coroutines.flow.map as kotlinMap
import kotlinx.coroutines.flow.onEach as kotlinOnEach
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Runs [action] on every collected value. Reading [StateFlow.value] does not run it.
 * */
fun <T> StateFlow<T>.onEach(action: (T) -> Unit): StateFlow<T> =
    object : StateFlow<T> {
        override val value: T
            get() = this@onEach.value
        override val replayCache: List<T>
            get() = this@onEach.replayCache

        override suspend fun collect(collector: FlowCollector<T>): Nothing {
            this@onEach
                .kotlinOnEach(action)
                .collect(collector)
            error("Should not be reached")
        }
    }

/**
 * Transforms the values with [transform]. The result is still a [StateFlow]: reading its
 * [StateFlow.value] runs [transform] on the current value, so [transform] should be fast and pure.
 * */
fun <T, R> StateFlow<T>.map(transform: (value: T) -> R): StateFlow<R> =
    object : StateFlow<R> {
        override val value: R
            get() = transform(this@map.value)

        override val replayCache: List<R>
            get() = this@map.replayCache.map(transform)

        override suspend fun collect(collector: FlowCollector<R>): Nothing {
            this@map
                .kotlinMap(transform)
                .distinctUntilChanged()
                .collect(collector)
            error("Should not be reached")
        }
    }

/**
 * Skips collected values whose key, given by [keySelector], is the same as the previous one.
 * */
fun <T, K> StateFlow<T>.distinctUntilChangedBy(keySelector: (T) -> K): StateFlow<T> =
    object : StateFlow<T> {
        override val value: T
            get() = this@distinctUntilChangedBy.value
        override val replayCache: List<T>
            get() = this@distinctUntilChangedBy.replayCache.distinctBy(keySelector)

        override suspend fun collect(collector: FlowCollector<T>): Nothing {
            this@distinctUntilChangedBy
                .kotlinDistinctUntilChangedBy(keySelector)
                .collect(collector)
            error("Should not be reached")
        }
    }

/**
 * A view of this flow without its `null`s. While the source is `null`, [StateFlow.value] is the last
 * value seen through this view, by reading `value` or by collecting it, or [initial] if there was none.
 * */
fun <T : Any> StateFlow<T?>.filterNotNull(initial: T): StateFlow<T> =
    object : StateFlow<T> {
        private val lastSeen = MutableStateFlow(initial)

        override val value: T
            get() = this@filterNotNull.value?.also { lastSeen.value = it } ?: lastSeen.value
        override val replayCache: List<T>
            get() = listOf(value)

        override suspend fun collect(collector: FlowCollector<T>): Nothing {
            this@filterNotNull
                .kotlinFilterNotNull()
                .distinctUntilChanged()
                .kotlinOnEach { lastSeen.value = it }
                .collect(collector)
            error("Should not be reached")
        }
    }

/**
 * `null` while this flow has no value, otherwise a view of this flow without `null`s.
 * It changes only when a value appears or goes away, so the UI can pick a screen from it
 * and leave the updates inside the screen to the inner flow.
 * */
fun <T : Any> StateFlow<T?>.emitSelfWhenHaveValue(): StateFlow<StateFlow<T>?> =
    this.distinctUntilChangedBy { value -> value?.let { } }
        .map { it?.let { this.filterNotNull(it) } }

/**
 * [emitSelfWhenHaveValue] followed by [wrap], in the shape generated assemblies use:
 * `null` while [flow] has no value, otherwise [wrap] applied to the non-null view of [flow].
 * */
fun <T : Any, R> emitSelfWhenHaveValue(flow: StateFlow<T?>, wrap: (StateFlow<T>) -> R): StateFlow<R?> =
    flow.emitSelfWhenHaveValue().map { it?.let(wrap) }

/**
 * Holds back a `null` that follows a value: it is emitted only if no new value comes within [duration].
 * Use it before [emitSelfWhenHaveValue] when a flow asks twice in a row, so the UI doesn't
 * remove the first request just to show the second one.
 *
 * Only collectors see the delay. [StateFlow.value] is always the current value of this flow.
 * */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T : Any> StateFlow<T?>.debounceNull(duration: Duration = 100.milliseconds): StateFlow<T?> =
    object : StateFlow<T?> {
        override val value: T?
            get() = this@debounceNull.value
        override val replayCache: List<T?>
            get() = this@debounceNull.replayCache

        override suspend fun collect(collector: FlowCollector<T?>): Nothing {
            var hadValue = false
            this@debounceNull
                .transformLatest { value ->
                    if (value == null && hadValue) delay(duration)
                    hadValue = value != null
                    emit(value)
                }
                .distinctUntilChanged()
                .collect(collector)
            error("Should not be reached")
        }
    }

/**
 * Combines any number of [flows], passing their current values to [transform] in order.
 * */
@Suppress("UNCHECKED_CAST")
fun <T, R> combine(
    vararg flows: StateFlow<T>,
    transform: (List<T>) -> R,
): StateFlow<R> {
    return combineInternal(flows as Array<StateFlow<Any?>>) { results ->
        transform(results.asList() as List<T>)
    }
}

/**
 * Combines the current values of the flows with [transform]. The result is still a [StateFlow].
 * */
@Suppress("UNCHECKED_CAST")
fun <T1, T2, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    transform: (T1, T2) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
        )
    }
}

@Suppress("UNCHECKED_CAST")
fun <T1, T2, T3, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    flow3: StateFlow<T3>,
    transform: (T1, T2, T3) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2, flow3)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
            results[2] as T3,
        )
    }
}

@Suppress("UNCHECKED_CAST")
fun <T1, T2, T3, T4, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    flow3: StateFlow<T3>,
    flow4: StateFlow<T4>,
    transform: (T1, T2, T3, T4) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2, flow3, flow4)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
            results[2] as T3,
            results[3] as T4,
        )
    }
}

@Suppress("UNCHECKED_CAST")
fun <T1, T2, T3, T4, T5, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    flow3: StateFlow<T3>,
    flow4: StateFlow<T4>,
    flow5: StateFlow<T5>,
    transform: (T1, T2, T3, T4, T5) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2, flow3, flow4, flow5)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
            results[2] as T3,
            results[3] as T4,
            results[4] as T5,
        )
    }
}

@Suppress("UNCHECKED_CAST")
fun <T1, T2, T3, T4, T5, T6, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    flow3: StateFlow<T3>,
    flow4: StateFlow<T4>,
    flow5: StateFlow<T5>,
    flow6: StateFlow<T6>,
    transform: (T1, T2, T3, T4, T5, T6) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2, flow3, flow4, flow5, flow6)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
            results[2] as T3,
            results[3] as T4,
            results[4] as T5,
            results[5] as T6,
        )
    }
}

@Suppress("UNCHECKED_CAST")
fun <T1, T2, T3, T4, T5, T6, T7, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    flow3: StateFlow<T3>,
    flow4: StateFlow<T4>,
    flow5: StateFlow<T5>,
    flow6: StateFlow<T6>,
    flow7: StateFlow<T7>,
    transform: (T1, T2, T3, T4, T5, T6, T7) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2, flow3, flow4, flow5, flow6, flow7)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
            results[2] as T3,
            results[3] as T4,
            results[4] as T5,
            results[5] as T6,
            results[6] as T7,
        )
    }
}

@Suppress("UNCHECKED_CAST")
fun <T1, T2, T3, T4, T5, T6, T7, T8, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    flow3: StateFlow<T3>,
    flow4: StateFlow<T4>,
    flow5: StateFlow<T5>,
    flow6: StateFlow<T6>,
    flow7: StateFlow<T7>,
    flow8: StateFlow<T8>,
    transform: (T1, T2, T3, T4, T5, T6, T7, T8) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2, flow3, flow4, flow5, flow6, flow7, flow8)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
            results[2] as T3,
            results[3] as T4,
            results[4] as T5,
            results[5] as T6,
            results[6] as T7,
            results[7] as T8,
        )
    }
}

@Suppress("UNCHECKED_CAST")
fun <T1, T2, T3, T4, T5, T6, T7, T8, T9, R> combine(
    flow: StateFlow<T1>,
    flow2: StateFlow<T2>,
    flow3: StateFlow<T3>,
    flow4: StateFlow<T4>,
    flow5: StateFlow<T5>,
    flow6: StateFlow<T6>,
    flow7: StateFlow<T7>,
    flow8: StateFlow<T8>,
    flow9: StateFlow<T9>,
    transform: (T1, T2, T3, T4, T5, T6, T7, T8, T9) -> R,
): StateFlow<R> {
    return combineInternal(arrayOf(flow, flow2, flow3, flow4, flow5, flow6, flow7, flow8, flow9)) { results ->
        transform(
            results[0] as T1,
            results[1] as T2,
            results[2] as T3,
            results[3] as T4,
            results[4] as T5,
            results[5] as T6,
            results[6] as T7,
            results[7] as T8,
            results[8] as T9,
        )
    }
}

private inline fun <reified T, U> combineInternal(
    flows: Array<StateFlow<T>>,
    crossinline transform: (Array<T>) -> U,
): StateFlow<U> {
    return object : StateFlow<U> {
        override val value: U
            get() = transform(flows.map { it.value }.toTypedArray())

        override val replayCache: List<U>
            get() = List(flows.first().replayCache.size) { index ->
                transform(flows.map { it.replayCache[index] }.toTypedArray())
            }

        override suspend fun collect(collector: FlowCollector<U>): Nothing {
            kotlinCombine(flows.asList(), transform)
                .distinctUntilChanged()
                .collect(collector)
            error("Should not be reached")
        }
    }
}