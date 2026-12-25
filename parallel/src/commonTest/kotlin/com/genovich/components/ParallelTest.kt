package com.genovich.components

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ParallelTest {
    @Test
    fun firstFinishedLaneWins() = runTest {
        val result = parallel({ awaitCancellation() }, { "second" })

        assertEquals("second", result)
    }

    @Test
    fun everyLaneGetsTheInput() = runTest {
        assertEquals("1: 7", parallel(7, { "1: $it" }, { awaitCancellation() }))
        assertEquals("3: 7", parallel(7, { awaitCancellation() }, { awaitCancellation() }, { "3: $it" }))
        assertEquals("2: 7", buildParallel<Int, String>({ awaitCancellation() }, { "2: $it" })(7))
    }

    @Test
    fun threeLanesWithoutInput() = runTest {
        // The type argument picks the overload: plain lambdas would also fit the ones with an input.
        assertEquals("third", parallel<String>({ awaitCancellation() }, { awaitCancellation() }, { "third" }))
    }

    @Test
    fun losersAreCancelledBeforeItReturns() = runTest {
        val cancelled = mutableListOf<Int>()
        suspend fun loser(id: Int): String = try {
            awaitCancellation()
        } finally {
            cancelled += id
        }

        val result = parallel(Unit, { loser(1) }, { delay(10); "winner" }, { loser(3) })

        assertEquals("winner", result)
        assertEquals(listOf(1, 3), cancelled)
    }

    @Test
    fun failingLaneCancelsTheOthersAndIsRethrown() = runTest {
        var cancelled = false

        assertFailsWith<IllegalStateException> {
            parallel<Unit>(
                { try { awaitCancellation() } finally { cancelled = true } },
                { delay(10); error("boom") },
            )
        }

        assertTrue(cancelled)
    }
}
