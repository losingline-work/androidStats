package com.example.androidstats.metrics.advanced

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class CommandRunnerTest {
    @Test
    fun shellCommandQuotesEachArgument() {
        assertEquals(
            "'echo' 'foo'\\''bar' 'two words' ''",
            shellCommand(listOf("echo", "foo'bar", "two words", ""))
        )
    }

    @Test
    fun shellCommandRejectsEmptyCommands() {
        try {
            shellCommand(emptyList())
            fail("empty commands should be rejected")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun rootCommandRunnerRejectsEmptyCommandsWithoutStartingShell() {
        val result = RootCommandRunner().run(emptyList())

        assertEquals(true, result.isFailure)
    }
}
