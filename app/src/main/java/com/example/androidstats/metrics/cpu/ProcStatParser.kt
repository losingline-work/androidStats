package com.example.androidstats.metrics.cpu

data class CpuStat(
    val user: Long,
    val nice: Long,
    val system: Long,
    val idle: Long,
    val iowait: Long,
    val irq: Long,
    val softIrq: Long,
    val steal: Long
) {
    val idleTotal: Long = idle + iowait
    val total: Long = user + nice + system + idle + iowait + irq + softIrq + steal
}

object ProcStatParser {
    fun parseAggregate(line: String): CpuStat {
        val parts = line.trim().split(Regex("\\s+"))
        require(parts.size >= 5) { "Invalid /proc/stat cpu line: $line" }
        require(parts[0] == "cpu") { "Expected aggregate cpu line: $line" }
        return CpuStat(
            user = parts[1].toLong(),
            nice = parts[2].toLong(),
            system = parts[3].toLong(),
            idle = parts[4].toLong(),
            iowait = parts.getOrNull(5)?.toLong() ?: 0L,
            irq = parts.getOrNull(6)?.toLong() ?: 0L,
            softIrq = parts.getOrNull(7)?.toLong() ?: 0L,
            steal = parts.getOrNull(8)?.toLong() ?: 0L
        )
    }
}
