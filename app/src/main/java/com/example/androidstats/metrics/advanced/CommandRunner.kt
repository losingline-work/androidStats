package com.example.androidstats.metrics.advanced

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

interface CommandRunner {
    fun run(command: List<String>): Result<String>
}

class RootCommandRunner(
    private val timeoutMillis: Long = 2_000L
) : CommandRunner {
    override fun run(command: List<String>): Result<String> {
        if (command.isEmpty()) {
            return Result.failure(IllegalArgumentException("command must not be empty"))
        }
        return try {
            val process = ProcessBuilder(listOf("su", "-c", shellCommand(command)))
                .redirectErrorStream(true)
                .start()
            val outputReader = Executors.newSingleThreadExecutor()
            val outputFuture = outputReader.submit<String> {
                process.inputStream.bufferedReader().use { it.readText() }
            }
            try {
                val completed = process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)
                if (!completed) {
                    process.destroy()
                    if (!process.waitFor(100, TimeUnit.MILLISECONDS)) {
                        process.destroyForcibly()
                    }
                    outputFuture.cancel(true)
                    error("command timed out after ${timeoutMillis}ms")
                }
                val output = outputFuture.get(100, TimeUnit.MILLISECONDS)
                val exitCode = process.exitValue()
                if (exitCode != 0) error(output.ifBlank { "command failed with $exitCode" })
                Result.success(output)
            } finally {
                outputReader.shutdownNow()
                try {
                    process.inputStream.close()
                } catch (_: Exception) {
                }
                try {
                    process.errorStream.close()
                } catch (_: Exception) {
                }
                try {
                    process.outputStream.close()
                } catch (_: Exception) {
                }
                process.destroy()
            }
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }
}

internal fun shellCommand(command: List<String>): String {
    require(command.isNotEmpty()) { "command must not be empty" }
    return command.joinToString(" ") { shellQuote(it) }
}

private fun shellQuote(argument: String): String {
    return "'" + argument.replace("'", "'\\''") + "'"
}
