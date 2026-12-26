package com.genovich.components

import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TryTest {

    @Test
    fun returnsBodyResult() = runTest {
        val action = Try<Int, String, String> { catch ->
            Action { input -> catch(OneOf.First(input)).toString() }
        }

        assertEquals(OneOf.First("1"), action(1))
    }

    @Test
    fun errorRaisedBeforeErrorLaneSubscribesIsNotLost() = runTest {
        // The body reaches `catch` synchronously, before the error lane has started.
        val action = Try<Unit, Unit, String> { catch ->
            Action { catch(OneOf.Second("boom")) }
        }

        val result = withTimeout(1_000) { action(Unit) }

        assertEquals(OneOf.Second("boom"), result)
    }

    @Test
    fun stepsMayHaveDifferentTypes() = runTest {
        val steps = mutableListOf<String>()
        val action = Try<Int, String, String> { catch ->
            Action { input ->
                val doubled: Int = catch(OneOf.First(input * 2))
                steps += "doubled"
                val text: String = catch(if (doubled > 2) OneOf.Second("too big") else OneOf.First("$doubled"))
                steps += "text"
                text
            }
        }

        assertEquals(OneOf.First("2"), action(1))
        assertEquals(listOf("doubled", "text"), steps)

        steps.clear()
        assertEquals(OneOf.Second("too big"), action(2))
        assertEquals(listOf("doubled"), steps)
    }

    @Test
    fun raiseEndsTheAction() = runTest {
        val action = Try<Unit, Unit, String> { catch ->
            Action { catch.raise("stop") }
        }

        assertEquals(OneOf.Second("stop"), action(Unit))
    }

    @Test
    fun exceptionsAreRethrown() = runTest {
        val action = Try<Unit, Unit, String> { Action { error("boom") } }

        assertFailsWith<IllegalStateException> { action(Unit) }
    }
}
