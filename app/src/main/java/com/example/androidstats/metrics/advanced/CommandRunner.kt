package com.example.androidstats.metrics.advanced

interface CommandRunner {
    fun run(command: List<String>): Result<String>
}

class RootCommandRunner : CommandRunner {
    override fun run(command: List<String>): Result<String> {
        return runCatching {
            val process = ProcessBuilder(listOf("su", "-c", command.joinToString(" ")))
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            if (exitCode != 0) error(output.ifBlank { "command failed with $exitCode" })
            output
        }
    }
}
