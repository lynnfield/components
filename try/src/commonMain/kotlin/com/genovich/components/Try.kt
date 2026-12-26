package com.genovich.components

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation

/**
 * Runs the action built by [buildAction] and returns its result as [OneOf.First],
 * or [OneOf.Second] with the error as soon as the action raises one through [Catch].
 *
 * ```
 * Try<String, Article, LoadError> { catch ->
 *     Action { id ->
 *         val post = catch(loadPost(id))           // OneOf<Post, LoadError> -> Post
 *         val author = catch(loadAuthor(post))     // OneOf<Author, LoadError> -> Author
 *         Article(post, author)
 *     }
 * }
 * ```
 *
 * It doesn't catch exceptions: those are for bugs and cancellation, and are rethrown.
 * */
class Try<TInput, TOutput, TError>(
    val buildAction: (catch: Catch<TError>) -> Action<TInput, TOutput>,
) : Action<TInput, OneOf<TOutput, TError>>() {

    override suspend fun invoke(input: TInput): OneOf<TOutput, TError> {
        // A deferred keeps the error even if the body reaches `catch` before the error lane
        // below starts awaiting it (a SharedFlow without subscribers would drop it and hang).
        val caught = CompletableDeferred<TError>()
        val func = buildAction(object : Catch<TError> {
            override suspend fun raise(error: TError): Nothing {
                caught.complete(error)
                awaitCancellation()
            }
        })
        return parallel(
            { OneOf.First(func(input)) },
            { OneOf.Second(caught.await()) },
        )
    }
}

/**
 * Ends the surrounding [Try] with an error.
 * */
interface Catch<in TError> {

    /**
     * Ends the surrounding [Try] with [error]. Never returns: the code after it is cancelled.
     * */
    suspend fun raise(error: TError): Nothing

    /**
     * Returns the value of a [OneOf.First], or [raise]s the error of a [OneOf.Second].
     * */
    suspend operator fun <T> invoke(result: OneOf<T, TError>): T = when (result) {
        is OneOf.First -> result.first
        is OneOf.Second -> raise(result.second)
    }
}
