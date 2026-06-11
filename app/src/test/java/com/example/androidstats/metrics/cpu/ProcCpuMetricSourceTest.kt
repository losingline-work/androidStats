package com.example.androidstats.metrics.cpu

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.AccessDeniedException

class ProcCpuMetricSourceTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun firstSampleReturnsSourceMissing() {
        val procStat = writeProcStat("cpu  100 0 50 850 0 0 0 0")
        val source = ProcCpuMetricSource(procStat)

        val reading = source.readCpuPercent()

        assertEquals(MetricReading.Unavailable(UnavailableReason.SourceMissing), reading)
    }

    @Test
    fun secondSampleReturnsAvailablePercent() {
        val procStat = writeProcStat("cpu  100 0 50 850 0 0 0 0")
        val source = ProcCpuMetricSource(procStat)

        source.readCpuPercent()
        procStat.writeText("cpu  150 0 70 930 0 0 0 0")
        val reading = source.readCpuPercent()

        assertTrue(reading is MetricReading.Available)
        reading as MetricReading.Available
        assertEquals(46.67, reading.value, 0.01)
        assertEquals("%", reading.unit)
    }

    @Test
    fun missingFileAndInvalidContentReturnReadFailed() {
        val missingFile = File(temporaryFolder.root, "missing-stat")
        val invalidContent = writeProcStat("intr 1 2 3")

        assertReadFailed(ProcCpuMetricSource(missingFile).readCpuPercent())
        assertReadFailed(ProcCpuMetricSource(invalidContent).readCpuPercent())
    }

    @Test
    fun permissionErrorsReturnPermissionMissing() {
        listOf(
            SecurityException("denied"),
            AccessDeniedException("/proc/stat"),
            IllegalStateException("open failed: EACCES (Permission denied)")
        ).forEach { exception ->
            assertEquals(UnavailableReason.PermissionMissing, procStatUnavailableReason(exception))
        }
    }

    private fun writeProcStat(content: String): File {
        return temporaryFolder.newFile("stat").apply {
            writeText(content)
        }
    }

    private fun assertReadFailed(reading: MetricReading) {
        assertTrue(reading is MetricReading.Unavailable)
        reading as MetricReading.Unavailable
        assertTrue(reading.reason is UnavailableReason.ReadFailed)
    }
}
